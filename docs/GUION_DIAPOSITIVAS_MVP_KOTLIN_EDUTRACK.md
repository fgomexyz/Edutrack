# Guion Maestro de Diapositivas y Exposición Oral — EduTrack MVP

> **Base documental:** Alineado 100% con [DEFENSA_MVP_KOTLIN_Y_PRODUCCION_EDUTRACK.docx](./DEFENSA_MVP_KOTLIN_Y_PRODUCCION_EDUTRACK.docx) (20 páginas).
> **Enfoque estratégico ante el jurado:**
> 1. Presentar **EduTrack** como un **Producto Mínimo Viable (MVP)** unificado, completo y viable institucionalmente.
> 2. Privilegiar las **características y bondades de Kotlin `2.4.21`** aplicadas al código real del proyecto.
> 3. Explicar con rigor de ingeniería **cómo se construyó la aplicación de extremo a extremo hasta llevarla a producción** (Toolchain, QA con 87 pruebas, R8, Firma y CI/CD).
>
> **Duración total estimada:** 18 – 20 minutos (14 diapositivas + demostración en vivo).

---

## Mapa Rápido de la Presentación

| # | Diapositiva | Bloque Temático | Tiempo |
|---:|---|---|---|
| 1 | Portada Institucional e Idea Fuerza | Apertura | 00:00 – 01:00 |
| 2 | El Problema Académico y la Visión del MVP EduTrack | Producto (MVP) | 01:00 – 02:30 |
| 3 | Ecosistema Unificado: 1 App, 4 Roles Segregados | Producto (MVP) | 02:30 – 04:00 |
| 4 | ¿Por qué Kotlin `2.4.21`? Los 6 Pilares del Desarrollo | **Eje 1: Kotlin** | 04:00 – 05:30 |
| 5 | Kotlin en Acción (I): *Null Safety*, *Data Classes* y Compose | **Eje 1: Kotlin** | 05:30 – 07:00 |
| 6 | Kotlin en Acción (II): *Coroutines*, `StateFlow`, `invoke` y Extensiones | **Eje 1: Kotlin** | 07:00 – 08:30 |
| 7 | Arquitectura Limpia (*Clean Architecture* + MVVM + Hilt) | Construcción | 08:30 – 10:00 |
| 8 | Seguridad RBAC en Servidor, Cloud Functions y Gobernanza Semestral | Construcción | 10:00 – 11:30 |
| 9 | Motor Antifraude: QR Dinámico, `Source.SERVER` y Geocerca Haversine | Construcción | 11:30 – 13:00 |
| 10 | Panel CRUD del Coordinador y *Learning Analytics* (`< 70%`) | Construcción | 13:00 – 14:00 |
| 11 | Demostración en Vivo del Sistema Unificado | **Demo en Vivo** | 14:00 – 17:00 |
| 12 | De Local a Producción (I): Toolchain Compatible y 87 Pruebas Automatizadas | **Eje 2: Producción** | 17:00 – 18:15 |
| 13 | De Local a Producción (II): Hardening R8, Firma Segura y CI/CD | **Eje 2: Producción** | 18:15 – 19:30 |
| 14 | Conclusiones e Impacto Institucional del MVP | Cierre | 19:30 – 20:00 |

---

## Desarrollo Diapositiva por Diapositiva

---

### Diapositiva 1 — Portada Institucional
- **Tiempo:** `00:00 – 01:00`
- **Texto para la diapositiva:**
  - **Título:** **EduTrack — Producto Mínimo Viable (MVP)**
  - **Subtítulo:** Gestión Académica Semestral, Control Antifraude de Asistencia con QR Dinámico + GPS y *Learning Analytics*
  - **Tecnologías visibles (iconos/badges):** `Kotlin 2.4.21` · `Jetpack Compose` · `Clean Architecture + MVVM` · `Dagger Hilt` · `Firebase + Cloud Functions` · `GitHub Actions CI`
  - **Frase destacada:** *"De la lista en papel a un MVP nativo en Kotlin seguro, georreferenciado y listo para producción."*
  - **Datos:** `[Universidad]` · `[Asignatura]` · `[Autor(es)]` · `[Docente / Jurado]` · `[Fecha]`
- ** diseño visual sugerido:** Fondo limpio claro con acento morado institucional (`#3B2874`), logotipo o captura estilizada de EduTrack a la derecha.
- **Guion del expositor (Qué decir):**
  > "Buenos días al jurado evaluador. Hoy presento **EduTrack**, concebido y construido como un **Producto Mínimo Viable (MVP)** nativo para Android que resuelve de forma integral el control de asistencia universitaria y la detección temprana de riesgo académico. A lo largo de esta exposición voy a enfocarme en tres ejes: por qué EduTrack constituye un MVP institucional completo, cómo aprovechamos las características y bondades de **Kotlin** para construir un sistema robusto, y cuál fue la ingeniería exacta que seguimos desde su arquitectura inicial hasta dejarlo automatizado y listo para **producción**."

---

### Diapositiva 2 — El Problema Real y la Concepción del MVP
- **Tiempo:** `01:00 – 02:30`
- **Texto para la diapositiva:**
  - **Título:** ¿Qué resuelve el MVP EduTrack?
  - **Columna Izquierda — Problemas Tradicionales:**
    - Pase de lista manual lento (10–15 min perdidos por clase) y errores de transcripción.
    - **Fraude remoto en QRs simples:** un alumno fotografía el código y lo reenvía por mensajería fuera del aula.
    - **Ceguera analítica:** detección tardía de estudiantes bajo el mínimo reglamentario (`< 70%`) y riesgo de alterar actas pasadas.
  - **Columna Derecha — Alcance Estratégico del MVP:**
    - **Verificación presencial doble:** Token QR temporal + Geocerca GPS esférica (Haversine).
    - **Gobernanza semestral íntegra:** Períodos históricos sellados en modo solo lectura (`CLOSED`).
    - **Segregación institucional real:** 4 roles con permisos verificados en servidor.
    - **Analítica accionable:** Alertas `< 70%` y reportes ejecutivos PDF y Excel en un toque.
