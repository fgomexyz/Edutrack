# EduTrack — Sistema Académico de Control de Asistencia y Learning Analytics

**EduTrack** es una aplicación Android nativa desarrollada en **Kotlin** y **Jetpack Compose**, diseñada bajo **Clean Architecture** y el patrón **MVVM** con respaldo en **Firebase** (Authentication, Firestore, Storage y Cloud Messaging). Permite gestionar el ciclo de vida académico por semestres, registrar asistencias mediante **códigos QR dinámicos con validación GPS**, tramitar justificaciones y generar reportes analíticos de deserción y riesgo académico exportables en **PDF** y **Excel (.xlsx)**.

---

## 1. Roles y Funcionalidades Principales

| Rol (`UserRole`) | Capacidades en la Aplicación | Pantalla Principal |
|---|---|---|
| **Administrador / Coordinador** (`ADMIN`, `COORDINATOR`) | Gestión de cursos, docentes y usuarios; creación segura de cuentas con enlace para establecer contraseña; **matrículas estudiantiles exclusivas de `COORDINATOR`** (`ADMIN` solo consulta); ciclo de vida y edición de semestres (`PLANNING`, `ACTIVE`, `CLOSING_RECORDS`, `CLOSED`); clonación de oferta académica; selector global de período (incluyendo modo consulta histórica de solo lectura); revisión de justificaciones; tablero de métricas con banco de pruebas y exportación directa a Descargas en **PDF** y **Excel**. | [`AdminScreen`](app/src/main/java/com/edutrack/presentation/ui/screens/AdminScreen.kt) y [`SemesterScreen`](app/src/main/java/com/edutrack/presentation/ui/screens/SemesterScreen.kt) |
| **Docente** (`PROFESSOR`) | Consulta de asignaturas asignadas filtradas por semestre; apertura de sesiones de clase con duración configurable, código QR dinámico (ZXing) y geocerca GPS opcional; monitoreo del estado del período (bloquea nuevas sesiones si el semestre no está `ACTIVE`). | [`ProfessorScreen`](app/src/main/java/com/edutrack/presentation/ui/screens/ProfessorScreen.kt) |
| **Estudiante** (`STUDENT`) | Escaneo de QR en tiempo real (CameraX + ML Kit) con validación de matrícula, ventana temporal, unicidad y cercanía GPS (Haversine); consulta de historial de asistencias y envío de justificaciones de inasistencia. | [`StudentScreen`](app/src/main/java/com/edutrack/presentation/ui/screens/StudentScreen.kt) |

---

## 2. Arquitectura del Proyecto (Clean Architecture + MVVM)

El módulo `:app` organiza el código en tres capas desacopladas, inyectadas mediante **Dagger Hilt**:

```mermaid
flowchart LR
    UI["Presentation Layer\nCompose Screens · ViewModels · StateFlow"] -->|"Invoca"| DOM["Domain Layer\nModels · Repository Interfaces · 19 Use Cases"]
    DATA["Data Layer\nDataSources · DTOs · Mappers · RepositoryImpl"] -->|"Implementa"| DOM
    DATA -->|"Persiste / Escucha"| FB["Firebase\nAuth · Cloud Firestore · Storage · FCM"]
```

### Estructura de Paquetes (`app/src/main/java/com/edutrack`)

