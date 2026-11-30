# Bootstrap del primer ADMIN

La app nunca puede autoasignarse el rol `ADMIN`: el registro fuerza `STUDENT`
y las reglas de Firestore solo permiten cambiar roles a `ADMIN`/`COORDINATOR`.
Por eso el primer administrador se crea fuera del cliente, con una Cloud
Function protegida por un secreto.

## Preparación

1. Instalar dependencias:

   ```bash
   cd functions && npm install
   ```

2. Definir el secreto (elige un valor aleatorio largo; no lo subas al repo):

   ```bash
   firebase functions:secrets:set BOOTSTRAP_ADMIN_TOKEN
   ```

3. Desplegar reglas y función:

   ```bash
   firebase deploy --only firestore:rules,functions:bootstrapAdmin
   ```

   Si el proyecto no está en `us-central1`, añade `region: "tu-region"` a las
   opciones de `onRequest` en `index.js` antes de desplegar.

## Uso

1. Regístrate en la app con la cuenta que será administradora y cierra sesión
   (o mantén la sesión; no afecta al proceso).
2. Copia el `uid` de esa cuenta desde Firebase Console → Authentication.
3. Llama a la función:

   ```bash
   curl -X POST \
     -H "Content-Type: application/json" \
     -H "x-bootstrap-token: TU_SECRETO" \
     -d '{"uid":"UID_DEL_USUARIO"}' \
     "https://us-central1-TU_PROYECTO.cloudfunctions.net/bootstrapAdmin"
   ```

La función falla con `409` si ya existe un ADMIN, con `401` si el token no
coincide y con `404` si el `uid` no tiene documento en `users`.

## Después de usarla

Elimina la función y el secreto para reducir la superficie de ataque:

```bash
firebase functions:delete bootstrapAdmin
firebase functions:secrets:delete BOOTSTRAP_ADMIN_TOKEN
```

A partir de ahí, los roles los gestiona un ADMIN desde la propia app.
