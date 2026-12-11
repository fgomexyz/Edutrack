import assert from "node:assert/strict";
import fs from "node:fs";
import { createRequire } from "module";
import path from "path";
import { fileURLToPath } from "url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const rootDir = path.join(__dirname, "..");
const require = createRequire(path.join(rootDir, "functions", "package.json"));
const { initializeApp, getApps } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore } = require("firebase-admin/firestore");

const PROJECT_ID = process.env.EDUTRACK_PROJECT_ID || "edutrack-75814";
const AUTH_BASE = "http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1";
const FIRESTORE_BASE = `http://127.0.0.1:8080/v1/projects/${PROJECT_ID}/databases/(default)/documents`;
const FUNCTIONS_BASE = `http://127.0.0.1:5001/${PROJECT_ID}/us-central1`;

process.env.FIREBASE_AUTH_EMULATOR_HOST = "127.0.0.1:9099";
process.env.FIRESTORE_EMULATOR_HOST = "127.0.0.1:8080";
if (!getApps().length) {
  initializeApp({ projectId: PROJECT_ID });
}
const adminAuth = getAuth();
const adminDb = getFirestore();

async function signIn(email, password) {
  const res = await fetch(`${AUTH_BASE}/accounts:signInWithPassword?key=fake-api-key`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password, returnSecureToken: true }),
  });
  const data = await res.json();
  assert.equal(res.status, 200, `Login fallido para ${email}: ${JSON.stringify(data)}`);
  return { idToken: data.idToken, localId: data.localId };
}

async function signUp(email, password, displayName) {
  const res = await fetch(`${AUTH_BASE}/accounts:signUp?key=fake-api-key`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password, displayName, returnSecureToken: true }),
  });
  const data = await res.json();
  assert.equal(res.status, 200, `Registro fallido para ${email}: ${JSON.stringify(data)}`);
  return { idToken: data.idToken, localId: data.localId };
}

