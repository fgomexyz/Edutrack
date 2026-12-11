#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

PROJECT_ID="${EDUTRACK_PROJECT_ID:-edutrack-75814}"
DATA_DIR="$ROOT_DIR/emulator-data"
FIREBASE_BIN=""

if [ -x "$ROOT_DIR/node_modules/.bin/firebase" ]; then
  FIREBASE_BIN="$ROOT_DIR/node_modules/.bin/firebase"
elif command -v firebase >/dev/null 2>&1; then
  FIREBASE_BIN="$(command -v firebase)"
else
  LOCAL_NPX_BIN="$(ls -1 /home/"$USER"/.npm/_npx/*/node_modules/.bin/firebase 2>/dev/null | head -n 1 || true)"
  if [ -n "$LOCAL_NPX_BIN" ] && [ -x "$LOCAL_NPX_BIN" ]; then
    FIREBASE_BIN="$LOCAL_NPX_BIN"
  fi
fi

if [ ! -d "$ROOT_DIR/functions/node_modules" ]; then
  echo "Instalando dependencias de Cloud Functions..."
  (cd "$ROOT_DIR/functions" && npm install)
fi

# Limpia procesos huérfanos del emulador de Firestore de este proyecto si quedaron
# colgados tras un cierre abrupto anterior.
ORPHAN_PIDS="$(pgrep -f "cloud-firestore-emulator.*--project_id $PROJECT_ID" || true)"
if [ -n "$ORPHAN_PIDS" ]; then
  echo "Cerrando proceso previo del emulador de Firestore ($ORPHAN_PIDS)..."
  kill $ORPHAN_PIDS 2>/dev/null || true
  sleep 1
fi

if [[ "${1:-}" == "--reset" ]]; then
  echo "Reiniciando datos locales de emuladores ($DATA_DIR)..."
  rm -rf "$DATA_DIR"
fi

mkdir -p "$DATA_DIR"

IMPORT_ARGS=()
if [ -f "$DATA_DIR/firebase-export-metadata.json" ]; then
  IMPORT_ARGS+=(--import="$DATA_DIR")
fi

# Cuando no existe un snapshot previo, sembramos los usuarios y datos iniciales en segundo plano
# en cuanto los puertos 9099 (Auth) y 8080 (Firestore) acepten conexiones.
if [ ! -f "$DATA_DIR/firebase-export-metadata.json" ]; then
  (
    for _ in $(seq 1 60); do
      if node -e '
        const net = require("net");
        const check = (port) => new Promise((res, rej) => {
          const s = net.connect(port, "127.0.0.1");
          s.on("connect", () => { s.destroy(); res(); });
          s.on("error", rej);
        });
        Promise.all([check(9099), check(8080)]).then(() => process.exit(0)).catch(() => process.exit(1));
      ' >/dev/null 2>&1; then
        node "$ROOT_DIR/scripts/seed-emulator.mjs" --if-empty
        exit 0
      fi
      sleep 1
    done
    echo "Advertencia: los emuladores tardaron más de 60s en responder para la semilla inicial." >&2
  ) &
fi

CMD_ARGS=(
  emulators:start
  --only auth,firestore,functions
  --project "$PROJECT_ID"
  --config "$ROOT_DIR/firebase.emulator.json"
  --export-on-exit="$DATA_DIR"
)
if [ ${#IMPORT_ARGS[@]} -gt 0 ]; then
  CMD_ARGS+=("${IMPORT_ARGS[@]}")
fi

LAN_IP="$(hostname -I 2>/dev/null | awk '{print $1}' || true)"
if [ -n "$LAN_IP" ]; then
  echo "IP local detectada: $LAN_IP (si pruebas en teléfono por Wi-Fi sin USB, pasa -PfirebaseEmulatorHost=$LAN_IP)"
fi

# Configura `adb reverse` para que `127.0.0.1` dentro del emulador Android o teléfono USB
# apunte siempre a los emuladores de esta PC, sin depender de cambios de IP del Wi-Fi.
ADB_BIN=""
if [ -f "$ROOT_DIR/local.properties" ]; then
  SDK_DIR="$(grep -E '^sdk\.dir=' "$ROOT_DIR/local.properties" | head -n 1 | cut -d'=' -f2- | tr -d '\r' || true)"
  if [ -n "$SDK_DIR" ] && [ -x "$SDK_DIR/platform-tools/adb" ]; then
    ADB_BIN="$SDK_DIR/platform-tools/adb"
  fi
fi
if [ -z "$ADB_BIN" ] && command -v adb >/dev/null 2>&1; then
  ADB_BIN="$(command -v adb)"
fi

if [ -n "$ADB_BIN" ]; then
  (
    trap 'exit 0' TERM INT
    LAST_DEVICES=""
    while true; do
      DEVICES="$("$ADB_BIN" devices 2>/dev/null | awk 'NR>1 && $2=="device" {print $1}' | tr '\n' ' ' || true)"
      if [ -n "$DEVICES" ] && [ "$DEVICES" != "$LAST_DEVICES" ]; then
        for SERIAL in $DEVICES; do
          "$ADB_BIN" -s "$SERIAL" reverse tcp:9099 tcp:9099 >/dev/null 2>&1 || true
          "$ADB_BIN" -s "$SERIAL" reverse tcp:8080 tcp:8080 >/dev/null 2>&1 || true
          "$ADB_BIN" -s "$SERIAL" reverse tcp:5001 tcp:5001 >/dev/null 2>&1 || true
        done
        echo "Túnel adb reverse activo (9099, 8080, 5001 -> 127.0.0.1) para: $DEVICES"
        LAST_DEVICES="$DEVICES"
      elif [ -z "$DEVICES" ]; then
        LAST_DEVICES=""
      fi
      sleep 4
    done
  ) &
  ADB_WATCHER_PID=$!
  trap 'kill "$ADB_WATCHER_PID" 2>/dev/null || true' EXIT
fi

if [ -n "$FIREBASE_BIN" ]; then
  "$FIREBASE_BIN" "${CMD_ARGS[@]}"
else
  npx firebase-tools "${CMD_ARGS[@]}"
fi