- **Guion del expositor (Qué decir):**
  > "Un Producto Mínimo Viable no es un prototipo incompleto: es el conjunto mínimo de capacidades que resuelve un problema real con calidad de producción. En la universidad, pasar lista en papel consume tiempo valioso, y los sistemas digitales con un código QR simple fallan porque cualquiera envía una captura por WhatsApp a compañeros que están en su casa. Nuestro MVP ataca la raíz del problema cerrando cuatro frentes: presencia física verificada con QR dinámico más geocerca GPS, trazabilidad por semestres sin alterar historiales cerrados, separación real de roles universitarios y reportes ejecutivos instantáneos para intervenir antes de que el alumno repruebe por inasistencia."

---

### Diapositiva 3 — Un Sistema Unificado: 1 Aplicación, 4 Roles Segregados
- **Tiempo:** `02:30 – 04:00`
- **Texto para la diapositiva:**
  - **Título:** Experiencia Unificada y Segregación de Funciones (RBAC)
  - **Tabla visual compacta:**

    | Rol (`UserRole`) | Responsabilidad Nuclear en el MVP | Barrera de Seguridad |
    |---|---|---|
    | **Administrador (`ADMIN`)** | Cuentas vía Cloud Functions, catálogo de cursos/semestres, reportes PDF/Excel. | Matrículas en modo **solo consulta**. |
    | **Coordinador (`COORDINATOR`)** | **Panel CRUD exclusivo de Matrículas** (individual y grupal), ajuste de semestres y actas. | Único rol habilitado en reglas (`HTTP 403` a otros). |
    | **Docente (`PROFESSOR`)** | Abre sesiones en sus cursos activos, fija geocerca en mapa OSMDroid y proyecta/comparte QR. | Solo cursos propios y semestre `ACTIVE`. |
    | **Estudiante (`STUDENT`)** | Escanea QR con cámara + GPS, monitorea su `%` (`< 70%`) y envía justificaciones. | Auto-registro acotado a `STUDENT` e ID único por sesión. |

- **Guion del expositor (Qué decir):**
  > "Todo el ecosistema convive en una sola aplicación Android gobernada por `EduTrackNavHost`, pero con segregación institucional estricta. El **Administrador** gobierna usuarios, cursos y reportes, sin manipular matrículas. El **Coordinador Académico** es el único facultado para inscribir, editar o retirar matrículas estudiantiles mediante un panel CRUD dedicado. El **Docente** abre sesiones geolocalizadas con QR dinámico, y el **Estudiante** registra su asistencia presencial y gestiona sus justificaciones. Ninguna de estas fronteras depende solo de ocultar botones: todas se validan en el dominio y en las reglas del servidor."

---

### Diapositiva 4 — ¿Por Qué Kotlin `2.4.21`? Los 6 Pilares del Proyecto *(Eje Prioritario 1)*
- **Tiempo:** `04:00 – 05:30`
- **Texto para la diapositiva:**
  - **Título:** Kotlin `2.4.21` como Motor de Ingeniería del MVP
  - **Elemento visual:** Insertar el diagrama `diag_kotlin_pillars.png` (o grilla 2×3 con los 6 pilares):
    1. **Null Safety en Compilación:** Cero `NullPointerException` al leer esquemas NoSQL.
    2. **Data Classes + Inmutabilidad:** 14 modelos y 10 `UiState` con `.copy()` para Compose.
    3. **Coroutines + `StateFlow`:** Asincronía estructurada sin bloquear el hilo principal.
    4. **Extension Functions + `invoke`:** Código expresivo sin clases utilitarias pesadas.
    5. **`Result<T>` Funcional + Colecciones:** Manejo explícito de errores de negocio.
    6. **Toolchain Unificado:** Gradle Kotlin DSL + KSP `2.3.14` + *Built-in Kotlin* en AGP `9.3.1`.
- **Guion del expositor (Qué decir):**
  > "Entrando en el primer eje técnico central: ¿por qué elegimos **Kotlin 2.4.21** y qué bondades concretas nos aportó frente a un desarrollo tradicional en Java? Kotlin combina tipado estático fuerte, programación funcional y concurrencia estructurada nativa. En EduTrack aprovechamos seis pilares directos: seguridad contra nulos desde el compilador, clases de datos inmutables ideales para interfaces declarativas, corrutinas y flujos reactivos para coordinar cámara, GPS y Firestore sin fugas de memoria, funciones de extensión, manejo funcional de errores con `Result` y un ecosistema 100% unificado desde los scripts Gradle en Kotlin DSL hasta el procesador de símbolos KSP."

---

### Diapositiva 5 — Kotlin en Acción (I): *Null Safety*, *Data Classes* y Jetpack Compose
- **Tiempo:** `05:30 – 07:00`
- **Texto para la diapositiva:**
  - **Título:** Seguridad de Tipos e Inmutabilidad Reactiva en Kotlin
  - **Bullets clave:**
    - **Frontera NoSQL blindada:** Los DTOs aceptan `String? = null`, pero `FirestoreSafeParsers` (`?.`, `?:`, `takeIf`) entrega al Dominio objetos 100% no nulos.
    - **Transiciones atómicas de UI:** `data class` genera `.copy(...)`, evitando mutaciones compartidas y optimizando la recomposición de Jetpack Compose.
  - **Snippet corto para mostrar en pantalla:**
    ```kotlin
    // Null Safety: convierte documentos parciales sin riesgo de NullPointerException
    internal fun DocumentSnapshot.getStringCompat(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { key -> get(key)?.toString()?.trim()?.takeIf { it.isNotEmpty() } }

    // Data class inmutable + actualización atómica para Jetpack Compose
    _uiState.update { it.copy(isActionLoading = false, userMessage = "Matrícula registrada.") }
    ```
