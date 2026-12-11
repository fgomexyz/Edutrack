import { createRequire } from "module";
import path from "path";
import { fileURLToPath } from "url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const require = createRequire(path.join(__dirname, "..", "functions", "package.json"));

const { initializeApp, getApps } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore } = require("firebase-admin/firestore");

const PROJECT_ID = process.env.EDUTRACK_PROJECT_ID || "edutrack-75814";
const AUTH_HOST = process.env.FIREBASE_AUTH_EMULATOR_HOST || "127.0.0.1:9099";
const FIRESTORE_HOST = process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8080";

process.env.FIREBASE_AUTH_EMULATOR_HOST = AUTH_HOST;
process.env.FIRESTORE_EMULATOR_HOST = FIRESTORE_HOST;

if (!getApps().length) {
  initializeApp({ projectId: PROJECT_ID });
}

const auth = getAuth();
const db = getFirestore();

const DAY_MS = 24 * 60 * 60 * 1000;

const SEED_USERS = [
  {
    uid: "seed_admin_1",
    name: "Administrador Principal",
    email: "admin@edutrack.edu",
    password: "password123",
    role: "ADMIN",
  },
  {
    uid: "seed_coord_1",
    name: "Coordinación Académica",
    email: "coordinador@edutrack.edu",
    password: "password123",
    role: "COORDINATOR",
  },
  {
    uid: "seed_prof_1",
    name: "Dr. Carlos Mendoza",
    email: "docente@edutrack.edu",
    password: "password123",
    role: "PROFESSOR",
    employeeCode: "DOC-001",
  },
  {
    uid: "seed_stu_1",
    name: "Sofía Martínez",
    email: "estudiante@edutrack.edu",
    password: "password123",
    role: "STUDENT",
    studentCode: "EST-2026-001",
  },
];

async function upsertAuthUser(entry) {
  try {
    const existing = await auth.getUserByEmail(entry.email);
    await auth.updateUser(existing.uid, {
      displayName: entry.name,
      password: entry.password,
      emailVerified: true,
    });
    return existing.uid;
  } catch (error) {
    if (error.code !== "auth/user-not-found") throw error;
    const created = await auth.createUser({
      uid: entry.uid,
      email: entry.email,
      password: entry.password,
      displayName: entry.name,
      emailVerified: true,
    });
    return created.uid;
  }
}

async function main() {
  const ifEmptyOnly = process.argv.includes("--if-empty");

  if (ifEmptyOnly) {
    const existingUsers = await db.collection("users").limit(1).get();
    if (!existingUsers.empty) {
      console.log("El emulador ya contiene datos; se omitió la carga inicial (--if-empty).");
      return;
    }
  }

  const now = Date.now();
  const uidMap = {};

  for (const entry of SEED_USERS) {
    const uid = await upsertAuthUser(entry);
    uidMap[entry.email] = uid;

    await db.collection("users").doc(uid).set({
      id: uid,
      name: entry.name,
      email: entry.email,
      role: entry.role,
      profilePictureUrl: null,
    });

    if (entry.role === "PROFESSOR") {
      await db.collection("professors").doc(uid).set({
        id: uid,
        userId: uid,
        employeeCode: entry.employeeCode,
      });
    } else if (entry.role === "STUDENT") {
      await db.collection("students").doc(uid).set({
        id: uid,
        userId: uid,
        studentCode: entry.studentCode,
      });
    }
  }

  const profUid = uidMap["docente@edutrack.edu"];
  const studentUid = uidMap["estudiante@edutrack.edu"];

  const semesters = [
    {
      id: "sem_2026_2",
      name: "2026-II",
      startDate: now - 30 * DAY_MS,
      endDate: now + 60 * DAY_MS,
      recordsCloseDate: now + 67 * DAY_MS,
      status: "ACTIVE",
    },
    {
      id: "sem_2026_1",
      name: "2026-I",
      startDate: now - 200 * DAY_MS,
      endDate: now - 80 * DAY_MS,
      recordsCloseDate: now - 73 * DAY_MS,
      status: "CLOSED",
    },
  ];

  for (const sem of semesters) {
    await db.collection("semesters").doc(sem.id).set(sem);
  }

  const courses = [
    {
      id: "course_is_2026_2",
      code: "ING-301",
      name: "Ingeniería de Software II",
      credits: 4,
      professorId: profUid,
      semesterId: "sem_2026_2",
      schedule: "Lun/Mie 08:00 - 10:00",
    },
    {
      id: "course_bd_2026_2",
      code: "BD-204",
      name: "Bases de Datos Distribuidas",
      credits: 4,
      professorId: profUid,
      semesterId: "sem_2026_2",
      schedule: "Mar/Jue 10:00 - 12:00",
    },
    {
      id: "course_hist_2026_1",
      code: "ING-201",
      name: "Ingeniería de Software I",
      credits: 4,
      professorId: profUid,
      semesterId: "sem_2026_1",
      schedule: "Vie 14:00 - 16:00",
    },
  ];

  for (const course of courses) {
    await db.collection("courses").doc(course.id).set(course);
  }

  const enrollments = [
    {
      id: "enr_stu1_ing301",
      studentId: studentUid,
      courseId: "course_is_2026_2",
      semesterId: "sem_2026_2",
      enrollmentDate: now - 25 * DAY_MS,
      status: "ACTIVE",
    },
    {
      id: "enr_stu1_bd204",
      studentId: studentUid,
      courseId: "course_bd_2026_2",
      semesterId: "sem_2026_2",
      enrollmentDate: now - 25 * DAY_MS,
      status: "ACTIVE",
    },
  ];

  for (const enr of enrollments) {
    await db.collection("enrollments").doc(enr.id).set(enr);
  }

  console.log("Datos iniciales sembrados en los emuladores de Auth y Firestore:");
  for (const u of SEED_USERS) {
    console.log(`  - ${u.role.padEnd(11)} | ${u.email} | clave: ${u.password}`);
  }
}

main().catch((error) => {
  console.error("Error sembrando datos en emuladores:", error);
  process.exit(1);
});