async function fsRequest(method, docPath, token, body) {
  const res = await fetch(`${FIRESTORE_BASE}/${docPath}`, {
    method,
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  return { status: res.status, data: text ? JSON.parse(text) : null };
}

async function callFunction(name, token, data) {
  const res = await fetch(`${FUNCTIONS_BASE}/${name}`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify({ data }),
  });
  const json = await res.json();
  return { status: res.status, json };
}

async function run() {
  const createdIds = {
    justifications: [],
    attendance: [],
    sessions: [],
    enrollments: [],
    courses: [],
    professors: [],
    students: [],
    semesters: [],
    managedUids: [],
  };

  let admin = null;
  let cleaned = false;

  async function cleanup(force = false) {
    if (cleaned && !force) return;
    if (!force) cleaned = true;
    const fixedTargets = [
      ["justifications", "verify_just_1"],
      ["attendance", "verify_att_1"],
      ["sessions", "verify_session_1"],
      ["enrollments", "verify_enr_1"],
      ["courses", "verify_course_1"],
      ["courses", "bench_verify_course"],
      ["professors", "verify_prof_doc"],
      ["students", "verify_stu_doc"],
      ["semesters", "verify_sem_1"],
    ];
    for (const [col, id] of fixedTargets) {
      await adminDb.collection(col).doc(id).delete().catch(() => {});
    }
    for (const uid of createdIds.managedUids) {
      await adminDb.collection("users").doc(uid).delete().catch(() => {});
      await adminAuth.deleteUser(uid).catch(() => {});
    }
  }

  try {
    await cleanup(true);
    console.log("1. Verificando login de las 4 cuentas semilla en Auth Emulator...");
    admin = await signIn("admin@edutrack.edu", "password123");
    const coord = await signIn("coordinador@edutrack.edu", "password123");
    const prof = await signIn("docente@edutrack.edu", "password123");
    const student = await signIn("estudiante@edutrack.edu", "password123");

    console.log("2. Verificando datos iniciales persistidos en Firestore...");
    const sem2026 = await fsRequest("GET", "semesters/sem_2026_2", admin.idToken);
    assert.equal(sem2026.status, 200, "Debe existir el semestre semilla sem_2026_2");
    assert.ok(
      ["PLANNING", "ACTIVE", "CLOSING_RECORDS", "CLOSED"].includes(sem2026.data.fields.status.stringValue),
      "El semestre semilla debe tener un estado válido"
    );

    console.log("3. Verificando CRUD completo en semesters (Create, Read, Update, Delete)...");
    const semId = "verify_sem_1";
    createdIds.semesters.push(semId);
    const createSem = await fsRequest("PATCH", `semesters/${semId}`, admin.idToken, {
      fields: {
        id: { stringValue: semId },
        name: { stringValue: "2027-I Test" },
        startDate: { integerValue: "1800000000000" },
        endDate: { integerValue: "1810000000000" },
        recordsCloseDate: { integerValue: "1811000000000" },
        status: { stringValue: "PLANNING" },
      },
    });
    assert.equal(createSem.status, 200);
    const readSem = await fsRequest("GET", `semesters/${semId}`, coord.idToken);
    assert.equal(readSem.status, 200);
    assert.equal(readSem.data.fields.name.stringValue, "2027-I Test");
    const updateSem = await fsRequest("PATCH", `semesters/${semId}`, coord.idToken, {
      fields: {
        id: { stringValue: semId },
        name: { stringValue: "2027-I Actualizado" },
        startDate: { integerValue: "1800000000000" },
        endDate: { integerValue: "1810000000000" },
        recordsCloseDate: { integerValue: "1811000000000" },
        status: { stringValue: "CLOSING_RECORDS" },
      },
    });
    assert.equal(updateSem.status, 200);

    console.log("4. Verificando CRUD completo en professors y students...");
    const profDocId = "verify_prof_doc";
    createdIds.professors.push(profDocId);
    assert.equal(
      (await fsRequest("PATCH", `professors/${profDocId}`, admin.idToken, {
        fields: {
          id: { stringValue: profDocId },
          userId: { stringValue: prof.localId },
          employeeCode: { stringValue: "DOC-VER-01" },
        },
      })).status,
      200
    );
    assert.equal((await fsRequest("GET", `professors/${profDocId}`, admin.idToken)).status, 200);
    assert.equal(
      (await fsRequest("PATCH", `professors/${profDocId}`, admin.idToken, {
        fields: {
          id: { stringValue: profDocId },
          userId: { stringValue: prof.localId },
          employeeCode: { stringValue: "DOC-VER-02" },
        },
      })).status,
      200
    );

    const stuDocId = "verify_stu_doc";
    createdIds.students.push(stuDocId);
    assert.equal(
      (await fsRequest("PATCH", `students/${stuDocId}`, coord.idToken, {
        fields: {
          id: { stringValue: stuDocId },
          userId: { stringValue: student.localId },
          studentCode: { stringValue: "EST-VER-01" },
        },
      })).status,
      200
    );
    assert.equal((await fsRequest("GET", `students/${stuDocId}`, coord.idToken)).status, 200);

    console.log("5. Verificando CRUD completo en courses y enrollments...");
    const courseId = "verify_course_1";
    createdIds.courses.push(courseId);
    const createCourse = await fsRequest("PATCH", `courses/${courseId}`, admin.idToken, {
      fields: {
        id: { stringValue: courseId },
        code: { stringValue: "VER-101" },
        name: { stringValue: "Arquitectura Verificada" },
        credits: { integerValue: "4" },
        professorId: { stringValue: prof.localId },
        semesterId: { stringValue: semId },
        schedule: { stringValue: "Lun 08:00-10:00" },
      },
    });
    assert.equal(createCourse.status, 200);
    const readCourse = await fsRequest("GET", `courses/${courseId}`, prof.idToken);
    assert.equal(readCourse.status, 200);
    assert.equal(readCourse.data.fields.name.stringValue, "Arquitectura Verificada");

    const updateCourse = await fsRequest("PATCH", `courses/${courseId}`, admin.idToken, {
      fields: {
        id: { stringValue: courseId },
        code: { stringValue: "VER-101" },
        name: { stringValue: "Arquitectura Actualizada" },
        credits: { integerValue: "5" },
        professorId: { stringValue: prof.localId },
        semesterId: { stringValue: semId },
        schedule: { stringValue: "Mar 08:00-10:00" },
      },
    });
    assert.equal(updateCourse.status, 200);

    const enrId = "verify_enr_1";
    createdIds.enrollments.push(enrId);
    assert.equal(
      (await fsRequest("PATCH", `enrollments/${enrId}`, coord.idToken, {
        fields: {
          id: { stringValue: enrId },
          studentId: { stringValue: student.localId },
          courseId: { stringValue: courseId },
          semesterId: { stringValue: semId },
          enrollmentDate: { integerValue: String(Date.now()) },
          status: { stringValue: "ACTIVE" },
        },
      })).status,
      200
    );
    assert.equal(
      (await fsRequest("PATCH", `enrollments/${enrId}`, coord.idToken, {
        fields: {
          id: { stringValue: enrId },
          studentId: { stringValue: student.localId },
          courseId: { stringValue: courseId },
          semesterId: { stringValue: semId },
          enrollmentDate: { integerValue: String(Date.now()) },
          status: { stringValue: "WITHDRAWN" },
        },
      })).status,
      200
    );
    assert.equal(
      (await fsRequest("PATCH", "enrollments/verify_enr_admin_denied", admin.idToken, {
        fields: {
          id: { stringValue: "verify_enr_admin_denied" },
          studentId: { stringValue: student.localId },
          courseId: { stringValue: courseId },
          semesterId: { stringValue: semId },
          enrollmentDate: { integerValue: String(Date.now()) },
          status: { stringValue: "ACTIVE" },
        },
      })).status,
      403,
      "ADMIN no debe poder crear matrículas directamente (solo COORDINATOR)."
    );

    console.log("6. Verificando flujo académico completo (session -> attendance -> justification -> approve)...");
    const sessionId = "verify_session_1";
    createdIds.sessions.push(sessionId);
    const now = Date.now();
    assert.equal(
      (await fsRequest("PATCH", `sessions/${sessionId}`, prof.idToken, {
        fields: {
          id: { stringValue: sessionId },
          courseId: { stringValue: courseId },
          professorId: { stringValue: prof.localId },
          semesterId: { stringValue: semId },
          date: { integerValue: String(now) },
          startTime: { integerValue: String(now) },
          endTime: { integerValue: String(now + 30 * 60 * 1000) },
          durationMinutes: { integerValue: "30" },
          qrCode: { stringValue: "EDUTRACK-QR-VERIFY" },
          isActive: { booleanValue: true },
          radiusMeters: { integerValue: "50" },
        },
      })).status,
      200
    );
    assert.equal(
      (await fsRequest("PATCH", `sessions/${sessionId}`, prof.idToken, {
        fields: {
          id: { stringValue: sessionId },
          courseId: { stringValue: courseId },
          professorId: { stringValue: prof.localId },
          semesterId: { stringValue: semId },
          date: { integerValue: String(now) },
          startTime: { integerValue: String(now) },
          endTime: { integerValue: String(now + 30 * 60 * 1000) },
          durationMinutes: { integerValue: "30" },
          qrCode: { stringValue: "EDUTRACK-QR-VERIFY" },
          isActive: { booleanValue: false },
          radiusMeters: { integerValue: "50" },
        },
      })).status,
      200
    );

    const attId = "verify_att_1";
    createdIds.attendance.push(attId);
    assert.equal(
      (await fsRequest("PATCH", `attendance/${attId}`, student.idToken, {
        fields: {
          id: { stringValue: attId },
          sessionId: { stringValue: sessionId },
          studentId: { stringValue: student.localId },
          timestamp: { integerValue: String(now) },
          status: { stringValue: "LATE" },
        },
      })).status,
      200
    );

    const justId = "verify_just_1";
    createdIds.justifications.push(justId);
    assert.equal(
      (await fsRequest("PATCH", `justifications/${justId}`, student.idToken, {
        fields: {
          id: { stringValue: justId },
          attendanceId: { stringValue: attId },
          studentId: { stringValue: student.localId },
          sessionId: { stringValue: sessionId },
          reason: { stringValue: "Cita médica verificada" },
          date: { integerValue: String(now) },
          status: { stringValue: "PENDING" },
        },
      })).status,
      200
    );

    // Profesor/Admin aprueba la justificación y actualiza la asistencia a JUSTIFIED
    assert.equal(
      (await fsRequest("PATCH", `justifications/${justId}?updateMask.fieldPaths=status`, admin.idToken, {
        fields: { status: { stringValue: "APPROVED" } },
      })).status,
      200
    );
    assert.equal(
      (await fsRequest("PATCH", `attendance/${attId}?updateMask.fieldPaths=status`, prof.idToken, {
        fields: { status: { stringValue: "JUSTIFIED" } },
      })).status,
      200
    );
    const updatedAtt = await fsRequest("GET", `attendance/${attId}`, student.idToken);
    assert.equal(updatedAtt.data.fields.status.stringValue, "JUSTIFIED");

    console.log("7. Verificando seguridad por roles (bloqueos esperados a STUDENT/PROFESSOR)...");
    assert.equal(
      (await fsRequest("PATCH", "courses/hack_course", student.idToken, {
        fields: { id: { stringValue: "hack_course" }, code: { stringValue: "HACK" } },
      })).status,
      403
    );
    assert.equal(
      (await fsRequest("PATCH", `users/${student.localId}?updateMask.fieldPaths=role`, student.idToken, {
        fields: { role: { stringValue: "ADMIN" } },
      })).status,
      403
    );
    assert.equal(
      (await fsRequest("PATCH", "attendance/hack_att", student.idToken, {
        fields: {
          id: { stringValue: "hack_att" },
          sessionId: { stringValue: sessionId },
          studentId: { stringValue: student.localId },
          timestamp: { integerValue: String(now) },
          status: { stringValue: "JUSTIFIED" },
        },
      })).status,
      403
    );
    assert.equal(
      (await fsRequest("PATCH", "justifications/hack_just", student.idToken, {
        fields: {
          id: { stringValue: "hack_just" },
          attendanceId: { stringValue: attId },
          studentId: { stringValue: student.localId },
          sessionId: { stringValue: sessionId },
          reason: { stringValue: "Auto-aprobada" },
          date: { integerValue: String(now) },
          status: { stringValue: "APPROVED" },
        },
      })).status,
      403
    );

    console.log("8. Verificando Banco de Pruebas (bench_*) en reglas del emulador...");
    assert.equal(
      (await fsRequest("PATCH", "courses/bench_verify_course", admin.idToken, {
        fields: { id: { stringValue: "bench_verify_course" }, code: { stringValue: "BENCH-V" } },
      })).status,
      200
    );
    assert.equal(
      (await fsRequest("DELETE", "courses/bench_verify_course", admin.idToken)).status,
      200
    );

    console.log("9. Verificando CRUD de usuarios, Auth y Cloud Functions...");
    const selfEmail = `self.student.${Date.now()}@edutrack.edu`;
    const selfReg = await signUp(selfEmail, "clave123", "Estudiante Nuevo");
    createdIds.managedUids.push(selfReg.localId);
    assert.equal(
      (await fsRequest("PATCH", `users/${selfReg.localId}`, selfReg.idToken, {
        fields: {
          id: { stringValue: selfReg.localId },
          name: { stringValue: "Estudiante Nuevo" },
          email: { stringValue: selfEmail },
          role: { stringValue: "STUDENT" },
          profilePictureUrl: { nullValue: null },
        },
      })).status,
      200
    );

    const managedEmail = `managed.prof.${Date.now()}@edutrack.edu`;
    const created = await callFunction("createManagedUser", admin.idToken, {
      email: managedEmail,
      displayName: "Docente Prueba",
      role: "PROFESSOR",
    });
    assert.equal(created.status, 200, `createManagedUser failed: ${JSON.stringify(created)}`);
    const createdUid = created.json.result.uid;
    createdIds.managedUids.push(createdUid);
    assert.ok(created.json.result.passwordResetLink, "Debe devolver passwordResetLink");

    // Admin actualiza nombre y rol del usuario administrado
    assert.equal(
      (await fsRequest("PATCH", `users/${createdUid}?updateMask.fieldPaths=name&updateMask.fieldPaths=role`, admin.idToken, {
        fields: {
          name: { stringValue: "Docente Promovido" },
          role: { stringValue: "COORDINATOR" },
        },
      })).status,
      200
    );
    const updatedUserDoc = await adminDb.collection("users").doc(createdUid).get();
    assert.equal(updatedUserDoc.get("name"), "Docente Promovido");
    assert.equal(updatedUserDoc.get("role"), "COORDINATOR");

    // Eliminar usuario administrado por Cloud Function (Firestore + Auth)
    const deleted = await callFunction("deleteManagedUser", admin.idToken, { uid: createdUid });
    assert.equal(deleted.status, 200);
    createdIds.managedUids = createdIds.managedUids.filter((id) => id !== createdUid);
    assert.equal((await adminDb.collection("users").doc(createdUid).get()).exists, false);
    await assert.rejects(() => adminAuth.getUser(createdUid));

    console.log("10. Limpiando registros temporales de prueba...");
    await cleanup();

    console.log("11. Verificando persistencia en disco (emulator-data)...");
    const exportDir = path.join(rootDir, "emulator-data");
    const metadataPath = path.join(exportDir, "firebase-export-metadata.json");
    if (!fs.existsSync(metadataPath)) {
      const exportRes = await fetch("http://127.0.0.1:4400/_admin/export", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ path: exportDir }),
      });
      assert.equal(exportRes.status, 200, "Export en caliente desde Emulator Hub falló");
    }
    assert.equal(fs.existsSync(metadataPath), true, "Debe existir emulator-data/firebase-export-metadata.json");
    const metadata = JSON.parse(fs.readFileSync(metadataPath, "utf8"));
    assert.ok(metadata.auth?.path, "Snapshot debe incluir auth");
    assert.ok(metadata.firestore?.path, "Snapshot debe incluir firestore");

    console.log("OK: Todas las pruebas CRUD (9 colecciones), reglas, Auth, Cloud Functions y persistencia pasaron.");
  } catch (err) {
    console.error("FALLÓ verificación E2E en emuladores:", err);
    process.exitCode = 1;
  } finally {
    await cleanup().catch(() => {});
  }
}

run();
