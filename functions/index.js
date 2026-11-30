const crypto = require("crypto");
const { onRequest } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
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
