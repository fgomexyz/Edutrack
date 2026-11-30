# Guion y Estructura para Presentación Académica — EduTrack

Este documento organiza el contenido técnico y funcional de **EduTrack** en una estructura de **11 diapositivas**, acompañada de un **guion de demostración en vivo** (usando el Banco de Pruebas integrado) y una guía de **preguntas frecuentes de defensa**.

---

## Estructura Sugerida de Diapositivas

### Diapositiva 1 — Portada
- **Título:** EduTrack: Control de Asistencia Inteligente y Learning Analytics para Gestión Académica
- **Subtítulo:** Aplicación Móvil Android (Kotlin + Jetpack Compose + Firebase) bajo Clean Architecture y MVVM
- **Idea fuerza:** *"De la lista de asistencia en papel a la detección temprana de riesgo académico en tiempo real."*

---

### Diapositiva 2 — Problemática y Objetivos
- **Problema:**
  - Registro manual lento y vulnerable a suplantación.
  - Falta de trazabilidad entre períodos académicos (riesgo de alterar datos históricos de semestres pasados).
  - Ausencia de alertas tempranas sobre estudiantes por debajo del umbral mínimo de asistencia (70%).
- **Objetivos de EduTrack:**
  1. Automatizar la captura de asistencia con **QR dinámico + validación GPS opcional**.
  2. Garantizar la **integridad histórica** por ciclo de vida de semestres.
  3. Transformar los registros en **analítica accionable** (alertas de riesgo, reportes PDF ejecutivos y Excel).

---

### Diapositiva 3 — Usuarios y Flujo por Roles
Tres experiencias diferenciadas en una sola app mediante navegación reactiva ([`EduTrackNavHost`](../app/src/main/java/com/edutrack/presentation/navigation/EduTrackNavHost.kt)):

| Rol | Qué hace en la demo |
|---|---|
| **Estudiante** (`STUDENT`) | Escanea el QR del aula con CameraX + ML Kit, consulta su historial y envía justificaciones. |
| **Docente** (`PROFESSOR`) | Abre sesiones con duración controlada, genera QR dinámico (ZXing) y geocerca GPS por aula. |
| **Administrador / Coordinador** (`ADMIN`, `COORDINATOR`) | Administra cursos, usuarios, semestres, aprueba justificaciones, visualiza métricas y exporta reportes PDF/Excel. |

---

### Diapositiva 4 — Arquitectura de Software (Clean Architecture + MVVM)
Destacar la separación estricta de responsabilidades en `:app`:

```mermaid
flowchart TB
    subgraph P["Capa Presentation (Jetpack Compose + Hilt)"]
        S["Screens: Login · Admin · Professor · Student · Semester"]
        VM["9 ViewModels + StateFlow + SelectedSemesterStore"]
        S --> VM
    end
    subgraph D["Capa Domain (Kotlin Puro - Sin dependencias Android/Firebase)"]
        UC["19 Use Cases (Reglas de Negocio)"]
        MOD["16 archivos de Modelos y Enums"]
        REP["9 Interfaces Repository"]
        UC --> REP
        UC --> MOD
    end
    subgraph DT["Capa Data"]
        IMPL["9 RepositoryImpl"]
        DS["11 DataSources + Mappers + DTOs"]
        FB["Firebase Auth · Firestore · Storage · FCM"]
        IMPL --> DS --> FB
    end
    VM --> UC
    IMPL -.->|"Implementa"| REP
```

- **Dato clave para resaltar:** La capa `domain` no depende de Android ni de Firebase, lo que permite probar todas las reglas de negocio con **32 pruebas unitarias** ejecutables en segundos en la JVM.

---

### Diapositiva 5 — Innovación 1: Registro QR Dinámico + Validación GPS
Explicar las **7 barreras de seguridad** de [`RegisterAttendanceUseCase`](../app/src/main/java/com/edutrack/domain/usecase/RegisterAttendanceUseCase.kt):
1. Código QR válido correspondiente a una sesión real.
2. Semestre asociado **no cerrado** (`!= CLOSED`).
3. Sesión activa y dentro de la ventana temporal `[startTime, endTime]`.
4. Estudiante con matrícula `ACTIVE` en el curso.
5. **Unicidad:** impide doble registro en la misma sesión.
6. **Geocerca GPS (Fórmula de Haversine):** verifica distancia real en metros respecto al aula si la sesión tiene ubicación activada.
7. **Clasificación automática:** `PRESENT` (≤ 15 min desde inicio) o `LATE` (> 15 min).