- **Guion del expositor (Qué decir):**
  > "Veamos dos bondades de Kotlin directamente sobre nuestro código. Primero, **Null Safety**: en bases documentales como Firestore, un documento histórico puede traer campos vacíos o tipos distintos. En Java eso suele terminar en un `NullPointerException` en manos del usuario; en Kotlin, el sistema de tipos distingue `String` de `String?` y nos permite construir parsers seguros con operadores `?.`, Elvis `?:` y `takeIf`, garantizando que al núcleo de dominio solo entren entidades íntegras. Segundo, las **`data class` inmutables**: con propiedades `val` y el método `.copy()`, cada ViewModel emite nuevos estados atómicos hacia Jetpack Compose sin efectos secundarios ni condiciones de carrera."

---

### Diapositiva 6 — Kotlin en Acción (II): *Coroutines*, `StateFlow`, `invoke` y Extensiones
- **Tiempo:** `07:00 – 08:30`
- **Texto para la diapositiva:**
  - **Título:** Concurrencia Estructurada y Expresividad de Dominio
  - **Bullets clave:**
    - **`suspend` + `Task.await()`:** Lectura secuencial de GPS y Firebase sin *callback hell*.
    - **`StateFlow` + `combine`:** Cambiar el semestre en `SelectedSemesterStore` actualiza toda la app al instante.
    - **`operator fun invoke` + `Result<T>.fold(...)`:** Los 20 casos de uso se leen como verbos naturales del negocio.
    - **Extensiones con lambdas con receptor:** `CollectionReference.writeInBatches` fragmenta lotes con `chunked(500)`.
  - **Snippet corto para mostrar en pantalla:**
    ```kotlin
    // Caso de uso invocable + particionamiento expresivo en lotes de 500
    suspend operator fun invoke(studentIds: List<String>, courseId: String): Result<Int>

    internal suspend fun <T> CollectionReference.writeInBatches(
        items: List<T>, operation: WriteBatch.(T) -> Unit
    ) = items.chunked(500).forEach { chunk ->
        firestore.batch().apply { chunk.forEach { operation(it) } }.commit().await()
    }
    ```
- **Guion del expositor (Qué decir):**
  > "La tercera gran bondad es cómo Kotlin resuelve la asincronía y la expresividad. Con **Coroutines**, operaciones que antes requerían múltiples callbacks anidados —como pedir permisos, obtener coordenadas GPS y ejecutar una transacción en Firestore— se escriben de forma secuencial y legible con `suspend` y `.await()`, cancelándose solas en `viewModelScope` si la pantalla se cierra. Con **`StateFlow` y `combine`**, cambiar el semestre activo en la barra superior recalcula reactivamente cursos, matrículas, sesiones y reportes. Y mediante **`operator fun invoke`**, **`Result<T>`** y **funciones de extensión con lambdas con receptor**, logramos que utilidades críticas —como `writeInBatches`, que divide escrituras masivas en bloques de 500 documentos con `chunked(500)`— ocupen apenas cinco líneas limpias y reutilizables."

---

### Diapositiva 7 — Arquitectura Unificada (*Clean Architecture* + MVVM + Hilt)
- **Tiempo:** `08:30 – 10:00`
- **Texto para la diapositiva:**
  - **Título:** Arquitectura Desacoplada en Tres Capas (`com.edutrack`)
  - **Diagrama visual (o insertar `diag_clean_architecture.png`):**
    ```mermaid
    flowchart LR
        UI["Presentation\nCompose · 9 ViewModels · StateFlow"] -->|"Invoca"| DOM["Domain (Kotlin Puro)\n14 Modelos · 10 Interfaces · 20 UseCases"]
        DATA["Data\n12 DataSources · 9 DTOs · 9 Mappers"] -->|"Implementa"| DOM
        DATA -->|"Sincroniza"| CLOUD["Firebase + Sensores\nAuth · Firestore · Functions · GPS"]
    ```
  - **Dato clave para el jurado:** El paquete `domain` tiene **cero** importaciones de `android.*` o `com.google.firebase.*` → 100% testeable en milisegundos sobre la JVM.
- **Guion del expositor (Qué decir):**
  > "¿Cómo organizamos ese código para escalar sin acoplamiento? Aplicamos **Clean Architecture** junto con **MVVM** e inyección de dependencias con **Dagger Hilt**. La capa de **Presentación** en Jetpack Compose solo observa estados inmutables y envía eventos a 9 ViewModels. La capa de **Datos** encapsula sensores GPS, autenticación, Cloud Functions y las 9 colecciones de Firestore. Y en el centro, la capa de **Dominio** concentra los 20 casos de uso en Kotlin 100% puro: no conoce ni a Android ni a Firebase, lo que nos permitió automatizar pruebas estructurales ultrarrápidas y mantener las reglas académicas blindadas."

---

### Diapositiva 8 — Seguridad Serverless y Ciclo de Vida de Semestres
- **Tiempo:** `10:00 – 11:30`
- **Texto para la diapositiva:**
  - **Título:** Gobernanza Institucional: Cloud Functions y Ciclo Semestral
  - **Bloque 1 — Backend Administrativo (`Cloud Functions v2` + `firestore.rules`):**
    - `bootstrapAdmin`: aprovisiona el primer Admin con comparación criptográfica `timingSafeEqual`.
    - `createManagedUser` / `deleteManagedUser`: alta con enlace de contraseña **sin cerrar la sesión activa del Admin** y rollback automático.
    - `firestore.rules`: `roleOf(uid)` leído en servidor; impide auto-escalar a `ADMIN`.
  - **Bloque 2 — Máquina de Estados del Semestre (Unicidad + Integridad Histórica):**
    ```mermaid
    stateDiagram-v2
        PLANNING --> ACTIVE : Único período ACTIVE permitido
        ACTIVE --> CLOSING_RECORDS : Cierre de clases / Revisión de actas
        CLOSING_RECORDS --> CLOSED : Sellado histórico (Solo lectura total)
    ```
    - Edición controlada de parámetros (`UpdateSemesterUseCase`) y clonación limpia de oferta académica (`CloneSemesterOfferUseCase`).
