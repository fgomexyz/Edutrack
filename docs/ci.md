# CI de Android

El flujo `.github/workflows/android.yml` compila, ejecuta tests y lint en cada push o PR a `main`.

El repositorio no versiona `app/google-services.json` porque contiene una clave de API.
Para que CI pueda compilar, crea el secreto de repositorio `GOOGLE_SERVICES_JSON_BASE64`
con el contenido del archivo codificado en Base64.

Generación local del valor (sin imprimir la clave):

```bash
base64 -w0 app/google-services.json > /tmp/edutrack-google-services.b64
```

En macOS:

```bash
base64 < app/google-services.json | tr -d '\n' > /tmp/edutrack-google-services.b64
```

Copia el contenido de `/tmp/edutrack-google-services.b64` como secreto del repositorio
y elimina el archivo temporal. No subas el JSON ni el Base64 al repositorio.

El build de release en CI no está firmado: valida compilación y R8, pero no sirve para
publicación. La firma se configura como se describe en `docs/release-signing.md`.