---

### Diapositiva 6 — Innovación 2: Ciclo de Vida de Semestres e Integridad Histórica
Mostrar cómo se protege la auditoría académica en [`SemesterStatus`](../app/src/main/java/com/edutrack/domain/model/SemesterStatus.kt):

```mermaid
stateDiagram-v2
    PLANNING --> ACTIVE : Solo 1 semestre ACTIVE a la vez
    ACTIVE --> CLOSING_RECORDS : Cierre de clases / Revisión de actas
    CLOSING_RECORDS --> CLOSED : Cierre definitivo (Solo lectura)
```

- **Regla de exclusividad:** No pueden coexistir dos semestres `ACTIVE`.
- **Fecha límite de actas (`recordsCloseDate`):** Calcula días restantes, porcentaje de avance de sesiones y detecta atrasos automáticamente (`isRecordsOverdue`).
- **Modo consulta histórica:** Al elegir un semestre `CLOSED` en el selector global superior, la interfaz muestra un banner de solo lectura y **bloquea mutaciones** en cursos, matrículas, sesiones, asistencias y justificaciones.
- **Clonación de oferta (`CloneSemesterOfferUseCase`):** Apertura un nuevo período copiando cursos del período previo sin duplicar códigos ni arrastrar asistencias antiguas.

---

### Diapositiva 7 — Innovación 3: Learning Analytics y Reporte PDF Ejecutivo
Explicar el paso de métricas simples a toma de decisiones académicas en [`GenerateReportUseCase`](../app/src/main/java/com/edutrack/domain/usecase/GenerateReportUseCase.kt) y [`ExportUtils`](../app/src/main/java/com/edutrack/presentation/ui/components/ExportUtils.kt):

- **Regla matemática limpia:** Cursos con `0` sesiones realizadas se excluyen del promedio global (`globalAttendanceRate`) para no inflar falsamente el rendimiento del semestre.
- **Detección de riesgo académico:** Alumnos con asistencia `< 70.0%` en cursos activos.
- **PDF Analítico en 5 bloques (guardado directo en `Descargas` vía `MediaStore`):**
  1. **Cabecera Ejecutiva:** Marca `ET`, período legible e insignia de salud (*Salud Óptima / Alerta Moderada / Alerta Crítica*).
  2. **4 KPI Cards:** Cursos Activos, Sesiones Impartidas, Asistencia Real vs. Meta (`≥ 70%`) y Estudiantes en Riesgo.
  3. **Bullet Chart Horizontal:** Barras ordenadas de menor a mayor asistencia con **línea punteada vertical en el 70%**.
  4. **Tabla Estructurada de Asignaturas:** Alineación numérica y badges (*Crítico*, *Atención*, *Óptimo*, *Sin iniciar*).
  5. **Foco de Intervención Temprana:** Lista nominal de estudiantes bajo el 70% listos para seguimiento.
- **Excel (.xlsx) multi-hoja:** `Resumen General`, `Cursos y Asistencia` y `Detalle Estudiantes`.

---

### Diapositiva 8 — Stack Tecnológico
Tabla limpia de herramientas reales del proyecto:
- **Core:** Kotlin `2.4.21` · Android SDK `26–37` · Gradle `9.6.0` · AGP `9.3.1`
- **UI:** Jetpack Compose (`BOM 2026.09.00`) + Material 3 + Navigation Compose
- **DI & Asincronía:** Dagger Hilt `2.60.1` + Coroutines / `StateFlow`
- **Cloud:** Firebase BoM `35.2.0` (Auth, Firestore, Storage, FCM)
- **Sensores y Documentos:** CameraX + ML Kit + ZXing + Play Services Location + `PdfDocument` + Apache POI `5.5.1`

---

### Diapositiva 9 — Aseguramiento de Calidad y Pruebas Automatizadas
Presentar la estrategia de doble validación:
1. **32 Pruebas Unitarias Automatizadas (6 suites, 0 fallos)** con JUnit 4 + MockK + Coroutines Test:
   - Integridad en semestre cerrado (8 pruebas)
   - Banco de métricas, redondeo `HALF_UP`, bordes del 70% y exclusión de cursos sin sesiones (8 pruebas)
   - Creación/transición de semestres (5 pruebas)
   - Clonación de oferta académica (4 pruebas)
   - ViewModels y filtrado reactivo por semestre (4 pruebas)
   - Mapeo de DTOs y detección de atrasos (3 pruebas)
