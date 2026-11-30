package com.edutrack.domain.model

import java.util.concurrent.TimeUnit

/**
 * Conjunto determinístico de entidades académicas diseñado como **Banco de Pruebas**
 * para validar métricas, reportes consolidados, riesgo académico, progreso de cierre
 * de semestre y exportación a PDF/Excel.
 *
 * Todos los identificadores generados comienzan con [BENCH_ID_PREFIX] para garantizar
 * idempotencia al recargar y limpieza segura sin afectar registros reales.
 */
data class MetricsTestBenchData(
    val activeFallbackSemester: Semester,
    val closedHistoricalSemester: Semester,
    val users: List<User>,
    val professors: List<Professor>,
    val courses: List<Course>,
    val enrollments: List<Enrollment>,
    val sessions: List<Session>,
    val attendances: List<Attendance>,
    val justifications: List<Justification>
)

/**
 * Resumen cuantitativo devuelto tras sembrar el banco de pruebas en Firestore.
 */
data class SeedTestBenchSummary(
    val targetSemesterId: String,
    val targetSemesterName: String,
    val coursesCount: Int,
    val sessionsCount: Int,
    val attendancesCount: Int,
    val pendingJustificationsCount: Int,
    val expectedGlobalAttendanceRate: Double,
    val expectedStudentsAtRisk: Int
)

object MetricsTestBenchBuilder {

    const val BENCH_ID_PREFIX = "bench_"
    const val ACTIVE_FALLBACK_SEMESTER_ID = "${BENCH_ID_PREFIX}sem_active"
    const val CLOSED_HISTORICAL_SEMESTER_ID = "${BENCH_ID_PREFIX}sem_2025_2"

