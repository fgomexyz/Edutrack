const crypto = require("crypto");
const { HttpsError, onCall, onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { getAuth } = require("firebase-admin/auth");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");

initializeApp();

const db = getFirestore();
const bootstrapToken = defineSecret("BOOTSTRAP_ADMIN_TOKEN");

/**
 * Promueve a ADMIN un usuario ya registrado. Solo puede ejecutarse una vez:
 * si ya existe cualquier ADMIN, la petición se rechaza.
 *
 * Se usa Admin SDK, por lo que escribe en Firestore sin pasar por las reglas
 * del cliente. El token secreto se compara en tiempo constante para evitar
 * filtraciones por timing.
 *
 * Después de usarlo, ELIMINA la función (ver functions/README.md).
 */
function tokenMatches(received, expected) {
  if (typeof received !== "string" || typeof expected !== "string") return false;
  const a = Buffer.from(received, "utf8");
  const b = Buffer.from(expected, "utf8");
  return a.length === b.length && crypto.timingSafeEqual(a, b);
}

exports.bootstrapAdmin = onRequest(
  { secrets: [bootstrapToken] },
  async (req, res) => {
    res.set("Cache-Control", "no-store");

    if (req.method !== "POST") {
      res.status(405).send("Método no permitido");
      return;
    }

    if (!tokenMatches(req.get("x-bootstrap-token"), bootstrapToken.value())) {
      res.status(401).send("No autorizado");
      return;
    }

    const uid = req.body && req.body.uid;
    if (typeof uid !== "string" || uid.length === 0 || uid.length > 128) {
      res.status(400).send("Solicitud inválida");
      return;
    }

    try {
      const admins = await db
        .collection("users")
        .where("role", "==", "ADMIN")
        .limit(1)
        .get();

      if (!admins.empty) {
        res.status(409).send("Ya existe un administrador");
        return;
      }

      const userRef = db.collection("users").doc(uid);
      const user = await userRef.get();
      if (!user.exists) {
        res.status(404).send("Usuario no encontrado");
        return;
      }

      await userRef.update({ role: "ADMIN" });
      res.status(200).send("Rol ADMIN asignado correctamente");
    } catch (error) {
      console.error("bootstrapAdmin falló:", error);
      res.status(500).send("Error interno");
    }
  }
);

/**
 * Crea una cuenta administrada sin cambiar la sesión Firebase del administrador.
 * El nuevo usuario recibe un enlace para establecer su propia contraseña.
 */
exports.createManagedUser = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Debes iniciar sesión para crear usuarios.");
  }

  const callerSnapshot = await db.collection("users").doc(request.auth.uid).get();
  const callerRole = callerSnapshot.get("role");
  if (!["ADMIN", "COORDINATOR"].includes(callerRole)) {
    throw new HttpsError("permission-denied", "Solo administración puede crear usuarios.");
  }

  const { email, displayName, role } = request.data || {};
  const normalizedEmail = typeof email === "string" ? email.trim().toLowerCase() : "";
  const normalizedName = typeof displayName === "string" ? displayName.trim() : "";
  const supportedRoles = ["STUDENT", "PROFESSOR", "COORDINATOR"];

  if (
    normalizedEmail.length > 254 ||
    !/^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(normalizedEmail)
  ) {
    throw new HttpsError("invalid-argument", "El correo electrónico no es válido.");
  }
  if (!normalizedName || normalizedName.length > 150) {
    throw new HttpsError("invalid-argument", "El nombre debe tener entre 1 y 150 caracteres.");
  }
  if (!supportedRoles.includes(role)) {
    throw new HttpsError("invalid-argument", "El rol seleccionado no se puede crear.");
  }
  if (role === "COORDINATOR" && callerRole !== "ADMIN") {
    throw new HttpsError("permission-denied", "Solo un administrador puede crear coordinadores.");
  }

  const auth = getAuth();
  let createdUser;
  try {
    createdUser = await auth.createUser({
      email: normalizedEmail,
      displayName: normalizedName,
    });
    const passwordResetLink = await auth.generatePasswordResetLink(normalizedEmail);
    await db.collection("users").doc(createdUser.uid).create({
      id: createdUser.uid,
      name: normalizedName,
      email: normalizedEmail,
      role,
      profilePictureUrl: null,
    });

    return {
      uid: createdUser.uid,
      email: normalizedEmail,
      displayName: normalizedName,
      role,
      passwordResetLink,
    };
  } catch (error) {
    if (createdUser) {
      await auth.deleteUser(createdUser.uid).catch((rollbackError) => {
        console.error("No se pudo revertir la cuenta recién creada:", rollbackError);
      });
    }
    if (error.code === "auth/email-already-exists") {
      throw new HttpsError("already-exists", "Ya existe una cuenta con ese correo.");
    }
    console.error("createManagedUser falló:", error);
    throw new HttpsError("internal", "No se pudo crear la cuenta. Inténtalo de nuevo.");
  }
});

/**
 * Elimina un usuario administrado tanto de Firestore (`users/{uid}`) como de
 * Firebase Authentication. Impide auto-eliminarse o eliminar una cuenta ADMIN
 * si quien llama no es ADMIN.
 */
exports.deleteManagedUser = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Debes iniciar sesión para eliminar usuarios.");
  }

  const callerSnapshot = await db.collection("users").doc(request.auth.uid).get();
  const callerRole = callerSnapshot.get("role");
  if (!["ADMIN", "COORDINATOR"].includes(callerRole)) {
    throw new HttpsError("permission-denied", "Solo administración puede eliminar usuarios.");
  }

  const targetUid = typeof request.data?.uid === "string" ? request.data.uid.trim() : "";
  if (!targetUid || targetUid.length > 128) {
    throw new HttpsError("invalid-argument", "El identificador del usuario no es válido.");
  }
  if (targetUid === request.auth.uid) {
    throw new HttpsError("failed-precondition", "No puedes eliminar tu propia cuenta mientras tienes la sesión activa.");
  }

  const targetRef = db.collection("users").doc(targetUid);
  const targetSnapshot = await targetRef.get();
  if (targetSnapshot.exists && targetSnapshot.get("role") === "ADMIN" && callerRole !== "ADMIN") {
    throw new HttpsError("permission-denied", "Solo un administrador puede eliminar otra cuenta ADMIN.");
  }

  try {
    await targetRef.delete();
    try {
      await getAuth().deleteUser(targetUid);
    } catch (authError) {
      if (authError.code !== "auth/user-not-found") {
        throw authError;
      }
    }
    return { deletedUid: targetUid };
  } catch (error) {
    console.error("deleteManagedUser falló:", error);
    throw new HttpsError("internal", "No se pudo eliminar el usuario. Inténtalo de nuevo.");
  }
});
