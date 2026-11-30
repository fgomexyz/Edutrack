# EduTrack — guía de migración y puesta en forma

Este documento explica **por qué se colgaba Android Studio**, qué se cambió y cómo seguir creciendo sin volver a romper el build.

## 1. Por qué se colgaba

Hay que distinguir **dos problemas distintos** que parecían uno solo.

### 1.1 El build estaba roto (esto sí era Gradle)

El proyecto tenía cuatro problemas de base, ninguno en el código Kotlin:

| Problema | Consecuencia |
| --- | --- |
| No existía el *Gradle wrapper* (`gradlew`, `gradle/wrapper/*`) ni `~/.gradle` | El IDE no sabía qué Gradle usar y empezaba una sincronización desde cero en cada apertura. |
| AGP 8.5.1 + Kotlin 2.0.0 + KSP 2.0.0 (2024) frente a Android Studio 2026.2.1 (JBR 25, Gradle API 9.6) | Versiones incompatibles: el sync no podía completarse. |
| `compileSdk = 34` pero solo estaba instalada la plataforma 37 | El IDE intentaba descargar el SDK 34 en cada sync. |
| Falta `google-services.json` | El plugin de Google Services fallaba en la sincronización. |

Esto explicaba los errores de sincronización, pero **no el congelamiento de la interfaz**.

### 1.2 El congelamiento era del IDE (Skia + fontconfig)

Los *thread dumps* de `AWT-EventQueue-0` mostraban siempre el mismo sitio:

`org.jetbrains.skia.FontMgrKt._nDefault(Native Method)`

El hilo de la UI se quedaba creando el *font manager* de Skia cada vez que Android Studio dibujaba una pantalla Compose/Jewel:

1. el diálogo “Sign in to Google”,
2. la ventana de Gemini/Studio Bot,
3. las pestañas del editor.

Aparecían errores `Cannot create OpenGL context` y `[SKIKO] warn: Fallback to next API`, pero **no eran la causa**: al forzar `-Dskiko.renderApi=SOFTWARE` y `-Dsun.java2d.opengl=false` el bucle seguía.

La causa real estaba en `fontconfig`: exponía **583 fuentes**, 48 de ellas `.woff`/`.woff2` montadas desde `/run/host/fonts`. Skia se quedaba enumerándolas.

**Prueba decisiva:** arrancar Studio con un `FONTCONFIG_FILE` que solo veía un `.ttf` hizo que el IDE abriera completo y que apareciera el aviso de *parallel sync*, señal de que Gradle por fin arrancaba.

### 1.3 Arreglo permanente

Se creó `~/.config/fontconfig/fonts.conf` con un `<rejectfont>` para `*.woff` y `*.woff2`:

- fuentes visibles: **535** (antes 583);
- `fc-match sans` → `DejaVuSans.ttf`;
- no hace falta ninguna variable de entorno ni depender de archivos en `/tmp`.

Además se dejaron tres ajustes pequeños para que el arranque sea limpio:

- `com.google.gct.login2.ui.StartupSignInDialog.shownVersion=9999.9999` en `~/.config/Google/AndroidStudio2026.2.1/options/other.xml` → no vuelve a salir el diálogo de login de Google.
- `~/.config/Google/AndroidStudio2026.2.1/options/trusted-paths.xml` con la clave **`TRUSTED_PATHS`** → el proyecto ya nace confiable. Ojo: con `trustedPaths` en minúsculas Studio lo ignoraba; el nombre correcto sale del `@OptionTag("TRUSTED_PATHS")` del propio IDE.
- Si sale el aviso **“Enable Parallel Sync for this project”**, elegir esa opción (no “for all projects”): encaja con `org.gradle.parallel=true` y no es un error.

Las pruebas temporales ya se revirtieron: el plugin de Gemini vuelve a estar habilitado y `experimental.ui.switch` volvió a `"true"`.

## 2. Stack elegido (y por qué)

