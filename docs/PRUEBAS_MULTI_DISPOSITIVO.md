# Guía de Pruebas Multi-Dispositivo en Red Local (EduTrack)

Esta guía explica cómo conectar el **Emulador de Android Studio** y uno o más **teléfonos físicos Android** conectados a la misma red Wi-Fi contra una única instancia de **Firebase Local Emulator Suite** ejecutándose en tu PC.

---

## 1. Requisitos previos

1. **Misma red Wi-Fi:** Tu PC y todos los teléfonos de prueba deben estar conectados a la misma red Wi-Fi (evita redes con *AP Isolation / aislamiento de clientes*, como ciertas redes públicas o de invitados).
2. **Dependencias instaladas (una sola vez):**
   ```bash
   cd functions && npm install && cd ..
   ```

---

## 2. Iniciar los emuladores en la PC

En la **Terminal 1** (dentro de la raíz de `Edutrack`):

```bash
./scripts/start-emulators.sh
```

- Los servidores escuchan en **`0.0.0.0`** en los puertos:
  - **Auth:** `9099`
  - **Firestore:** `8080`
  - **Cloud Functions:** `5001`
  - **Interfaz Web (Emulator UI):** `http://localhost:4000`
- Al arrancar, el script imprime tu IP local actual, por ejemplo:
  ```text
  IP local detectada: 192.168.0.191
  ```
- Si quieres reiniciar la base de datos a los datos semilla limpios (`2026-II` en estado `ACTIVE`), ejecuta:
  ```bash
  ./scripts/start-emulators.sh --reset
  ```

> **Nota sobre puertos / Firewall:** Si un teléfono en la misma red no logra conectar, verifica en tu PC que los puertos TCP `9099`, `8080` y `5001` no estén bloqueados por el firewall (`sudo ufw status`).

---

## 3. Obtener la IP local de tu PC

En una **Terminal 2**:

```bash
hostname -I | awk '{print $1}'
```

Usa esa IP (ejemplo: `192.168.0.191`) en los comandos del siguiente paso.

---

## 4. Compilar e instalar en los dispositivos

### Opción A: Sin cable USB (compartir el APK por navegador en la misma red)

1. Genera el APK `debug` apuntando a la IP de tu PC:
   ```bash
   ./gradlew assembleDebug \
     -PfirebaseEmulatorHost=$(hostname -I | awk '{print $1}') \
     -Dorg.gradle.java.home=/home/nadyr/Descargas/android-studio-rabbit1-linux/android-studio/jbr
   ```
   El instalador queda en `app/build/outputs/apk/debug/app-debug.apk`.

2. Sirve temporalmente esa carpeta por HTTP desde tu PC:
   ```bash
   python3 -m http.server 8000 -d app/build/outputs/apk/debug/
   ```
3. Abre el navegador en cada teléfono físico y entra a:
   ```text
   http://<IP_DE_TU_PC>:8000/app-debug.apk
   ```
   Descarga, acepta la instalación de orígenes desconocidos e instala **EduTrack**. Cuando terminen de descargarlo todos los teléfonos, detén el servidor HTTP con `Ctrl+C`.

### Opción B: Instalando por cable USB en cada teléfono

1. Activa **Opciones de desarrollador → Depuración USB** en el teléfono y conéctalo.
2. Verifica que aparezca como `device`:
   ```bash
   /home/nadyr/Android/Sdk/platform-tools/adb devices
   ```
3. Instala pasando la IP de tu PC (luego puedes desconectar el cable y seguirá funcionando por Wi-Fi):
   ```bash
   ./gradlew installDebug \
     -PfirebaseEmulatorHost=$(hostname -I | awk '{print $1}') \
     -Dorg.gradle.java.home=/home/nadyr/Descargas/android-studio-rabbit1-linux/android-studio/jbr
   ```

### Emulador de Android Studio en la misma PC (simultáneo)

- El archivo `local.properties` usa `firebaseEmulatorHost=127.0.0.1` para el emulador local de tu PC (vía túnel automático `adb reverse` que activa `./scripts/start-emulators.sh`).
- Si quieres usar exactamente la misma compilación de red tanto en tu PC como en los teléfonos, también puedes instalar en el emulador con `-PfirebaseEmulatorHost=<IP_DE_TU_PC>`.

---

## 5. Cuentas de prueba y roles sugeridos por dispositivo

| Dispositivo sugerido | Correo | Contraseña | Rol | Qué probar |
|---|---|---|---|---|
| **PC / Tablet / Teléfono 1** | `admin@edutrack.edu` | `password123` | `ADMIN` | Crear/editar usuarios (`createManagedUser`), crear/editar cursos, semestres, aprobar justificaciones, Banco de Pruebas y exportar PDF/Excel |
| **Teléfono 2 (o Emulador)** | `coordinador@edutrack.edu` | `password123` | `COORDINATOR` | **Matricular / retirar / eliminar estudiantes en cursos**, editar cursos/semestres, revisar justificaciones |
| **Teléfono 3** | `docente@edutrack.edu` | `password123` | `PROFESSOR` | Abrir sesión de clase con duración, código QR dinámico y **geocerca GPS real** en el mapa |
| **Teléfono 4** | `estudiante@edutrack.edu` | `password123` | `STUDENT` | **Escanear con la cámara el QR** mostrado en el teléfono del Docente, validar GPS real, consultar historial y enviar justificación |

> **Importante para pruebas de asistencia QR:** El semestre debe estar en estado **`ACTIVE`** (`2026-II`). Si en pruebas anteriores lo pasaste a `Cierre de Actas` o `Cerrado`, reinicia los datos semilla con `./scripts/start-emulators.sh --reset` o crea/edita un semestre en estado `Activo`.

---

## 6. Escenario recomendado de prueba multi-dispositivo (E2E)

1. **Coordinador (Dispositivo 1):** Entra con `coordinador@edutrack.edu`, ve a *Cursos → Matrículas* y confirma o crea una matrícula activa para el estudiante en un curso del semestre `ACTIVE`.
2. **Docente (Dispositivo 2):** Entra con `docente@edutrack.edu`, selecciona el curso, pulsa **Nueva Sesión**, activa la ubicación GPS (verifica el pin en el mapa) e inicia la sesión para mostrar el **código QR**.
3. **Estudiante (Dispositivo 3):** Entra con `estudiante@edutrack.edu`, pulsa **Escanear QR** y apunta la cámara hacia la pantalla del Docente. Verifica el registro en tiempo real (`PRESENT` o `LATE`) y prueba enviar una justificación si corresponde.
4. **Admin / Coordinador (Dispositivo 1):** Abre *Dashboard → Reportes y Stats* y pulsa el botón de recarga para ver reflejada la nueva sesión y asistencia en tiempo real, y prueba exportar el informe **PDF / Excel** a *Descargas*.

---

## 7. Solución rápida de problemas

- **`Network error` o timeout al iniciar sesión en el teléfono:**
  - Comprueba que tu PC siga teniendo la misma IP (`hostname -I`) con la que compilaste el APK. Si cambió, recompila con la nueva IP.
  - Verifica desde el navegador del teléfono si abre `http://<IP_DE_TU_PC>:9099/`. Si no abre, revisa el firewall de Linux (`ufw` / `iptables`) o el aislamiento Wi-Fi del router.
- **Datos no persisten al cerrar los emuladores:**
  - Detén `./scripts/start-emulators.sh` pulsando **`Ctrl+C` una sola vez** y espera a que muestre `Export complete` antes de cerrar la terminal.