2. **Banco de Pruebas Integrado en la App (`bench_`):** Permite poblar Firestore con un clic desde el Dashboard para demostraciones determinísticas y limpiar al terminar sin tocar datos reales.

---

### Diapositiva 10 — Demostración en Vivo (Guion Sugerido de 3 minutos)
Sigue este orden exacto durante la presentación para mostrar todas las capacidades sin contratiempos:

1. **Login Administrador:** Ingresar como Admin → mostrar el **Selector Global de Semestre** en la barra superior.
2. **Cargar Banco de Pruebas:** Ir a *Dashboard → Reportes y Stats* → pulsar **"Cargar Banco"**.
   - Mostrar las métricas exactas calculadas: **3 cursos, 12 sesiones, 77.78% asistencia global, 3 estudiantes en riesgo** (`BENCH-303` en estado crítico con `66.67%`).
3. **Exportar PDF Analítico y Excel:** Pulsar **Exportar PDF** (se guarda directo en `Descargas` sin diálogo de compartir y se abre el visor) → enseñar los 4 bloques, la línea punteada del 70% y el Foco de Intervención Temprana.
4. **Impacto en Tiempo Real de una Justificación:** Ir a la pestaña *Justificaciones* → aprobar la justificación pendiente de `stu_3` → volver a *Reportes y Stats* y mostrar cómo la asistencia global sube de **77.78% a 81.48%** y los estudiantes en riesgo bajan de **3 a 2**.
5. **Modo Consulta Histórica (`CLOSED`):** En el selector global superior, cambiar al semestre `2025-II` (`CLOSED`) → mostrar el banner de solo lectura, las matrículas completadas históricas y la pestaña *Semestres* con progreso de cierre al 100%.
6. **Limpieza Segura:** Volver al semestre activo y pulsar **"Limpiar Demo"** para dejar la base de datos limpia.

---

### Diapositiva 11 — Conclusiones y Trabajo Futuro
- **Logros:** Arquitectura desacoplada lista para escalar, integridad de datos garantizada por reglas de dominio, experiencia adaptada a 3 roles y reportes ejecutivos de Learning Analytics directamente en el dispositivo.
- **Próximos pasos:**
  - Notificaciones push automáticas (FCM) cuando un estudiante caiga bajo el 70%.
  - Pruebas instrumentadas de UI en Compose (`ui-test-junit4`) e integración en CI/CD.
  - Reglas de seguridad Firestore (`firestore.rules`) alineadas por rol y estado del semestre.

---

## Preguntas Frecuentes de Evaluación (Q&A)

1. **¿Por qué Clean Architecture y no llamar a Firestore directamente desde las pantallas?**
   Porque desacopla la lógica académica (umbral del 70%, bloqueo de semestres cerrados, fórmula GPS) de Firebase y de la UI. Eso permitió validar **32 pruebas unitarias** en segundos sin necesitar conexión de red ni emulador.
2. **¿Cómo evitan que un estudiante comparta la foto del QR por WhatsApp?**
   El registro combina un QR único por sesión con una ventana de tiempo limitada (`startTime`–`endTime`), verificación de matrícula activa, unicidad por sesión y validación opcional de ubicación **GPS dentro del radio del aula** mediante la fórmula de Haversine.
3. **¿Cómo manejan el almacenamiento de PDF y Excel en versiones modernas de Android sin pedir permisos intrusivos?**
   Usando `MediaStore.Downloads` en Android 10+ (API ≥ 29), que guarda archivos directamente en la carpeta pública **Descargas** sin requerir `WRITE_EXTERNAL_STORAGE`, y un fallback compatible para API 26–28.
4. **¿Qué pasa si existe un curso creado que aún no ha tenido clases?**
   Por regla matemática de [`GenerateReportUseCase`](../app/src/main/java/com/edutrack/domain/usecase/GenerateReportUseCase.kt), los cursos con `0` sesiones aparecen en la tabla como *"Sin iniciar (Excluido)"* y **no se promedian** en la tasa global de asistencia para no distorsionar los indicadores.