| Componente | Antes | Ahora | Motivo |
| --- | --- | --- | --- |
| Android Studio | 2026.2.1 | 2026.2.1 | Sin cambios. |
| Gradle | sin wrapper | **9.6.0** (wrapper) | Coincide con la API de Gradle que trae el IDE y es el mínimo de AGP 9.4/9.5. |
| AGP | 8.5.1 | **9.3.1** | Última versión *totalmente* cubierta por la matriz de compatibilidad de Kotlin 2.4.21. |
| Kotlin (KGP) | 2.0.0 | **2.4.21** | Última estable; el compilador de Compose viaja con Kotlin. |
| KSP | 2.0.0-1.0.22 | **2.3.14** | 2.3.13 tenía un bug que perdía código generado con Hilt; 2.3.14 lo corrige. |
| Hilt / Dagger | 2.51.1 | **2.60.1** | KSP es estable para Dagger desde 2.60. |
| Firebase BoM | 33.1.2 | **35.2.0** | Los módulos `-ktx` se eliminaron en BoM 34. |
| Compose BOM | 2024.06.00 | **2026.09.00** | Compose 1.12.1 + Material 3 1.4.0; funciona con el SDK 37 ya instalado. |
| compileSdk / targetSdk | 34 | **37** | Plataforma presente en `~/Android/Sdk`. |
| CameraX | 1.3.4 | **1.7.0** | Estable actual. |
| Coroutines | 1.8.1 | **1.11.0** | Estable actual. |
| POI | 5.2.5 | **5.5.1** | Se mantiene en 5.x: POI 6 compila para Java 17 y puede dar problemas con D8 en Android. |

> No elegimos "la versión más alta posible" sino **la combinación más reciente que todas las matrices dicen que funciona junta**. Esa es la base de un build robusto.

## 3. Cambios aplicados

### 3.1 Wrapper y propiedades de Gradle
- Se generaron `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` y `gradle-wrapper.properties` (Gradle 9.6.0).
- `gradle.properties` activa caché de configuración, caché de build y ejecución en paralelo.

### 3.2 AGP 9: Kotlin integrado (*built-in Kotlin*)
AGP 9 ya compila Kotlin sin el plugin `org.jetbrains.kotlin.android`. Por eso:
- Se quitó `alias(libs.plugins.kotlin.android)` del root y del módulo, y su definición del catálogo.
- Se fijó KGP 2.4.21 en el `buildscript` del root para que el compilador y el plugin de Compose usen esa versión.
- `android { kotlinOptions { jvmTarget = "17" } }` pasó a `kotlin { compilerOptions { jvmTarget = JVM_17 } }`.

### 3.3 Firebase: adiós a los módulos `-ktx`
`firebase-auth-ktx`, `firebase-firestore-ktx`, etc. ya no existen en BoM 34+. Ahora se usan `firebase-auth`, `firebase-firestore`, `firebase-storage` y `firebase-messaging`. Las extensiones KTX están dentro de los módulos principales, así que el código existente (`await()`, `toObject()`, `userProfileChangeRequest`) no necesitó cambios.

`app/google-services.json` está colocado con el `mobilesdk_app_id` de `com.edutrack`.

### 3.4 Deprecaciones corregidas
- `androidx.hilt.navigation.compose.hiltViewModel` → `androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel`.
- `androidx.compose.ui.platform.LocalLifecycleOwner` → `androidx.lifecycle.compose.LocalLifecycleOwner` (se añadió `lifecycle-runtime-compose`).
- `TabRow` → `PrimaryTabRow` (Material 3 1.4).
- `Modifier.menuAnchor()` → `Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)`.

### 3.5 Errores de lint corregidos
Lint detectó 4 errores reales que el compilador no ve:

