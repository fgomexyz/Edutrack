# Funciones administrativas de usuarios

## Prueba local sin facturación (con semilla y persistencia)

Las Cloud Functions (`createManagedUser` y `deleteManagedUser`), Auth y Firestore se
ejecutan localmente con **Firebase Local Emulator Suite** sin cambiar el proyecto al
plan Blaze ni desplegar recursos:

1. Instala las dependencias de Functions una sola vez:

   ```bash
   cd functions && npm install && cd ..
   ```

2. Desde la raíz del proyecto, inicia los emuladores con persistencia y datos semilla:

   ```bash
   ./scripts/start-emulators.sh
   ```

   - La primera vez (o ejecutando `./scripts/start-emulators.sh --reset`) siembra
     automáticamente 4 cuentas listas para probar cada rol (contraseña `password123`),
     el semestre activo `2026-II`, un semestre histórico cerrado `2026-I`, cursos y
     matrículas iniciales:
     - `admin@edutrack.edu` (`ADMIN`)
     - `coordinador@edutrack.edu` (`COORDINATOR`)
     - `docente@edutrack.edu` (`PROFESSOR`)
     - `estudiante@edutrack.edu` (`STUDENT`)
   - Todos los cambios CRUD que hagas se guardan automáticamente en `./emulator-data`
     al detener los emuladores (`Ctrl+C`) y se recargan en el siguiente arranque.
   - Usa `firebase.emulator.json` y `firestore.emulator.rules` para mantener las
     validaciones por rol permitiendo además el Banco de Pruebas (`bench_*`) en debug.

3. En otra terminal, compila e instala la variante `debug`:

   - En **Android Emulator**:
     ```bash
     ./gradlew installDebug
     ```
   - En **teléfono físico** conectado a la misma red Wi-Fi (reemplaza por la IP local
     de tu PC):
     ```bash
     ./gradlew installDebug -PfirebaseEmulatorHost=192.168.1.X
     ```

4. Opcional: verifica de extremo a extremo el CRUD, reglas y Cloud Functions contra los
   emuladores activos:

   ```bash
   node scripts/verify-emulator-crud.mjs
   ```

> La interfaz web de los emuladores queda disponible en `http://localhost:4000`.
> Los builds `debug` apuntan a los emuladores por defecto (`USE_FIREBASE_EMULATORS = true`);
> los builds `release` siempre apuntan a Firebase en producción.

## Crear usuarios desde el panel

El panel administrativo crea cuentas con la función callable `createManagedUser`.
La función verifica la sesión y el rol del solicitante, crea la cuenta en Firebase
Authentication y el perfil en Firestore, y devuelve un enlace para que la persona
establezca su contraseña. El cliente no recibe ni guarda una contraseña temporal.

Despliega la función en `us-central1`:

```bash
firebase deploy --only functions:createManagedUser
```

ADMIN puede crear estudiantes, docentes y coordinadores. COORDINATOR puede crear
estudiantes y docentes. La función no permite crear otra cuenta ADMIN. El enlace
se comparte desde la app con el usuario; Firebase no envía el correo automáticamente.

En uso normal, la app requiere que `createManagedUser` esté desplegada. En la
prueba local, basta con mantener activo el emulador de Functions.

## Bootstrap del primer ADMIN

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

3. Desplegar reglas y función de bootstrap:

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

## Después del bootstrap

Elimina únicamente la función de bootstrap y el secreto para reducir la superficie
de ataque. Mantén `createManagedUser` desplegada para el panel administrativo:

```bash
firebase functions:delete bootstrapAdmin
firebase functions:secrets:delete BOOTSTRAP_ADMIN_TOKEN
```
