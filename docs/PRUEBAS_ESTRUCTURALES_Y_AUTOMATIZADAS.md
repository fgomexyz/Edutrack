# Plan y Reporte de Pruebas Estructurales, E2E y Manuales — EduTrack

Este documento resume las **pruebas estructurales (caja blanca)** y de **integración automatizada** ya implementadas y verificadas en el repositorio, junto con la lista mínima de **pruebas físicas manuales** necesarias para cerrar la validación en dispositivos reales.

---

## 1. Ejecución en un solo comando

Con los emuladores de Firebase activos (`./scripts/start-emulators.sh`), ejecuta toda la batería automatizada con:

```bash
./scripts/run-automated-tests.sh
```

Esto corre en ~10–15 segundos:
1. **87 pruebas estructurales y unitarias (JUnit 4 + MockK + Coroutines Test)** sobre Dominio, Datos (Mappers) y Presentación (ViewModels).
2. **11 bloques E2E en vivo (`scripts/verify-emulator-crud.mjs`)** contra Firebase Auth, Cloud Firestore (`firestore.emulator.rules`) y Cloud Functions (`createManagedUser` / `deleteManagedUser`).

---

## 2. Cobertura de Pruebas Estructurales (Caja Blanca — Automatizadas)

| Módulo / Suite | Archivo de prueba | Casos | Ramas y decisiones cubiertas |
|---|---|---:|---|
| Registro de asistencia QR (ramas temporales y negocio) | `RegisterAttendanceStructuralTest.kt` | 11 | QR vacío, alumno vacío, QR inexistente, sesión inactiva, antes de `startTime`, expirada (`> endTime` + autocierre), sin matrícula / `WITHDRAWN`, duplicado, `PRESENT` (`<= 15 min`), `LATE` (`> 15 min`), fallo de persistencia |
| Registro de asistencia QR (geocerca Haversine y red) | `RegisterAttendanceGpsTest.kt` | 6 | Dentro de geocerca (`<= 50m`), fuera de geocerca, sin coordenadas cuando exige GPS, fallo en consulta de duplicados, tolerancia a `PERMISSION_DENIED` al cerrar sesión expirada, propagación de error de red sin enmascarar como QR inválido |
| Apertura de sesión y token QR dinámico | `CreateSessionStructuralTest.kt` | 6 | Campos vacíos, duración `<= 0`, límites GPS (`[-90,90]` / `[-180,180]` / radio `<= 0`), curso/semestre inexistente, docente no autorizado, semestre en `PLANNING`, cierre automático de sesión activa previa |
| Login, CRUD Matrículas, Cursos y Justificaciones | `CrudAndAuthStructuralTest.kt` | 5 | Regex/longitud en `SignInWithEmailUseCase`, duplicados `ACTIVE` vs reingreso `WITHDRAWN`, restricción exclusiva a `COORDINATOR`, bloqueo de borrado de curso con matrículas o sesiones, diferencia `APPROVED` (`JUSTIFIED`) vs `REJECTED` |
| Matrícula grupal atómica | `CreateEnrollmentsBatchUseCaseTest.kt` | 4 | Bloqueo si `actorRole != COORDINATOR`, bloqueo en semestre `CLOSED`, filtrado de ya activos y deduplicación, rechazo cuando todos ya están activos |
| Integridad histórica de semestres cerrados | `ClosedSemesterIntegrityTest.kt` | 9 | Bloqueo de mutaciones en `CLOSED` sobre cursos, matrículas, sesiones, asistencias y justificaciones; permiso de revisión en `CLOSING_RECORDS` |
| Ciclo de vida y clonación de semestres | `CreateAndUpdateSemesterUseCaseTest.kt` + `CloneSemesterOfferUseCaseTest.kt` | 9 | Fechas inválidas, unicidad de semestre `ACTIVE`, clonación de oferta académica sin arrastrar sesiones/asistencias |
| Cuentas y usuarios administrados | `CreateAccountUseCaseTest.kt` + `CreateManagedUserUseCaseTest.kt` | 7 | Auto-registro restringido a `STUDENT`, reversión si falla perfil Firestore, creación por Cloud Function |
| Métricas, riesgo académico (<70%) y reportes | `MetricsAndReportsTestBench.kt` | 8 | Agregaciones por curso/estudiante, umbral `< 70%`, banco `bench_*` aislado y limpieza |
| Mappers DTO <-> Dominio (9 colecciones) | `DataMappersStructuralTest.kt` + `SemesterMapperTest.kt` | 10 | Conversión bidireccional y ramas de fallback ante `null` o enums desconocidos en las 9 entidades |
| Estado reactivo en ViewModels y GPS | `AttendanceViewModelLocationTest.kt` + `SessionViewModelLocationTest.kt` + `SemesterAndFilteringViewModelTest.kt` + `EnrollmentViewModelStructuralTest.kt` | 12 | `requiresLocationForQr`, estados de carga/error GPS, filtrado global reactivo por semestre y mensajes CRUD de matrículas |
| **Total JUnit** | **17 clases de prueba** | **87** | **0 fallos, 0 errores, 0 omitidas** |