1. **`Locale.getDefault()` dentro de composables** (3 usos: `AdminScreen` ×2, `StudentScreen` ×1). Es *no observable*: si el usuario cambia el idioma del sistema, la fecha no se actualiza. Se sustituyó por `LocalLocale.current.platformLocale`, que sí provoca recomposición.
2. **`String.format(...)` sin locale explícito** (3 usos). Se pasó el mismo `LocalLocale.current.platformLocale` para que el formato de porcentajes y tiempos sea predecible.
3. **`imageProxy.image` sin opt-in** en CameraX. Se añadió `@OptIn(ExperimentalGetImage::class)` al composable del escáner y, además, `app/lint.xml` declara el opt-in a nivel de módulo porque el detector de lint no lo propaga al lambda de `ImageAnalysis`.
4. **`ModifierParameter`**: `AdminScreen` tenía `modifier` después de otro parámetro opcional. Se reordenó para que sea el primer parámetro con valor por defecto (convención de Compose).

También se modernizaron 4 llamadas `UseKtx`: `Uri.parse` → `String.toUri()`, `Bitmap.createBitmap` → `createBitmap(...)` y `setPixel` → `bitmap.set(...)` (AndroidX movió estas extensiones al artefacto principal `core`, igual que Firebase).

> Quedan 7 avisos informativos: 5 de "hay versión más nueva" (Gradle, AGP, Compose BOM y POI ×2) y 2 del JAR externo de POI (`TrustAllX509TrustManager`). No rompen el build: las versiones están fijadas a propósito porque son la combinación compatible verificada, y el código del trust manager no es nuestro.

## 4. Cómo abrirlo ahora en Android Studio

1. Abre Android Studio normalmente (icono o `studio.sh`): ya no hace falta `FONTCONFIG_FILE` ni variables XDG especiales.
2. **File → Open** y elige la carpeta `Edutrack`.
3. El proyecto ya está marcado como confiable, así que no debería aparecer “Trust Project”. Si aparece una vez, haz clic en **Trust Project** y listo.
4. Si sale el aviso de sincronización paralela, elige **“Enable Parallel Sync for this project”**.
5. Deja que use el wrapper (Gradle 9.6). El IDE ya no tendrá que “adivinar” la versión.
6. Si el IDE pregunta por el *Gradle JDK*, **JDK 17** es la opción canónica (AGP 9 lo exige como mínimo). También funciona con el JBR 25 incluido en esta instalación, que es lo que se usó para validar el build.
7. Sincroniza: no debería descargar SDK 34 porque ya no se pide.

> En el log pueden quedar avisos antiguos de `Cannot create OpenGL context`. Con el filtro de fuentes ya no bloquean; no vuelvas a perseguir la aceleración por hardware.

### 4.1 Si parece que vuelve a congelarse

Primero identifica bien el proceso. En esta instalación el ejecutable nativo se llama **`studio`** (no `java` ni `studio.sh`):

```bash
pgrep -a studio
ls -la ~/.config/Google/AndroidStudio2026.2.1/.lock
```

- Si hay un PID, **`jcmd` funciona directamente sobre él**; no busques un `java` hijo.
- El icono del escritorio no abre una instancia nueva si ya hay una corriendo: Solo reutiliza esa ventana. Ciérrala con **File → Exit** (o `kill -TERM <PID>`) y espera a que desaparezca `.lock`.

Los spinners al abrir Edutrack desde **File → Open** suelen ser un sync completo, no un bloqueo. En el log `~/.cache/Google/AndroidStudio2026.2.1/log/idea.log` verás:

- `Started (TRIGGER_PROJECT_REOPEN) sync with Gradle for project 'Edutrack'.`, seguido de
- `Gradle sync finished in 1 m 20 s` y `BUILD SUCCESSFUL` en el daemon.

Ese primer sync tarda 1–2 minutos; durante ese tiempo el cierre de la ventana puede parecer que no responde. **Déjalo terminar una vez**: al cerrar limpio, el siguiente arranque pone `Up-to-date models found in the cache. Not invoking Gradle sync.` y abre al instante. Para evitar el selector de proyectos, usa el lanzador **`Android Studio (EduTrack)`** (`~/.local/share/applications/android-studio-edutrack.desktop`), que pasa la ruta directamente al ejecutable.

Si de verdad se bloquea, toma el *thread dump* del PID de `studio` y busca `FontMgr`:

```bash
PID=$(pgrep -f '/android-studio/bin/studio' | head -1)
$HOME/Descargas/android-studio-rabbit1-linux/android-studio/jbr/bin/jcmd $PID Thread.print > /tmp/studio-threads.txt
grep -A 6 'AWT-EventQueue-0' /tmp/studio-threads.txt
grep -A 6 FontMgr /tmp/studio-threads.txt
```

Si `AWT-EventQueue-0` está en `WAITING (parking)` dentro de `java.awt.EventQueue.getNextEvent`, **la UI está sana**. Si aparece `org.jetbrains.skia.FontMgrKt._nDefault`, revisa que `~/.config/fontconfig/fonts.conf` siga rechazando `*.woff`/`*.woff2` con `fc-list | grep -c woff` (debe dar `0`).

Si aparece `org.jetbrains.skia.FontMgrKt._nDefault`, revisa que `~/.config/fontconfig/fonts.conf` siga rechazando `*.woff`/`*.woff2` con `fc-list | grep -c woff` (debe dar `0`).

Comandos de verificación (desde la raíz del proyecto). En esta máquina no hay `java` en el PATH, así que apunta `JAVA_HOME` al JBR de Android Studio:

```bash
export JAVA_HOME="$HOME/Descargas/android-studio-rabbit1-linux/android-studio/jbr"
./gradlew help
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

Dentro del IDE no hace falta: Android Studio configura ese JDK automáticamente.

## 5. Validación final

Comando ejecutado con el wrapper y el JBR de Android Studio:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --no-daemon
```

Resultado:

- `:app:assembleDebug` → **BUILD SUCCESSFUL**. APK en `app/build/outputs/apk/debug/app-debug.apk`.
- `:app:testDebugUnitTest` → **BUILD SUCCESSFUL** con **6 suites y 32 pruebas unitarias** pasando (0 fallos, 0 errores) sobre ciclo de vida de semestres, clonación de oferta, integridad de períodos `CLOSED`, ViewModels y banco de pruebas de métricas.
- `:app:lintDebug` → **BUILD SUCCESSFUL**, informe con **0 errores y 7 warnings** (todos explicados arriba).

Los reportes quedan en `app/build/reports/lint-results-debug.html` y `.sarif`.

## 6. Qué sigue para llevarlo más lejos

Orden recomendado, de menor a mayor riesgo:

1. **Ampliar pruebas instrumentadas de UI.** La lógica de dominio y ViewModels ya cuenta con 32 pruebas unitarias; el siguiente paso natural son pruebas de UI en Compose (`ui-test-junit4`).
2. **Activar R8 en release.** Cambia `isMinifyEnabled = true` y revisa `proguard-rules.pro`.
3. **CI sencilla.** Un workflow que ejecute `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` con JDK 17 evita regresiones de versión.
4. **Migrar a Compose 1.13 / BOM 2026.11.01.** Requiere `compileSdk = 37.1` (descargar esa plataforma), AGP 9.5+ y revisar `Slider`, `RangeSlider` y `ExposedDropdownMenu`. Es el siguiente salto natural.
5. **Coil 3.** `io.coil-kt:coil-compose` 2.7 sigue funcionando; Coil 3 cambia el paquete a `coil3.compose` y merece un cambio dedicado.
6. **Modularización.** Hoy todo está en `:app`. Separar `core`, `data`, `domain` y `presentation` acelera builds y hace los tests más claros.

## 7. Regla práctica para futuras actualizaciones

Antes de subir una versión, revisa **las tres matrices juntas**:

- Kotlin/Gradle/AGP: https://kotlinlang.org/docs/gradle-configure-project.html
- AGP → Gradle mínimo y JDK: https://developer.android.com/build/releases/gradle-plugin
- Firebase BoM: https://firebase.google.com/support/release-notes/android

Si una sola librería queda fuera de la matriz, el build se vuelve frágil. Mejor quedarse una versión atrás que forzar una combinación no soportada.