    /**
     * Construye el escenario completo de pruebas asignando los cursos principales al
     * [targetSemesterId] indicado (por ejemplo, el semestre activo vigente) y creando
     * además un semestre histórico [SemesterStatus.CLOSED] para validar el modo de solo lectura.
     */
    fun build(
        targetSemesterId: String = ACTIVE_FALLBACK_SEMESTER_ID,
        nowMillis: Long = System.currentTimeMillis()
    ): MetricsTestBenchData {
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val hourMs = TimeUnit.HOURS.toMillis(1)

        val activeFallbackSemester = Semester(
            id = ACTIVE_FALLBACK_SEMESTER_ID,
            name = "2026-I (Banco)",
            startDate = nowMillis - 45 * dayMs,
            endDate = nowMillis + 45 * dayMs,
            status = SemesterStatus.ACTIVE,
            recordsCloseDate = nowMillis + 52 * dayMs
        )

        val closedHistoricalSemester = Semester(
            id = CLOSED_HISTORICAL_SEMESTER_ID,
            name = "2025-II (Banco)",
            startDate = nowMillis - 210 * dayMs,
            endDate = nowMillis - 90 * dayMs,
            status = SemesterStatus.CLOSED,
            recordsCloseDate = nowMillis - 83 * dayMs
        )

        val users = listOf(
            User("${BENCH_ID_PREFIX}prof_1", "Dra. Valeria Mendoza", "valeria.mendoza@edutrack.edu", UserRole.PROFESSOR),
            User("${BENCH_ID_PREFIX}prof_2", "Ing. Mateo Paredes", "mateo.paredes@edutrack.edu", UserRole.PROFESSOR),
            User("${BENCH_ID_PREFIX}stu_1", "Ana Sofía Torres", "ana.torres@edutrack.edu", UserRole.STUDENT),
            User("${BENCH_ID_PREFIX}stu_2", "Carlos Andrés Vega", "carlos.vega@edutrack.edu", UserRole.STUDENT),
            User("${BENCH_ID_PREFIX}stu_3", "Lucía Fernanda Ríos", "lucia.rios@edutrack.edu", UserRole.STUDENT),
            User("${BENCH_ID_PREFIX}stu_4", "Diego Alejandro Cruz", "diego.cruz@edutrack.edu", UserRole.STUDENT),
            User("${BENCH_ID_PREFIX}stu_5", "Mariana Isabel Rojas", "mariana.rojas@edutrack.edu", UserRole.STUDENT)
        )

        val professors = listOf(
            Professor("${BENCH_ID_PREFIX}prof_1", "${BENCH_ID_PREFIX}prof_1", "DOC-B01"),
            Professor("${BENCH_ID_PREFIX}prof_2", "${BENCH_ID_PREFIX}prof_2", "DOC-B02")
        )

        val courses = listOf(
            // Curso 1: alta asistencia (91.67%), 0 en riesgo
            Course(
                id = "${BENCH_ID_PREFIX}course_1",
                code = "BENCH-101",
                name = "Ingeniería de Software",
                credits = 4,
                professorId = "${BENCH_ID_PREFIX}prof_1",
                semesterId = targetSemesterId,
                schedule = "Lun/Mie 08:00-10:00"
            ),
            // Curso 2: asistencia intermedia (75.0%), incluye retirado WITHDRAWN y 1 en riesgo (40.0%)
            Course(
                id = "${BENCH_ID_PREFIX}course_2",
                code = "BENCH-202",
                name = "Base de Datos Avanzada",
                credits = 4,
                professorId = "${BENCH_ID_PREFIX}prof_2",
                semesterId = targetSemesterId,
                schedule = "Mar/Jue 10:00-12:00"
            ),
            // Curso 3: curso crítico en riesgo (66.67%), 2 estudiantes en riesgo y 2 justificaciones PENDING
            Course(
                id = "${BENCH_ID_PREFIX}course_3",
                code = "BENCH-303",
                name = "Inteligencia Artificial",
                credits = 5,
                professorId = "${BENCH_ID_PREFIX}prof_1",
                semesterId = targetSemesterId,
                schedule = "Vie 14:00-17:00"
            ),
            // Curso histórico en semestre CLOSED
            Course(
                id = "${BENCH_ID_PREFIX}course_hist_1",
                code = "BENCH-001",
                name = "Fundamentos de Programación",
                credits = 3,
                professorId = "${BENCH_ID_PREFIX}prof_2",
                semesterId = CLOSED_HISTORICAL_SEMESTER_ID,
                schedule = "Lun 16:00-18:00"
            )
        )

        val enrollments = listOf(
            // Curso 1 (3 activos)
            Enrollment("${BENCH_ID_PREFIX}enr_c1_s1", "${BENCH_ID_PREFIX}stu_1", "${BENCH_ID_PREFIX}course_1", targetSemesterId, nowMillis - 40 * dayMs, EnrollmentStatus.ACTIVE),
            Enrollment("${BENCH_ID_PREFIX}enr_c1_s2", "${BENCH_ID_PREFIX}stu_2", "${BENCH_ID_PREFIX}course_1", targetSemesterId, nowMillis - 40 * dayMs, EnrollmentStatus.ACTIVE),
            Enrollment("${BENCH_ID_PREFIX}enr_c1_s3", "${BENCH_ID_PREFIX}stu_3", "${BENCH_ID_PREFIX}course_1", targetSemesterId, nowMillis - 40 * dayMs, EnrollmentStatus.ACTIVE),

            // Curso 2 (4 activos + 1 retirado WITHDRAWN)
            Enrollment("${BENCH_ID_PREFIX}enr_c2_s1", "${BENCH_ID_PREFIX}stu_1", "${BENCH_ID_PREFIX}course_2", targetSemesterId, nowMillis - 40 * dayMs, EnrollmentStatus.ACTIVE),
            Enrollment("${BENCH_ID_PREFIX}enr_c2_s2", "${BENCH_ID_PREFIX}stu_2", "${BENCH_ID_PREFIX}course_2", targetSemesterId, nowMillis - 40 * dayMs, EnrollmentStatus.ACTIVE),
            Enrollment("${BENCH_ID_PREFIX}enr_c2_s4", "${BENCH_ID_PREFIX}stu_4", "${BENCH_ID_PREFIX}course_2", targetSemesterId, nowMillis - 40 * dayMs, EnrollmentStatus.ACTIVE),
            Enrollment("${BENCH_ID_PREFIX}enr_c2_s5", "${BENCH_ID_PREFIX}stu_5", "${BENCH_ID_PREFIX}course_2", targetSemesterId, nowMillis - 40 * dayMs, EnrollmentStatus.ACTIVE),
            Enrollment("${BENCH_ID_PREFIX}enr_c2_s3_w", "${BENCH_ID_PREFIX}stu_3", "${BENCH_ID_PREFIX}course_2", targetSemesterId, nowMillis - 40 * dayMs, EnrollmentStatus.WITHDRAWN),

            // Curso 3 (3 activos)
            Enrollment("${BENCH_ID_PREFIX}enr_c3_s3", "${BENCH_ID_PREFIX}stu_3", "${BENCH_ID_PREFIX}course_3", targetSemesterId, nowMillis - 40 * dayMs, EnrollmentStatus.ACTIVE),
            Enrollment("${BENCH_ID_PREFIX}enr_c3_s4", "${BENCH_ID_PREFIX}stu_4", "${BENCH_ID_PREFIX}course_3", targetSemesterId, nowMillis - 40 * dayMs, EnrollmentStatus.ACTIVE),
            Enrollment("${BENCH_ID_PREFIX}enr_c3_s5", "${BENCH_ID_PREFIX}stu_5", "${BENCH_ID_PREFIX}course_3", targetSemesterId, nowMillis - 40 * dayMs, EnrollmentStatus.ACTIVE),

            // Curso histórico (2 completados)
            Enrollment("${BENCH_ID_PREFIX}enr_ch_s1", "${BENCH_ID_PREFIX}stu_1", "${BENCH_ID_PREFIX}course_hist_1", CLOSED_HISTORICAL_SEMESTER_ID, nowMillis - 200 * dayMs, EnrollmentStatus.COMPLETED),
            Enrollment("${BENCH_ID_PREFIX}enr_ch_s4", "${BENCH_ID_PREFIX}stu_4", "${BENCH_ID_PREFIX}course_hist_1", CLOSED_HISTORICAL_SEMESTER_ID, nowMillis - 200 * dayMs, EnrollmentStatus.COMPLETED)
        )

        val sessions = buildList {
            // 4 sesiones para BENCH-101 (3 cerradas + 1 activa)
            for (i in 1..4) {
                val start = nowMillis - (20 - i * 3) * dayMs
                add(
                    Session(
                        id = "${BENCH_ID_PREFIX}ses_c1_$i",
                        courseId = "${BENCH_ID_PREFIX}course_1",
                        professorId = "${BENCH_ID_PREFIX}prof_1",
                        semesterId = targetSemesterId,
                        date = start,
                        startTime = start,
                        endTime = start + 2 * hourMs,
                        durationMinutes = 120,
                        qrCode = "BENCH-QR-C1-$i",
                        isActive = (i == 4)
                    )
                )
            }
            // 5 sesiones para BENCH-202 (todas cerradas)
            for (i in 1..5) {
                val start = nowMillis - (25 - i * 3) * dayMs
                add(
                    Session(
                        id = "${BENCH_ID_PREFIX}ses_c2_$i",
                        courseId = "${BENCH_ID_PREFIX}course_2",
                        professorId = "${BENCH_ID_PREFIX}prof_2",
                        semesterId = targetSemesterId,
                        date = start,
                        startTime = start,
                        endTime = start + 2 * hourMs,
                        durationMinutes = 120,
                        qrCode = "BENCH-QR-C2-$i",
                        isActive = false
                    )
                )
            }
            // 3 sesiones para BENCH-303 (2 cerradas + 1 activa)
            for (i in 1..3) {
                val start = nowMillis - (15 - i * 3) * dayMs
                add(
                    Session(
                        id = "${BENCH_ID_PREFIX}ses_c3_$i",
                        courseId = "${BENCH_ID_PREFIX}course_3",
                        professorId = "${BENCH_ID_PREFIX}prof_1",
                        semesterId = targetSemesterId,
                        date = start,
                        startTime = start,
                        endTime = start + 2 * hourMs,
                        durationMinutes = 120,
                        qrCode = "BENCH-QR-C3-$i",
                        isActive = (i == 3)
                    )
                )
            }
            // 3 sesiones históricas cerradas para BENCH-001
            for (i in 1..3) {
                val start = nowMillis - (150 - i * 7) * dayMs
                add(
                    Session(
                        id = "${BENCH_ID_PREFIX}ses_ch_$i",
                        courseId = "${BENCH_ID_PREFIX}course_hist_1",
                        professorId = "${BENCH_ID_PREFIX}prof_2",
                        semesterId = CLOSED_HISTORICAL_SEMESTER_ID,
                        date = start,
                        startTime = start,
                        endTime = start + 2 * hourMs,
                        durationMinutes = 120,
                        qrCode = "BENCH-QR-CH-$i",
                        isActive = false
                    )
                )
            }
        }

        val attendances = mutableListOf<Attendance>()
        fun addAtt(idSuffix: String, sessionId: String, studentId: String, offsetDays: Int, status: AttendanceStatus) {
            attendances.add(
                Attendance(
                    id = "${BENCH_ID_PREFIX}att_$idSuffix",
                    sessionId = sessionId,
                    studentId = studentId,
                    timestamp = nowMillis - offsetDays * dayMs,
                    status = status
                )
            )
        }

        // --- BENCH-101 (4 sesiones): stu_1=100%, stu_2=100%, stu_3=75% -> 91.67% ---
        listOf(AttendanceStatus.PRESENT, AttendanceStatus.PRESENT, AttendanceStatus.PRESENT, AttendanceStatus.PRESENT)
            .forEachIndexed { idx, st -> addAtt("c1_s1_${idx + 1}", "${BENCH_ID_PREFIX}ses_c1_${idx + 1}", "${BENCH_ID_PREFIX}stu_1", 17 - idx, st) }
        listOf(AttendanceStatus.PRESENT, AttendanceStatus.LATE, AttendanceStatus.PRESENT, AttendanceStatus.PRESENT)
            .forEachIndexed { idx, st -> addAtt("c1_s2_${idx + 1}", "${BENCH_ID_PREFIX}ses_c1_${idx + 1}", "${BENCH_ID_PREFIX}stu_2", 17 - idx, st) }
        listOf(AttendanceStatus.PRESENT, AttendanceStatus.JUSTIFIED, AttendanceStatus.ABSENT, AttendanceStatus.PRESENT)
            .forEachIndexed { idx, st -> addAtt("c1_s3_${idx + 1}", "${BENCH_ID_PREFIX}ses_c1_${idx + 1}", "${BENCH_ID_PREFIX}stu_3", 17 - idx, st) }

        // --- BENCH-202 (5 sesiones): stu_1=100%, stu_2=80%, stu_4=80%, stu_5=40% (en riesgo; 2 sin registro null) -> 75.0% ---
        for (i in 1..5) addAtt("c2_s1_$i", "${BENCH_ID_PREFIX}ses_c2_$i", "${BENCH_ID_PREFIX}stu_1", 22 - i, AttendanceStatus.PRESENT)
        listOf(AttendanceStatus.PRESENT, AttendanceStatus.PRESENT, AttendanceStatus.LATE, AttendanceStatus.ABSENT, AttendanceStatus.PRESENT)
            .forEachIndexed { idx, st -> addAtt("c2_s2_${idx + 1}", "${BENCH_ID_PREFIX}ses_c2_${idx + 1}", "${BENCH_ID_PREFIX}stu_2", 22 - idx, st) }
        listOf(AttendanceStatus.PRESENT, AttendanceStatus.JUSTIFIED, AttendanceStatus.LATE, AttendanceStatus.PRESENT, AttendanceStatus.ABSENT)
            .forEachIndexed { idx, st -> addAtt("c2_s4_${idx + 1}", "${BENCH_ID_PREFIX}ses_c2_${idx + 1}", "${BENCH_ID_PREFIX}stu_4", 22 - idx, st) }
        // stu_5: solo 3 registros explícitos (2 PRESENT, 1 ABSENT); sesiones 4 y 5 quedan null -> ABSENT implícito
        addAtt("c2_s5_1", "${BENCH_ID_PREFIX}ses_c2_1", "${BENCH_ID_PREFIX}stu_5", 21, AttendanceStatus.PRESENT)
        addAtt("c2_s5_2", "${BENCH_ID_PREFIX}ses_c2_2", "${BENCH_ID_PREFIX}stu_5", 18, AttendanceStatus.ABSENT)
        addAtt("c2_s5_3", "${BENCH_ID_PREFIX}ses_c2_3", "${BENCH_ID_PREFIX}stu_5", 15, AttendanceStatus.PRESENT)

        // --- BENCH-303 (3 sesiones): stu_3=66.67%, stu_4=33.33%, stu_5=100% -> 66.67% ---
        listOf(AttendanceStatus.PRESENT, AttendanceStatus.ABSENT, AttendanceStatus.PRESENT)
            .forEachIndexed { idx, st -> addAtt("c3_s3_${idx + 1}", "${BENCH_ID_PREFIX}ses_c3_${idx + 1}", "${BENCH_ID_PREFIX}stu_3", 12 - idx, st) }
        listOf(AttendanceStatus.LATE, AttendanceStatus.ABSENT, AttendanceStatus.ABSENT)
            .forEachIndexed { idx, st -> addAtt("c3_s4_${idx + 1}", "${BENCH_ID_PREFIX}ses_c3_${idx + 1}", "${BENCH_ID_PREFIX}stu_4", 12 - idx, st) }
        listOf(AttendanceStatus.PRESENT, AttendanceStatus.JUSTIFIED, AttendanceStatus.PRESENT)
            .forEachIndexed { idx, st -> addAtt("c3_s5_${idx + 1}", "${BENCH_ID_PREFIX}ses_c3_${idx + 1}", "${BENCH_ID_PREFIX}stu_5", 12 - idx, st) }

        // --- BENCH-001 Histórico CLOSED (3 sesiones): stu_1=100%, stu_4=66.67% ---
        for (i in 1..3) addAtt("ch_s1_$i", "${BENCH_ID_PREFIX}ses_ch_$i", "${BENCH_ID_PREFIX}stu_1", 145 - i, AttendanceStatus.PRESENT)
        listOf(AttendanceStatus.PRESENT, AttendanceStatus.JUSTIFIED, AttendanceStatus.ABSENT)
            .forEachIndexed { idx, st -> addAtt("ch_s4_${idx + 1}", "${BENCH_ID_PREFIX}ses_ch_${idx + 1}", "${BENCH_ID_PREFIX}stu_4", 145 - idx, st) }

        val justifications = listOf(
            // 2 pendientes en BENCH-303 para probar ReviewJustificationUseCase y su efecto en reportes
            Justification(
                id = "${BENCH_ID_PREFIX}just_1",
                attendanceId = "${BENCH_ID_PREFIX}att_c3_s3_2",
                studentId = "${BENCH_ID_PREFIX}stu_3",
                sessionId = "${BENCH_ID_PREFIX}ses_c3_2",
                reason = "Certificado médico por consulta ambulatoria (Banco de Pruebas)",
                date = nowMillis - 8 * dayMs,
                status = JustificationStatus.PENDING
            ),
            Justification(
                id = "${BENCH_ID_PREFIX}just_2",
                attendanceId = "${BENCH_ID_PREFIX}att_c3_s4_2",
                studentId = "${BENCH_ID_PREFIX}stu_4",
                sessionId = "${BENCH_ID_PREFIX}ses_c3_2",
                reason = "Representación estudiantil en congreso académico (Banco de Pruebas)",
                date = nowMillis - 7 * dayMs,
                status = JustificationStatus.PENDING
            ),
            // 1 aprobada en historial cerrado
            Justification(
                id = "${BENCH_ID_PREFIX}just_hist_1",
                attendanceId = "${BENCH_ID_PREFIX}att_ch_s4_2",
                studentId = "${BENCH_ID_PREFIX}stu_4",
                sessionId = "${BENCH_ID_PREFIX}ses_ch_2",
                reason = "Reposo médico acreditado en período anterior (Banco de Pruebas)",
                date = nowMillis - 135 * dayMs,
                status = JustificationStatus.APPROVED
            )
        )

        return MetricsTestBenchData(
            activeFallbackSemester = activeFallbackSemester,
            closedHistoricalSemester = closedHistoricalSemester,
            users = users,
            professors = professors,
            courses = courses,
            enrollments = enrollments,
            sessions = sessions,
            attendances = attendances,
            justifications = justifications
        )
    }
}