- **Guion del expositor (Qué decir):**
  > "Al construir el MVP resolvimos un reto clásico de Firebase en Android: si un administrador crea un usuario desde el SDK del teléfono, Firebase reemplaza su sesión activa por la del usuario nuevo. Para evitarlo y elevar la seguridad, implementamos **Cloud Functions de segunda generación** con Admin SDK: el administrador crea docentes o coordinadores recibiendo un enlace oficial para que cada persona defina su contraseña, sin perder su sesión. Asimismo, modelamos el ciclo real universitario en cuatro estados: `PLANNING`, un único semestre `ACTIVE`, `CLOSING_RECORDS` para resolver justificaciones hasta la fecha de cierre de actas, y `CLOSED`, donde tanto la interfaz como los diez casos de uso de escritura bloquean cualquier modificación retroactiva."

---

### Diapositiva 9 — Motor Antifraude: QR Dinámico, `Source.SERVER` y Geocerca GPS
- **Tiempo:** `11:30 – 13:00`
- **Texto para la diapositiva:**
  - **Título:** Las 7 Barreras de `RegisterAttendanceUseCase`
  - **Secuencia visual compacta:**
    1. **Mapa de Aula (`OSMDroid`):** Docente fija coordenadas GPS reales + radio (`50 m`) y genera token QR único (`ZXing`, compartible por `FileProvider`).
    2. **Lectura Consistente (`Query.getServerFirst` → `Source.SERVER`):** Evita falsos rechazos por caché SQLite local obsoleta al escanear entre teléfonos distintos.
    3. **Vigencia y Matrícula:** Semestre `!= CLOSED`, ventana `[startTime, endTime]` y matrícula `ACTIVE`.
    4. **Geocerca Esférica de Haversine ($R = 6371\text{ km}$):** Valida distancia real en metros entre estudiante y aula.
    5. **Unicidad Transaccional y Puntualidad:** ID determinístico `UUID(sessionId + studentId)` en transacción; `<= 15 min` = `PRESENT`, `> 15 min` = `LATE`.
- **Guion del expositor (Qué decir):**
  > "El corazón antifraude del MVP une dos teléfonos en tiempo real. El docente abre la sesión visualizando su ubicación y el radio de 50 metros sobre cartografía libre **OSMDroid** —sin depender de llaves de pago— y proyecta el QR dinámico. Cuando el estudiante lo escanea con **CameraX y ML Kit**, aplicamos una decisión clave de ingeniería distribuida: nuestra extensión `getServerFirst` consulta `Source.SERVER` directamente en Firestore para evitar que la caché local del teléfono ignore sesiones recién creadas segundos antes por el docente. Luego valida vigencia, matrícula activa, distancia ortodrómica exacta mediante la **fórmula esférica de Haversine** con el GPS real del alumno, unicidad mediante un UUID determinístico dentro de una transacción —imposibilitando duplicados concurrentes— y clasifica automáticamente entre `Presente` y `Tardanza` a los 15 minutos."

---

### Diapositiva 10 — Panel CRUD del Coordinador y *Learning Analytics* (`< 70%`)
- **Tiempo:** `13:00 – 14:00`
- **Texto para la diapositiva:**
  - **Título:** Operación Ágil de Matrículas e Inteligencia contra la Deserción
  - **Mitad Izquierda — Panel CRUD Desplazable (`COORDINATOR`):**
    - Acceso directo en barra inferior + atajo `Matrículas (N)` desde cada curso.
    - `LazyColumn` unificado desplazable con KPIs en vivo (*Activas*, *Retiradas*, *Completadas*).
    - Buscador multicriterio, edición y **matrícula grupal atómica** (`CreateEnrollmentsBatchUseCase`).
  - **Mitad Derecha — *Learning Analytics* y Exportación Ejecutiva:**
    - Umbral de riesgo académico `< 70.0%` (`RoundingMode.HALF_UP`).
    - Exclusión matemática de cursos con `0` sesiones para no distorsionar el promedio global.
    - **PDF Ejecutivo de 5 bloques** (KPIs, *Bullet Chart* al 70% y foco de intervención) + **Excel `.xlsx` de 3 hojas** vía `MediaStore` / `FileProvider`.
- **Guion del expositor (Qué decir):**
  > "Para que el MVP sea ágil en la práctica diaria, dotamos al Coordinador de un **Panel CRUD completamente desplazable** con indicadores en vivo, filtros combinables e inscripción grupal atómica que detecta alumnos ya inscritos y registra secciones enteras en un solo lote. Y todos los registros alimentan nuestro motor de **Learning Analytics**: excluye asignaturas sin clases iniciadas para no sesgar los promedios, identifica estudiantes bajo el umbral crítico del 70% y genera localmente, sin pedir permisos invasivos de almacenamiento, tanto un libro Excel de tres hojas como un informe PDF ejecutivo con gráficos Bullet Chart listos para rectoría o coordinación."

---