| Capa | Paquete | Contenido Principal |
|---|---|---|
| **Domain** | `domain/model` | 16 archivos de modelos y enums (`User`, `UserRole`, `Semester`, `SemesterStatus`, `Course`, `Professor`, `Student`, `Enrollment`, `Session`, `Attendance`, `Justification`, `AcademicReport`, `MetricsTestBenchDataset`, etc.). |
| **Domain** | `domain/repository` | 9 interfaces (`AuthRepository`, `UserRepository`, `ProfessorRepository`, `SemesterRepository`, `CourseRepository`, `EnrollmentRepository`, `SessionRepository`, `AttendanceRepository`, `JustificationRepository`). |
| **Domain** | `domain/usecase` | 19 casos de uso de reglas de negocio (`RegisterAttendanceUseCase`, `GenerateReportUseCase`, `CreateSemesterUseCase`, `UpdateSemesterUseCase`, `CloneSemesterOfferUseCase`, `ReviewJustificationUseCase`, `SeedMetricsTestBenchUseCase`, `ClearMetricsTestBenchUseCase`, etc.). |
| **Data** | `data/datasource`, `data/model`, `data/mapper`, `data/repository` | 11 DataSources (incluye `FirestoreSafeParsers`), 9 DTOs, 9 Mappers y 9 implementaciones `*RepositoryImpl`. |
| **DI** | `di` | 2 módulos Hilt: `FirebaseModule` y `RepositoryModule`. |
| **Presentation** | `presentation/navigation`, `state`, `viewmodel`, `ui` | `EduTrackNavHost` y `Screen`, `SelectedSemesterStore` + 10 estados (`UiState`, `*UiState`), 9 ViewModels con `StateFlow`, 6 componentes (`ExportUtils`, `QrCodeGenerator`, `QrCodeScanner`, `SemesterComponents`, `AdminErrorBanner`, `AttendanceStatusBadge`) y 5 pantallas Compose. |

---

## 3. Reglas de Negocio e Integridad Académica

### 3.1 Ciclo de Vida de Semestres e Integridad Histórica
Cada [`Semester`](app/src/main/java/com/edutrack/domain/model/Semester.kt) posee `startDate`, `endDate`, `recordsCloseDate` (fecha límite de carga de actas) y `status` ([`SemesterStatus`](app/src/main/java/com/edutrack/domain/model/SemesterStatus.kt)):

```mermaid
stateDiagram-v2
    [*] --> PLANNING : Aperturar / Clonar oferta
    PLANNING --> ACTIVE : Activar período (único ACTIVE)
    ACTIVE --> CLOSING_RECORDS : Iniciar cierre de actas
    CLOSING_RECORDS --> CLOSED : Cierre definitivo
    CLOSED --> [*] : Solo lectura (mutaciones bloqueadas)
```

- **Exclusividad de período activo:** [`CreateSemesterUseCase`](app/src/main/java/com/edutrack/domain/usecase/CreateSemesterUseCase.kt) y [`UpdateSemesterUseCase`](app/src/main/java/com/edutrack/domain/usecase/UpdateSemesterUseCase.kt) impiden tener más de un semestre en estado `ACTIVE` simultáneamente y validan `recordsCloseDate >= endDate`.
- **Bloqueo en `CLOSED`:** Toda mutación de escritura sobre cursos (`CreateCourseUseCase`, `UpdateCourseUseCase`, `DeleteCourseUseCase`), matrículas (`CreateEnrollmentUseCase`, `UpdateEnrollmentUseCase`, `DeleteEnrollmentUseCase`), sesiones (`CreateSessionUseCase`), asistencias (`RegisterAttendanceUseCase`) y justificaciones (`ReviewJustificationUseCase`) es rechazada cuando el semestre está `CLOSED`, preservando la integridad histórica.
- **Clonación de oferta:** [`CloneSemesterOfferUseCase`](app/src/main/java/com/edutrack/domain/usecase/CloneSemesterOfferUseCase.kt) duplica asignaturas desde un semestre anterior hacia uno nuevo omitiendo duplicados por código y reiniciando sesiones/matrículas.
- **Progreso de cierre:** [`SemesterViewModel.calculateSemesterProgress`](app/src/main/java/com/edutrack/presentation/viewmodel/SemesterViewModel.kt) calcula el porcentaje de sesiones finalizadas, días restantes hasta `recordsCloseDate` (detectando atrasos `isRecordsOverdue`) y justificaciones pendientes.

