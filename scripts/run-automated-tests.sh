#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

JBR_DEFAULT="/home/nadyr/Descargas/android-studio-rabbit1-linux/android-studio/jbr"
JAVA_HOME_ARG=""
if [[ -d "$JBR_DEFAULT" ]]; then
  JAVA_HOME_ARG="-Dorg.gradle.java.home=$JBR_DEFAULT"
fi

echo "============================================================"
echo " 1/2 Ejecutando Pruebas Estructurales y Unitarias (JUnit)   "
echo "============================================================"
./gradlew testDebugUnitTest $JAVA_HOME_ARG

echo ""
echo "============================================================"
echo " 2/2 Ejecutando Pruebas E2E en Firebase Emulators (CRUD/RBAC)"
echo "============================================================"
if curl -sf "http://127.0.0.1:8080/" >/dev/null 2>&1 || curl -sf "http://127.0.0.1:4000/" >/dev/null 2>&1; then
  node scripts/verify-emulator-crud.mjs
else
  echo "AVISO: Los emuladores de Firebase no están encendidos en 127.0.0.1."
  echo "Inícialos con './scripts/start-emulators.sh' para correr la suite E2E."
  exit 1
fi

echo ""
echo "============================================================"
echo " TODAS LAS PRUEBAS AUTOMATIZADAS PASARON EXITOSAMENTE       "
echo "============================================================"