### Diapositiva 11 — Demostración en Vivo del Sistema Unificado
- **Tiempo:** `14:00 – 17:00` *(3 minutos de recorrido fluido)*
- **Texto para la diapositiva:**
  - **Título:** Demostración en Vivo — Flujo Completo Multi-Rol
  - **Ruta en 4 pasos en pantalla (para que el jurado siga el hilo):**
    1. **Coordinador (`coordinador@edutrack.edu`):** Panel CRUD desplazable → verificar/inscribir matrícula grupal en `BD-204` y edición de semestre.
    2. **Docente (`docente@edutrack.edu`):** Abrir sesión en `BD-204` con mapa GPS `OSMDroid` (`50 m`) → proyectar Código QR dinámico.
    3. **Estudiante (`estudiante@edutrack.edu`):** Escanear QR con cámara + GPS activo → registro `Presente` en tiempo real y bloqueo de segundo escaneo.
    4. **Dashboard Analítico (`admin@edutrack.edu`):** Visualizar métricas / Banco `bench_*`, aprobar justificación viendo subir la asistencia global y abrir el **PDF Ejecutivo** exportado.
- **Guion del expositor durante la demo:**
  > *(Seguir la guía operativa de la sección final de este documento mientras se muestran las pantallas en vivo).*

---

### Diapositiva 12 — Cómo Llevamos la App a Producción (I): Toolchain y QA Automatizado *(Eje Prioritario 2)*
- **Tiempo:** `17:00 – 18:15`
- **Texto para la diapositiva:**
  - **Título:** Ingeniería hacia Producción: Toolchain Verificado y 87 Pruebas
  - **Matriz de Compatibilidad Seleccionada:**
    - `Gradle 9.6.0` + `AGP 9.3.1` (*Built-in Kotlin*) + `Kotlin 2.4.21` + `KSP 2.3.14` + `Hilt 2.60.1`
    - `Compose BOM 2026.09.00` + `Firebase BoM 35.2.0` (migración limpia post-`-ktx`) + `Apache POI 5.5.1` (bytecode seguro en D8)
    - Auditoría estática `lintDebug` superada (`LocalLocale` reactivo en Compose y `@OptIn` CameraX).
  - **Aseguramiento Automatizado (`./scripts/run-automated-tests.sh` en ~13 s):**
    - **87 pruebas estructurales y unitarias JUnit (17 suites, 0 fallos):** ramas temporales, Haversine, semestres `CLOSED`, mappers y ViewModels.
    - **11 bloques E2E en vivo (`verify-emulator-crud.mjs`):** Auth, CRUD en 9 colecciones, bloqueos `403` RBAC y Cloud Functions + pruebas multi-dispositivo en red Wi‑Fi LAN.
- **Guion del expositor (Qué decir):**
  > "Pasando al segundo eje prioritario: ¿cómo llevamos EduTrack desde el código local hasta un estándar real de **producción**? Primero aseguramos cimientos deterministas: no elegimos versiones al azar, sino una matriz 100% compatible con Gradle 9.6, AGP 9.3 con Kotlin integrado, Firebase BoM 35.2 ya migrado de los antiguos artefactos KTX y auditoría estática con Android Lint. Segundo, automatizamos la calidad: construimos **87 pruebas estructurales de caja blanca en 17 suites JUnit** que verifican cada rama lógica y borde matemático, junto con **11 etapas E2E** contra emuladores reales y pruebas multi-dispositivo en red Wi‑Fi local, todo ejecutable con un solo script en trece segundos."

---

### Diapositiva 13 — Cómo Llevamos la App a Producción (II): Hardening R8, Firma y CI/CD
- **Tiempo:** `18:15 – 19:30`
- **Texto para la diapositiva:**
  - **Título:** Empaquetado Release, Gestión de Secretos y Pipeline CI/CD
  - **Elemento visual:** Insertar diagrama `diag_mvp_to_production.png` o flujo de 4 controles productivos:
    1. **Aislamiento Hermético `debug` vs `release`:** En `release`, `BuildConfig.USE_FIREBASE_EMULATORS = false` y el Banco `bench_*` queda excluido.
    2. **Optimización y Ofuscación R8:** `isMinifyEnabled = true` + `isShrinkResources = true` con `proguard-rules.pro`.
    3. **Cero Secretos en Git + Firma Externa:** `google-services.json` y `.jks` fuera del repositorio; firma inyectada por variables `EDUTRACK_KEYSTORE_*` (`assembleRelease` / `bundleRelease` AAB).
    4. **GitHub Actions CI (`.github/workflows/android.yml`):** En cada `push`/`PR` a `main` restaura secretos en Base64 y ejecuta `assembleDebug` → `testDebugUnitTest` → `lintDebug` → `assembleRelease`.
- **Guion del expositor (Qué decir):**
  > "Finalmente, blindamos la salida a producción en `build.gradle.kts` y GitHub Actions. Separamos herméticamente las variantes `debug` y `release`: el paquete productivo fija `USE_FIREBASE_EMULATORS` en `false` —haciendo imposible que apunte por accidente a un servidor de pruebas—, activa **R8** para ofuscar código y reducir recursos, y jamás almacena llaves ni `google-services.json` en Git. La firma criptográfica para generar el Android App Bundle de Google Play se inyecta por variables de entorno seguras. Y en cada push a `main`, nuestro pipeline de **Integración Continua en GitHub Actions** levanta JDK 17 en limpio, corre las pruebas unitarias, verifica Android Lint, compila la variante Release con R8 y publica los reportes auditables."

---

### Diapositiva 14 — Conclusiones y Cierre de Defensa
- **Tiempo:** `19:30 – 20:00`
- **Texto para la diapositiva:**
  - **Título:** Conclusiones del MVP EduTrack
  - **4 Logros Verificables:**
    - **MVP Institucional Completo:** Resuelve fraude presencial, gestión semestral, matriculación segregada y analítica de deserción en un solo sistema unificado.
    - **Potencia de Kotlin `2.4.21`:** Código conciso, reactivo, libre de nulos y con dominio 100% desacoplado.
    - **Seguridad Multicapa:** Reglas en UI + Casos de Uso + Firestore Security Rules + Cloud Functions v2.
    - **Listo para Producción:** 87 pruebas estructurales + 11 bloques E2E + R8 + Firma desacoplada + CI/CD activo.
  - **Cierre:** *"Gracias por su atención. Quedo atento a las preguntas del jurado."*