### 3.2 Registro de Asistencia QR + GPS
En [`RegisterAttendanceUseCase`](app/src/main/java/com/edutrack/domain/usecase/RegisterAttendanceUseCase.kt), cada lectura valida en cadena:
1. Correspondencia exacta del `qrCode` con una sesión real.
2. Que el semestre asociado no esté `CLOSED`.
3. Sesión activa (`isActive`) y dentro de `[startTime, endTime]` (cierra automáticamente la sesión si expiró).
4. Matrícula en estado `ACTIVE` del estudiante en el curso.
5. Unicidad de asistencia por estudiante y sesión.
6. Cercanía geográfica mediante fórmula de **Haversine** si la sesión definió coordenadas y radio en metros.
7. Clasificación automática: `PRESENT` dentro de los primeros **15 minutos** desde `startTime`; `LATE` pasado ese umbral.

### 3.3 Learning Analytics, Riesgo Académico y Exportación
En [`GenerateReportUseCase`](app/src/main/java/com/edutrack/domain/usecase/GenerateReportUseCase.kt) y [`ExportUtils`](app/src/main/java/com/edutrack/presentation/ui/components/ExportUtils.kt):
- **Tasa por estudiante:** `(presentes + tardanzas + justificadas) / totalSesiones * 100` con redondeo `RoundingMode.HALF_UP` a 2 decimales (las sesiones sin registro se contabilizan como `ABSENT`).
- **Umbral de riesgo académico:** Se marca `isAtRisk = true` cuando `totalSessions > 0` y `attendanceRate < 70.0%`.
- **Promedio global limpio:** Para evitar distorsiones, `globalAttendanceRate` **excluye cursos con `totalSessions == 0`** (`cursos sin iniciar`).
- **Informe PDF Ejecutivo (A4, guardado directo en Descargas vía `MediaStore`):**
  - **Bloque A:** Cabecera ejecutiva con marca `ET`, período legible e insignia de salud académica (*Salud Óptima*, *Alerta Moderada* o *Alerta Crítica*).
  - **Bloque B:** 4 tarjetas KPI (*Cursos Activos*, *Sesiones Impartidas*, *Asistencia Real* y *En Riesgo < 70%*).
  - **Bloque C:** *Bullet Chart* horizontal ordenado de menor a mayor asistencia con línea punteada vertical en el umbral del **70%**.
  - **Bloque D:** Tabla estructurada de asignaturas con alineación numérica a la derecha y etiquetas de estado.
  - **Bloque E:** *Foco de Intervención Temprana* listando estudiantes bajo el 70% con paginación automática.
- **Excel (.xlsx):** 3 hojas (`Resumen General`, `Cursos y Asistencia` y `Detalle Estudiantes`) guardadas directamente en `Descargas`.

---

## 4. Stack Tecnológico

| Categoría | Tecnologías y Versiones |
|---|---|
| **Lenguaje y Build** | Kotlin `2.4.21` · Gradle `9.6.0` · AGP `9.3.1` · KSP `2.3.14` · Java 17 target |
| **SDK Android** | `minSdk = 26` · `targetSdk = 37` · `compileSdk = 37` |
| **UI y Navegación** | Jetpack Compose BOM `2026.09.00` · Material 3 · Navigation Compose `2.10.2` · Coil `2.7.0` |
| **Inyección y Async** | Dagger Hilt `2.60.1` · Kotlin Coroutines `1.11.0` (`StateFlow`) |
| **Backend (BaaS)** | Firebase BoM `35.2.0` (Auth, Cloud Firestore, Storage, Cloud Messaging) |
| **QR y Geolocalización** | CameraX `1.7.0` · Google ML Kit Barcode Scanning `17.3.0` · ZXing `3.5.4` · Play Services Location `21.4.0` |
| **Exportación** | Android `PdfDocument` · Apache POI `5.5.1` (`poi-ooxml`) · `MediaStore.Downloads` |
| **Pruebas Unitarias** | JUnit 4 `4.13.2` · MockK `1.14.12` · Turbine `1.2.1` · `kotlinx-coroutines-test` |

---

## 5. Banco de Pruebas y Suite Automatizada (32 Pruebas)