---

## 3. Cobertura de Integración y Reglas E2E (`scripts/verify-emulator-crud.mjs`)

Automatizado contra los emuladores reales de Firebase:
1. Login real de las 4 cuentas semilla (`ADMIN`, `COORDINATOR`, `PROFESSOR`, `STUDENT`).
2. CRUD completo sobre las colecciones `semesters`, `professors`, `students`, `courses`, `enrollments`, `sessions`, `attendance`, `justifications` y `users`.
3. Reglas RBAC verificadas con códigos HTTP `200` / `403`:
   - Solo `COORDINATOR` crea/edita/elimina matrículas (`ADMIN` recibe `403`).
   - `STUDENT` no puede escalar su `role` a `ADMIN` (`403`), crear cursos (`403`), auto-marcarse `JUSTIFIED` (`403`) ni auto-aprobar justificaciones (`403`).
4. Invocación real de Cloud Functions `createManagedUser` y `deleteManagedUser`.
5. Limpieza idempotente y verificación de snapshot persistido en `emulator-data/`.

---

## 4. Checklist Mínimo Manual en Teléfonos Físicos (~5–10 min)

Estas pruebas dependen de hardware físico o diálogos del sistema Android y no deben sustituirse por mocks:

1. **Escaneo óptico real con Cámara (`QrCodeScanner` + ML Kit):**
   - Docente (`docente@edutrack.edu`) abre sesión en Teléfono A y pulsa **Ver QR**.
   - Estudiante (`estudiante@edutrack.edu`) en Teléfono B pulsa **Escanear QR**, concede permiso de cámara del sistema y enfoca la pantalla del Teléfono A.
2. **Geocerca GPS satelital real:**
   - Con ambos teléfonos juntos (`< 50 m`), confirmar mensaje verde `Asistencia registrada correctamente: Presente`.
   - (Opcional rápido) Probar con ubicación desactivada en el panel rápido de Android para confirmar que solicita encender el GPS.
3. **Compartir imagen del QR (`FileProvider` + Intent nativo):**
   - En el teléfono del Docente pulsar **Compartir** en el banner de sesión activa y enviar el PNG por WhatsApp/Telegram o guardarlo.
4. **Apertura de reportes exportados (PDF y Excel):**
   - Como Admin o Coordinador, ir a *Dashboard → Reportes y Stats*, pulsar **Exportar PDF** y **Exportar Excel**, y abrir ambos archivos en el visor del dispositivo para confirmar formato legible.
5. **Conectividad en red local Wi‑Fi:**
   - Confirmar que los teléfonos físicos inician sesión contra la IP local de la PC sin cable USB conectado.