- **Guion del expositor (Qué decir):**
  > "En conclusión, EduTrack demuestra que aplicando con rigor las bondades de Kotlin, Clean Architecture y automatización moderna es posible entregar un Producto Mínimo Viable institucionalmente completo: seguro en la nube, preciso en el aula mediante códigos QR dinámicos y geocerca GPS, respaldado por 87 pruebas estructurales y preparado de extremo a extremo para producción. Muchas gracias; quedo a disposición del jurado para sus preguntas."

---

## Guía Operativa Rápida para la Demo en Vivo (Diapositiva 11)

1. **Preparación antes de entrar (5 min antes):**
   - Encender emuladores en la laptop: `./scripts/start-emulators.sh` (confirmar semestre `2026-II` en `ACTIVE`).
   - Tener sesión abierta en **Coordinador** (`coordinador@edutrack.edu`), **Docente** (`docente@edutrack.edu`) y **Estudiante** (`estudiante@edutrack.edu`), con brillo de pantalla alto en el teléfono del Docente.
2. **Paso 1 — Coordinador (45 s):**
   - Mostrar la pestaña directa **Matrículas**, deslizar la lista completa para evidenciar fluidez, abrir **Grupal** mostrando cómo marca los alumnos ya inscritos activamente y confirmar que Sofía está activa en `BD-204`.
3. **Paso 2 — Docente (45 s):**
   - En `BD-204`, pulsar **Nueva Sesión**, activar GPS para enseñar el pin y el círculo de `50 m` en el mapa **OSMDroid** y abrir el **Código QR** con cuenta regresiva.
4. **Paso 3 — Estudiante (45 s):**
   - Con Sofía, pulsar **Escanear QR** apuntando al teléfono del Docente → mostrar el banner verde `Asistencia registrada correctamente: Presente` y escanear de nuevo para enseñar el bloqueo instantáneo de duplicados.
5. **Paso 4 — Analítica y PDF Ejecutivo (45 s):**
   - En *Dashboard → Reportes y Stats* (con datos reales o pulsando **Cargar Banco** para enseñar los 3 cursos y alumnos `< 70%`), pulsar **Exportar PDF** y mostrar en pantalla el reporte ejecutivo con tarjetas KPI, *Bullet Chart* al 70% y lista de intervención temprana.

---

## Tarjetas Rápidas de Respuesta para Preguntas del Jurado

- **¿Por qué dicen que EduTrack es un MVP si ya incluye roles, GPS, Cloud Functions y PDF?**
  Porque en ámbito institucional universitario ese es exactamente el circuito mínimo viable sin eslabones débiles: si quitas la geocerca GPS vuelve el fraude por foto; si quitas el ciclo semestral se corrompe el historial; si quitas las reglas en servidor cualquiera escala privilegios; y si quitas la alerta del 70% los datos no previenen deserción. Todo lo incluido responde directamente al problema nuclear con estándar productivo.
- **¿Qué ventaja concreta les dio Kotlin frente a Java en la práctica diaria del proyecto?**
  Tres decisivas: *Null Safety* en compilación para absorber documentos NoSQL sin caídas; `data class` inmutables con `.copy()` junto a *Coroutines* y `StateFlow` para sincronizar GPS, cámara y Firestore sin bloquear la UI; y expresividad de dominio con `operator fun invoke`, `Result<T>` y funciones de extensión como `writeInBatches(500)` y `getServerFirst`.
- **¿Cómo evitan que una compilación de producción apunte por error a los emuladores o exponga secretos?**
  En `app/build.gradle.kts`, el bloque `release` fuerza en tiempo de compilación `USE_FIREBASE_EMULATORS = false`, oculta el banco de pruebas debug, activa minificación y ofuscación R8, ignora `google-services.json` y `.jks` en Git e inyecta la firma criptográfica exclusivamente desde variables de entorno o secretos Base64 en GitHub Actions.
- **¿Cómo resolvieron la lectura inmediata del QR entre dos teléfonos distintos?**
  Reemplazando lecturas `.first()` sobre `addSnapshotListener` (que emitían primero la caché SQLite local vieja) por consultas puntuales `Query.getServerFirst(Source.SERVER)` en `getSessionByQrCode` y `getEnrollmentsByStudentOnce`, leyendo directo del servidor en milisegundos con fallback controlado si cae la red.

---

## Plan Maestro de Capturas de Pantalla y Recursos Visuales (Diapositivas 1 a 14)

Todos los recursos visuales para las 14 diapositivas (**22 archivos PNG en alta resolución**: 6 diagramas técnicos, 3 láminas de código/terminal/CI, 1 reporte PDF ejecutivo renderizado y 12 capturas móviles reales en orientación vertical `1080×2400` desde `emulator-5554`) **ya están generados, verificados y listos para arrastrar** desde la carpeta [`docs/assets_diapositivas/`](./assets_diapositivas/).

### 1. Matriz de Asignación Visual por Diapositiva

