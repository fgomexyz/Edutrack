# Firma de la build release

La configuración de firma no está versionada. Se leen estas propiedades desde
`~/.gradle/gradle.properties` (global, fuera del repo) o desde variables de entorno:

| Propiedad Gradle | Variable de entorno | Descripción |
| --- | --- | --- |
| `edutrack.keystore.path` | `EDUTRACK_KEYSTORE_PATH` | Ruta al `.jks`/`.keystore` |
| `edutrack.keystore.password` | `EDUTRACK_KEYSTORE_PASSWORD` | Contraseña del keystore |
| `edutrack.key.alias` | `EDUTRACK_KEY_ALIAS` | Alias de la clave |
| `edutrack.key.password` | `EDUTRACK_KEY_PASSWORD` | Contraseña de la clave |

Ejemplo en `~/.gradle/gradle.properties`:

```properties
edutrack.keystore.path=/ruta/segura/edutrack-release.jks
edutrack.keystore.password=...
edutrack.key.alias=edutrack
edutrack.key.password=...
```

Luego:

```bash
./gradlew :app:assembleRelease :app:bundleRelease
```

Si no se configura el keystore, `assembleRelease` genera un artefacto sin firmar:
sirve para validar la compilación y R8, pero **no** para publicar en Play Store.
Nunca subas el keystore ni sus contraseñas al repositorio.