### Banco de Pruebas en Tiempo Real (UI Admin)
Desde **Panel Administrador → Dashboard → Reportes y Stats**, la tarjeta **Banco de Pruebas de Métricas** ejecuta [`SeedMetricsTestBenchUseCase`](app/src/main/java/com/edutrack/domain/usecase/SeedMetricsTestBenchUseCase.kt) y [`ClearMetricsTestBenchUseCase`](app/src/main/java/com/edutrack/domain/usecase/ClearMetricsTestBenchUseCase.kt) sobre Firestore usando el prefijo `bench_`:
- Siembra 3 cursos activos (`BENCH-101`, `BENCH-202`, `BENCH-303`), 12 sesiones, 5 estudiantes, 2 justificaciones pendientes y 1 semestre histórico `CLOSED` (`bench_sem_2025_2`).
- Permite demostrar métricas determinísticas (`91.67%`, `75.0%`, `66.67%` → promedio global `77.78%`, `3` en riesgo), aprobar una justificación y verificar cómo desciende el riesgo en vivo, y limpiar los datos de prueba sin afectar registros reales.

### Suites de Pruebas Unitarias (`./gradlew testDebugUnitTest`)

| Suite | Pruebas | Cobertura Principal |
|---|---|---|
| [`SemesterMapperTest`](app/src/test/java/com/edutrack/data/mapper/SemesterMapperTest.kt) | 3 | Mapeo de `recordsCloseDate`, los 4 estados, compatibilidad retroactiva `INACTIVE → PLANNING` y `isRecordsOverdue`. |
| [`CreateAndUpdateSemesterUseCaseTest`](app/src/test/java/com/edutrack/domain/usecase/CreateAndUpdateSemesterUseCaseTest.kt) | 5 | Unicidad de semestre `ACTIVE`, validación `recordsCloseDate >= endDate` y transiciones de estado. |
| [`CloneSemesterOfferUseCaseTest`](app/src/test/java/com/edutrack/domain/usecase/CloneSemesterOfferUseCaseTest.kt) | 4 | Clonación de cursos, omisión de códigos repetidos, bloqueo en `CLOSED` y origen vacío. |
| [`ClosedSemesterIntegrityTest`](app/src/test/java/com/edutrack/domain/usecase/ClosedSemesterIntegrityTest.kt) | 8 | Bloqueo estricto de escritura en `CLOSED` (cursos, matrículas, sesiones, asistencias, justificaciones), permiso en `CLOSING_RECORDS` y validación cruzada de docente. |
| [`SemesterAndFilteringViewModelTest`](app/src/test/java/com/edutrack/presentation/viewmodel/SemesterAndFilteringViewModelTest.kt) | 4 | Selector global de semestre, banner histórico, apertura con clonación y filtrado multi-criterio en `CourseViewModel`. |
| [`MetricsAndReportsTestBench`](app/src/test/java/com/edutrack/domain/usecase/MetricsAndReportsTestBench.kt) | 8 | Cálculo exacto de tasas y riesgo, reportes históricos `CLOSED`, impacto de justificaciones aprobadas, bordes `70%` y `HALF_UP`, exclusión de cursos con `0` sesiones, progreso de cierre y flujo de `ReportViewModel`. |

**Total verificado:** 6 suites · **32 pruebas** · 0 fallos.

---

## 6. Compilación y Verificación Local

1. Descarga tu `google-services.json` desde Firebase Console (o usa [`app/google-services.json.example`](app/google-services.json.example) como plantilla) y guárdalo en `app/google-services.json` (ignorado por Git).
2. Configura `JAVA_HOME` apuntando a JDK 17+ (o al JBR incluido en Android Studio) y ejecuta:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

Para detalles sobre la migración de entorno y solución de problemas en Android Studio, consulta [`MIGRATION.md`](MIGRATION.md). Para preparar la exposición académica del proyecto, consulta [`docs/PRESENTACION.md`](docs/PRESENTACION.md).