| Diap. | Tema de la Diapositiva | Archivo Visual a Insertar (`docs/assets_diapositivas/`) | Estado | Qué muestra y dónde ubicarla |
|---:|---|---|---|---|
| **1** | Portada Institucional | [`cap_01_login.png`](./assets_diapositivas/cap_01_login.png) | **YA LISTO** | Mitad derecha en *mockup* vertical: pantalla de Login de **EduTrack** limpia con el ícono de birrete morado. |
| **2** | Problema y Visión del MVP | [`cap_12_estudiante_asistencia_presente.png`](./assets_diapositivas/cap_12_estudiante_asistencia_presente.png) | **YA LISTO** | Derecha: pantalla del estudiante mostrando **Ubicación GPS** activa en verde + registros `PRESENTE`. |
| **3** | 1 App, 4 Roles Segregados | [`diag_semester_rbac.png`](./assets_diapositivas/diag_semester_rbac.png) + [`cap_coord_panel_matriculas.png`](./assets_diapositivas/cap_coord_panel_matriculas.png) | **YA LISTOS** | Izquierda: matriz de los 4 roles; derecha: encabezado `Panel Coordinador` mostrando acceso exclusivo a Matrículas. |
| **4** | Los 6 Pilares de Kotlin `2.4.21` | [`diag_kotlin_pillars.png`](./assets_diapositivas/diag_kotlin_pillars.png) | **YA LISTO** | Imagen central a ancho completo con los 6 pilares técnicos de Kotlin aplicados a EduTrack. |
| **5** | Kotlin (I): *Null Safety* + Compose | [`cap_02_ide_kotlin_domain.png`](./assets_diapositivas/cap_02_ide_kotlin_domain.png) | **YA LISTO** | Lámina de código mostrando el árbol puro `com.edutrack.domain` junto a `FirestoreSafeParsers.kt` y `RegisterAttendanceUseCase.kt`. |
| **6** | Kotlin (II): *Coroutines* + `StateFlow` | [`cap_coord_scroll_estudiantes.png`](./assets_diapositivas/cap_coord_scroll_estudiantes.png) | **YA LISTO** | Acompaña al *snippet* de `writeInBatches(500)` mostrando la lista reactiva filtrada por el `SelectedSemesterStore` (`2026-II`). |
| **7** | Arquitectura Limpia + MVVM + Hilt | [`diag_clean_architecture.png`](./assets_diapositivas/diag_clean_architecture.png) (+ opcional [`diag_firestore_er.png`](./assets_diapositivas/diag_firestore_er.png)) | **YA LISTOS** | Diagrama principal de las 3 capas (`Presentation` → `Domain` ← `Data`) y modelo lógico de las 9 colecciones en Firestore. |
| **8** | Seguridad Cloud Functions y Semestres | [`cap_05_admin_crear_usuario_link.png`](./assets_diapositivas/cap_05_admin_crear_usuario_link.png) + [`cap_08_semestre_historico_closed.png`](./assets_diapositivas/cap_08_semestre_historico_closed.png) | **YA LISTOS** | Dos capturas lado a lado: (1) modal `Usuario creado` con el enlace devuelto por `createManagedUser` y (2) banner de semestre `CLOSED` (`2026-I`) en solo lectura. |
| **9** | Motor Antifraude QR + `Source.SERVER` + GPS | [`diag_qr_gps_flow.png`](./assets_diapositivas/diag_qr_gps_flow.png) + [`cap_10_docente_mapa_osmdroid.png`](./assets_diapositivas/cap_10_docente_mapa_osmdroid.png) + [`cap_11_docente_qr_temporizador.png`](./assets_diapositivas/cap_11_docente_qr_temporizador.png) | **YA LISTOS** | Izquierda: flujo de validación; derecha: modal **Nueva Sesión** con pin en mapa **OSMDroid** junto al QR proyectado con temporizador en curso. |
| **10** | Panel CRUD Coordinador y *Learning Analytics* | [`cap_coord_matricula_grupal.png`](./assets_diapositivas/cap_coord_matricula_grupal.png) + [`cap_07_reporte_pdf_ejecutivo.png`](./assets_diapositivas/cap_07_reporte_pdf_ejecutivo.png) | **YA LISTOS** | Izquierda: modal **Matrícula grupal** detectando inscritos activos; derecha: página 1 del **PDF Ejecutivo** con *Bullet Chart* al `70%`. |
| **11** | Demostración en Vivo | [`cap_06_admin_dashboard_analytics.png`](./assets_diapositivas/cap_06_admin_dashboard_analytics.png) | **YA LISTO** | Captura de respaldo del Dashboard con métricas cargadas (`Resumen Académico Global` y cursos `BENCH-*`). |
| **12** | Producción (I): Toolchain y 87 Pruebas | [`cap_03_terminal_87_tests.png`](./assets_diapositivas/cap_03_terminal_87_tests.png) | **YA LISTO** | Salida real de `./scripts/run-automated-tests.sh` mostrando `BUILD SUCCESSFUL` (87 tests JUnit) y los 11 bloques E2E aprobados. |
| **13** | Producción (II): Hardening R8, Firma y CI/CD | [`diag_mvp_to_production.png`](./assets_diapositivas/diag_mvp_to_production.png) + [`cap_04_github_ci_release.png`](./assets_diapositivas/cap_04_github_ci_release.png) | **YA LISTOS** | Superior: diagrama de las 6 etapas a producción; inferior/derecha: bloque `release` R8 en `app/build.gradle.kts` y workflow `.github/workflows/android.yml`. |
| **14** | Conclusiones y Cierre | [`cap_13_estudiante_estadisticas_riesgo.png`](./assets_diapositivas/cap_13_estudiante_estadisticas_riesgo.png) | **YA LISTO** | Derecha: pestaña **Estadísticas** del estudiante mostrando porcentaje general de asistencia (`100.0%`) e indicadores en limpio. |

---

### 2. Catálogo Completo de los 22 Recursos en `docs/assets_diapositivas/`

- **Diagramas de arquitectura e ingeniería (`1600 px`, alta nitidez):**
  - [`diag_kotlin_pillars.png`](./assets_diapositivas/diag_kotlin_pillars.png) — Los 6 pilares de Kotlin `2.4.21` (Diapositiva 4).
  - [`diag_clean_architecture.png`](./assets_diapositivas/diag_clean_architecture.png) — Clean Architecture + MVVM + Hilt (Diapositiva 7).
  - [`diag_firestore_er.png`](./assets_diapositivas/diag_firestore_er.png) — Modelo lógico de las 9 colecciones en Cloud Firestore (Apoyo Diapositiva 7 o preguntas del jurado).
  - [`diag_semester_rbac.png`](./assets_diapositivas/diag_semester_rbac.png) — Ciclo de vida del semestre y matriz RBAC de los 4 roles (Diapositivas 3 y 8).
  - [`diag_qr_gps_flow.png`](./assets_diapositivas/diag_qr_gps_flow.png) — Flujo secuencial QR dinámico + `Source.SERVER` + Haversine (Diapositiva 9).
  - [`diag_mvp_to_production.png`](./assets_diapositivas/diag_mvp_to_production.png) — Ruta de 6 etapas desde el MVP hasta Release y CI/CD (Diapositiva 13).
- **Láminas técnicas de Código Kotlin, Suite de 87 Pruebas y CI/CD (`1500×900`):**
  - [`cap_02_ide_kotlin_domain.png`](./assets_diapositivas/cap_02_ide_kotlin_domain.png) — Árbol `com.edutrack.domain` puro + `FirestoreSafeParsers.kt` y `RegisterAttendanceUseCase.kt` (Diapositiva 5).
  - [`cap_03_terminal_87_tests.png`](./assets_diapositivas/cap_03_terminal_87_tests.png) — Ejecución real de `./scripts/run-automated-tests.sh` con `BUILD SUCCESSFUL` y validación E2E (Diapositiva 12).
  - [`cap_04_github_ci_release.png`](./assets_diapositivas/cap_04_github_ci_release.png) — Configuración R8 `release` (`app/build.gradle.kts`) y pipeline GitHub Actions (`.github/workflows/android.yml`) (Diapositiva 13).
- **Capturas reales de Login y Rol Administrador (`1080×2400` + PDF `1240×1755`):**
  - [`cap_01_login.png`](./assets_diapositivas/cap_01_login.png) — Pantalla institucional de inicio de sesión limpia (Diapositiva 1).
  - [`cap_05_admin_crear_usuario_link.png`](./assets_diapositivas/cap_05_admin_crear_usuario_link.png) — Modal `Usuario creado` mostrando el enlace de activación devuelto por `createManagedUser` sin perder la sesión del Admin (Diapositiva 8).
  - [`cap_06_admin_dashboard_analytics.png`](./assets_diapositivas/cap_06_admin_dashboard_analytics.png) — Dashboard analítico con Banco de Pruebas cargado y resumen global (Diapositiva 11).
  - [`cap_07_reporte_pdf_ejecutivo.png`](./assets_diapositivas/cap_07_reporte_pdf_ejecutivo.png) — Página 1 del Reporte PDF Ejecutivo nativo con 4 KPIs, *Bullet Chart* al `70%` y foco de intervención temprana (Diapositiva 10).
  - [`cap_08_semestre_historico_closed.png`](./assets_diapositivas/cap_08_semestre_historico_closed.png) — Semestre `2026-I` (`CLOSED`) mostrando el banner de consulta histórica y bloqueo de escritura (Diapositiva 8).
- **Capturas reales del Panel CRUD del Coordinador (`1080×2400`):**
  - [`cap_coord_panel_matriculas.png`](./assets_diapositivas/cap_coord_panel_matriculas.png) — Panel CRUD de Matrículas con KPIs, buscador y filtros (Diapositiva 3).
  - [`cap_coord_scroll_estudiantes.png`](./assets_diapositivas/cap_coord_scroll_estudiantes.png) — Vista desplazada completa mostrando múltiples estudiantes y acciones CRUD (Diapositiva 6).
  - [`cap_coord_matricula_grupal.png`](./assets_diapositivas/cap_coord_matricula_grupal.png) — Diálogo **Matrícula grupal** marcando estudiantes ya matriculados activamente (Diapositiva 10).
  - [`cap_coord_editar_matricula.png`](./assets_diapositivas/cap_coord_editar_matricula.png) — Diálogo **Editar matrícula** (apoyo adicional para preguntas sobre CRUD de matrículas).
- **Capturas reales de los Roles Docente y Estudiante (`1080×2400`):**
  - [`cap_10_docente_mapa_osmdroid.png`](./assets_diapositivas/cap_10_docente_mapa_osmdroid.png) — Modal **Nueva Sesión de Asistencia** con coordenadas GPS detectadas y mapa **OSMDroid** en vivo con pin del aula (Diapositiva 9).
  - [`cap_11_docente_qr_temporizador.png`](./assets_diapositivas/cap_11_docente_qr_temporizador.png) — Modal **Código QR de Asistencia** sobre el banner `SESIÓN EN CURSO` con temporizador regresivo en tiempo real (Diapositiva 9).
  - [`cap_12_estudiante_asistencia_presente.png`](./assets_diapositivas/cap_12_estudiante_asistencia_presente.png) — Pantalla **Mi Asistencia** de Sofía Martínez con tarjeta verde **Ubicación GPS** activa y registros `PRESENTE` (Diapositiva 2).
  - [`cap_13_estudiante_estadisticas_riesgo.png`](./assets_diapositivas/cap_13_estudiante_estadisticas_riesgo.png) — Pestaña **Estadísticas** del estudiante con `100.0%` de asistencia general y contadores desglosados (Diapositiva 14).

> **Consejo visual para PowerPoint / Canva:** Coloca máximo **1 diagrama o 2 capturas de teléfono verticales por diapositiva**, con borde redondeado suave y sombra ligera, para que el jurado lea sin esfuerzo desde el fondo del salón.

