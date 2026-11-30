package com.edutrack.domain.usecase

import com.edutrack.domain.model.Attendance
import com.edutrack.domain.model.AttendanceStatus
import com.edutrack.domain.model.Course
import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.Justification
import com.edutrack.domain.model.JustificationStatus
import com.edutrack.domain.model.MetricsTestBenchBuilder
import com.edutrack.domain.model.Professor
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.Session
import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.AttendanceRepository
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.JustificationRepository
import com.edutrack.domain.repository.ProfessorRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.SessionRepository
import com.edutrack.domain.repository.UserRepository
import com.edutrack.presentation.state.SelectedSemesterStore
import com.edutrack.presentation.viewmodel.ReportViewModel
import com.edutrack.presentation.viewmodel.SemesterViewModel
import com.edutrack.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.TimeUnit

/**
 * **Banco de Pruebas Automatizado para Métricas, Reportes y Estadísticas (EduTrack).**
 *
 * Verifica de manera integral la exactitud matemática, las reglas de negocio y el manejo de casos
 * límite en [GenerateReportUseCase], [ReviewJustificationUseCase], [SeedMetricsTestBenchUseCase],
 * [ClearMetricsTestBenchUseCase], [ReportViewModel] y [SemesterViewModel.calculateSemesterProgress].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MetricsAndReportsTestBench {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class InMemoryMetricsBackend {
        val semesters = LinkedHashMap<String, Semester>()
        val users = LinkedHashMap<String, User>()
        val professors = LinkedHashMap<String, Professor>()
        val courses = LinkedHashMap<String, Course>()
        val enrollments = LinkedHashMap<String, Enrollment>()
        val sessions = LinkedHashMap<String, Session>()
        val attendances = LinkedHashMap<String, Attendance>()
        val justifications = LinkedHashMap<String, Justification>()

        private val semestersFlow = MutableStateFlow<List<Semester>>(emptyList())
        private val coursesFlow = MutableStateFlow<List<Course>>(emptyList())
        private val enrollmentsFlow = MutableStateFlow<List<Enrollment>>(emptyList())
        private val sessionsFlow = MutableStateFlow<List<Session>>(emptyList())
        private val attendancesFlow = MutableStateFlow<List<Attendance>>(emptyList())
        private val justificationsFlow = MutableStateFlow<List<Justification>>(emptyList())
        private val usersFlow = MutableStateFlow<List<User>>(emptyList())
        private val professorsFlow = MutableStateFlow<List<Professor>>(emptyList())

        fun syncFlows() {
            semestersFlow.value = semesters.values.toList()
            coursesFlow.value = courses.values.toList()
            enrollmentsFlow.value = enrollments.values.toList()
            sessionsFlow.value = sessions.values.toList()
            attendancesFlow.value = attendances.values.toList()
            justificationsFlow.value = justifications.values.toList()
            usersFlow.value = users.values.toList()
            professorsFlow.value = professors.values.toList()
        }

        val semesterRepository: SemesterRepository = mockk(relaxed = true) {
            every { getSemesters() } returns semestersFlow
            coEvery { getSemesterById(any()) } answers { semesters[firstArg()] }
            coEvery { getCurrentSemester() } answers { semesters.values.firstOrNull { it.status == SemesterStatus.ACTIVE } }
            coEvery { createSemester(any()) } answers {
                val s = firstArg<Semester>()
                semesters[s.id] = s
                syncFlows()
            }
            coEvery { deleteSemester(any()) } answers {
                semesters.remove(firstArg())
                syncFlows()
            }
        }

        val userRepository: UserRepository = mockk(relaxed = true) {
            every { getUsers() } returns usersFlow
            coEvery { getUserById(any()) } answers { users[firstArg()] }
            coEvery { createUser(any()) } answers {
                val u = firstArg<User>()
                users[u.id] = u
                syncFlows()
            }
            coEvery { deleteUser(any()) } answers {
                users.remove(firstArg())
                syncFlows()
            }
        }

        val professorRepository: ProfessorRepository = mockk(relaxed = true) {
            every { getProfessors() } returns professorsFlow
            coEvery { createProfessor(any()) } answers {
                val p = firstArg<Professor>()
                professors[p.id] = p
                syncFlows()
            }
            coEvery { deleteProfessor(any()) } answers {
                professors.remove(firstArg())
                syncFlows()
            }
        }

        val courseRepository: CourseRepository = mockk(relaxed = true) {
            every { getCourses() } returns coursesFlow
            coEvery { getCourseById(any()) } answers { courses[firstArg()] }
            coEvery { createCourse(any()) } answers {
                val c = firstArg<Course>()
                courses[c.id] = c
                syncFlows()
            }
            coEvery { deleteCourse(any()) } answers {
                courses.remove(firstArg())
                syncFlows()
            }
        }

        val enrollmentRepository: EnrollmentRepository = mockk(relaxed = true) {
            every { getEnrollments() } returns enrollmentsFlow
            every { getEnrollmentsByCourse(any()) } answers {
                val cid = firstArg<String>()
                enrollmentsFlow.map { list -> list.filter { it.courseId == cid } }
            }
            coEvery { createEnrollment(any()) } answers {
                val e = firstArg<Enrollment>()
                enrollments[e.id] = e
                syncFlows()
            }
            coEvery { deleteEnrollment(any()) } answers {
                enrollments.remove(firstArg())
                syncFlows()
            }
        }

        val sessionRepository: SessionRepository = mockk(relaxed = true) {
            every { getSessions() } returns sessionsFlow
            every { getSessionsByCourse(any()) } answers {
                val cid = firstArg<String>()
                sessionsFlow.map { list -> list.filter { it.courseId == cid } }
            }
            coEvery { createSession(any()) } answers {
                val s = firstArg<Session>()
                sessions[s.id] = s
                syncFlows()
            }
            coEvery { deleteSession(any()) } answers {
                sessions.remove(firstArg())
                syncFlows()
            }
        }

        val attendanceRepository: AttendanceRepository = mockk(relaxed = true) {
            every { getAllAttendance() } returns attendancesFlow
            coEvery { getAttendanceByStudentAndSession(any(), any()) } answers {
                val stuId = firstArg<String>()
                val sesId = secondArg<String>()
                attendances.values.firstOrNull { it.studentId == stuId && it.sessionId == sesId }
            }
            coEvery { registerAttendance(any()) } answers {
                val a = firstArg<Attendance>()
                attendances[a.id] = a
                syncFlows()
            }
            coEvery { updateAttendanceStatus(any(), any()) } answers {
                val id = firstArg<String>()
                val status = secondArg<AttendanceStatus>()
                attendances[id]?.let { attendances[id] = it.copy(status = status) }
                syncFlows()
            }
            coEvery { deleteAttendance(any()) } answers {
                attendances.remove(firstArg())
                syncFlows()
            }
        }

        val justificationRepository: JustificationRepository = mockk(relaxed = true) {
            every { getJustifications() } returns justificationsFlow
            coEvery { createJustification(any()) } answers {
                val j = firstArg<Justification>()
                justifications[j.id] = j
                syncFlows()
            }
            coEvery { updateJustificationStatus(any(), any()) } answers {
                val id = firstArg<String>()
                val status = secondArg<JustificationStatus>()
                justifications[id]?.let { justifications[id] = it.copy(status = status) }
                syncFlows()
            }
            coEvery { deleteJustification(any()) } answers {
                justifications.remove(firstArg())
                syncFlows()
            }
        }

        init {
            coEvery { semesterRepository.createSemesters(any()) } coAnswers {
                firstArg<List<Semester>>().forEach { semesterRepository.createSemester(it) }
            }
            coEvery { semesterRepository.deleteSemesters(any()) } coAnswers {
                firstArg<List<String>>().forEach { semesterRepository.deleteSemester(it) }
            }
            coEvery { userRepository.createUsers(any()) } coAnswers {
                firstArg<List<User>>().forEach { userRepository.createUser(it) }
            }
            coEvery { userRepository.deleteUsers(any()) } coAnswers {
                firstArg<List<String>>().forEach { userRepository.deleteUser(it) }
            }
            coEvery { professorRepository.createProfessors(any()) } coAnswers {
                firstArg<List<Professor>>().forEach { professorRepository.createProfessor(it) }
            }
            coEvery { professorRepository.deleteProfessors(any()) } coAnswers {
                firstArg<List<String>>().forEach { professorRepository.deleteProfessor(it) }
            }
            coEvery { courseRepository.createCourses(any()) } coAnswers {
                firstArg<List<Course>>().forEach { courseRepository.createCourse(it) }
            }
            coEvery { courseRepository.deleteCourses(any()) } coAnswers {
                firstArg<List<String>>().forEach { courseRepository.deleteCourse(it) }
            }
            coEvery { enrollmentRepository.createEnrollments(any()) } coAnswers {
                firstArg<List<Enrollment>>().forEach { enrollmentRepository.createEnrollment(it) }
            }
            coEvery { enrollmentRepository.deleteEnrollments(any()) } coAnswers {
                firstArg<List<String>>().forEach { enrollmentRepository.deleteEnrollment(it) }
            }
            coEvery { sessionRepository.createSessions(any()) } coAnswers {
                firstArg<List<Session>>().forEach { sessionRepository.createSession(it) }
            }
            coEvery { sessionRepository.deleteSessions(any()) } coAnswers {
                firstArg<List<String>>().forEach { sessionRepository.deleteSession(it) }
            }
            coEvery { attendanceRepository.createAttendances(any()) } coAnswers {
                firstArg<List<Attendance>>().forEach { attendanceRepository.registerAttendance(it) }
            }
            coEvery { attendanceRepository.deleteAttendances(any()) } coAnswers {
                firstArg<List<String>>().forEach { attendanceRepository.deleteAttendance(it) }
            }
            coEvery { justificationRepository.createJustifications(any()) } coAnswers {
                firstArg<List<Justification>>().forEach { justificationRepository.createJustification(it) }
            }
            coEvery { justificationRepository.deleteJustifications(any()) } coAnswers {
                firstArg<List<String>>().forEach { justificationRepository.deleteJustification(it) }
            }
        }

        fun generateReportUseCase() = GenerateReportUseCase(
            attendanceRepository = attendanceRepository,
            sessionRepository = sessionRepository,
            courseRepository = courseRepository,
            enrollmentRepository = enrollmentRepository,
            userRepository = userRepository
        )

        fun seedUseCase() = SeedMetricsTestBenchUseCase(
            semesterRepository = semesterRepository,
            userRepository = userRepository,
            professorRepository = professorRepository,
            courseRepository = courseRepository,
            enrollmentRepository = enrollmentRepository,
            sessionRepository = sessionRepository,
            attendanceRepository = attendanceRepository,
            justificationRepository = justificationRepository
        )

        fun clearUseCase() = ClearMetricsTestBenchUseCase(
            semesterRepository = semesterRepository,
            userRepository = userRepository,
            professorRepository = professorRepository,
            courseRepository = courseRepository,
            enrollmentRepository = enrollmentRepository,
            sessionRepository = sessionRepository,
            attendanceRepository = attendanceRepository,
            justificationRepository = justificationRepository
        )
    }

    @Test
    fun `banco de pruebas calcula exactamente tasas globales por curso y riesgo academico`() = runTest {
        val backend = InMemoryMetricsBackend()
        val seedSummary = backend.seedUseCase().invoke().getOrThrow()

        assertEquals(3, seedSummary.coursesCount)
        assertEquals(12, seedSummary.sessionsCount)
        assertEquals(2, seedSummary.pendingJustificationsCount)

        val report = backend.generateReportUseCase().invoke(seedSummary.targetSemesterId).getOrThrow()

        // Métricas globales del semestre activo del banco
        assertEquals(3, report.totalCourses)
        assertEquals(12, report.totalSessions)
        assertEquals(77.78, report.globalAttendanceRate, 0.001)
        assertEquals(3, report.totalStudentsAtRisk)

        // Curso 1: BENCH-101 -> (100 + 100 + 75) / 3 = 91.67%, 0 en riesgo
        val c1 = report.courseReports.first { it.courseCode == "BENCH-101" }
        assertEquals(4, c1.totalSessions)
        assertEquals(3, c1.totalEnrolledStudents)
        assertEquals(91.67, c1.averageAttendanceRate, 0.001)
        assertEquals(0, c1.studentsAtRiskCount)

        // Curso 2: BENCH-202 -> excluye WITHDRAWN (4 activos), cuenta null como ABSENT -> 75.0%, 1 en riesgo
        val c2 = report.courseReports.first { it.courseCode == "BENCH-202" }
        assertEquals(5, c2.totalSessions)
        assertEquals(4, c2.totalEnrolledStudents)
        assertEquals(75.0, c2.averageAttendanceRate, 0.001)
        assertEquals(1, c2.studentsAtRiskCount)
        val stu5InC2 = c2.studentReports.first { it.studentId == "${MetricsTestBenchBuilder.BENCH_ID_PREFIX}stu_5" }
        assertEquals(40.0, stu5InC2.attendanceRate, 0.001)
        assertEquals(3, stu5InC2.absentCount) // 1 explícita + 2 sin registro null
        assertTrue(stu5InC2.isAtRisk)

        // Curso 3: BENCH-303 -> (66.67 + 33.33 + 100) / 3 = 66.67%, 2 en riesgo
        val c3 = report.courseReports.first { it.courseCode == "BENCH-303" }
        assertEquals(3, c3.totalSessions)
        assertEquals(3, c3.totalEnrolledStudents)
        assertEquals(66.67, c3.averageAttendanceRate, 0.001)
        assertEquals(2, c3.studentsAtRiskCount)
    }

    @Test
    fun `reporte historico CLOSED incluye matriculas COMPLETED y progreso de cierre al 100 por ciento`() = runTest {
        val backend = InMemoryMetricsBackend()
        val now = 1_700_000_000_000L
        backend.seedUseCase().invoke().getOrThrow()

        val closedReport = backend.generateReportUseCase()
            .invoke(MetricsTestBenchBuilder.CLOSED_HISTORICAL_SEMESTER_ID)
            .getOrThrow()

        assertEquals(1, closedReport.totalCourses)
        assertEquals(3, closedReport.totalSessions)
        assertEquals(1, closedReport.totalStudentsAtRisk)
        val histCourse = closedReport.courseReports.single()
        assertEquals(2, histCourse.totalEnrolledStudents)
        assertEquals(83.34, histCourse.averageAttendanceRate, 0.02)

        val closedSemester = backend.semesters[MetricsTestBenchBuilder.CLOSED_HISTORICAL_SEMESTER_ID]!!
        val progress = SemesterViewModel.calculateSemesterProgress(
            semester = closedSemester,
            courses = backend.courses.values.toList(),
            sessions = backend.sessions.values.toList(),
            attendances = backend.attendances.values.toList(),
            justifications = backend.justifications.values.toList(),
            currentTimeMillis = now
        )
        assertEquals(100, progress.completionPercentage)
        assertEquals(0, progress.pendingJustificationsCount)
        assertFalse(progress.isRecordsOverdue)
    }

    @Test
    fun `aprobar una justificacion pendiente actualiza asistencia y reduce el riesgo academico en reportes`() = runTest {
        val backend = InMemoryMetricsBackend()
        val seedSummary = backend.seedUseCase().invoke().getOrThrow()

        val reviewUseCase = ReviewJustificationUseCase(
            justificationRepository = backend.justificationRepository,
            attendanceRepository = backend.attendanceRepository,
            sessionRepository = backend.sessionRepository,
            semesterRepository = backend.semesterRepository
        )

        // Antes de aprobar: stu_3 en BENCH-303 tiene 66.67% (en riesgo) y global = 77.78%
        val before = backend.generateReportUseCase().invoke(seedSummary.targetSemesterId).getOrThrow()
        assertEquals(3, before.totalStudentsAtRisk)
        assertEquals(77.78, before.globalAttendanceRate, 0.001)

        // Aprobar justificación pendiente de stu_3 en BENCH-303
        val reviewResult = reviewUseCase(
            justificationId = "${MetricsTestBenchBuilder.BENCH_ID_PREFIX}just_1",
            newStatus = JustificationStatus.APPROVED
        )
        assertTrue(reviewResult.isSuccess)

        // Después de aprobar: stu_3 pasa a 100.0% (sale de riesgo), BENCH-303 sube a 77.78% y global a 81.48%
        val after = backend.generateReportUseCase().invoke(seedSummary.targetSemesterId).getOrThrow()
        val c3After = after.courseReports.first { it.courseCode == "BENCH-303" }
        val stu3After = c3After.studentReports.first { it.studentId == "${MetricsTestBenchBuilder.BENCH_ID_PREFIX}stu_3" }

        assertEquals(100.0, stu3After.attendanceRate, 0.001)
        assertEquals(1, stu3After.justifiedCount)
        assertFalse(stu3After.isAtRisk)
        assertEquals(77.78, c3After.averageAttendanceRate, 0.001)
        assertEquals(1, c3After.studentsAtRiskCount)
        assertEquals(2, after.totalStudentsAtRisk)
        assertEquals(81.48, after.globalAttendanceRate, 0.001)
    }

    @Test
    fun `umbral exacto de riesgo academico y redondeo HALF_UP en bordes 70 por ciento y curso sin sesiones`() = runTest {
        val backend = InMemoryMetricsBackend()
        val semester = Semester("sem-edge", "2026-Edge", 1_000L, 50_000L, SemesterStatus.ACTIVE)
        backend.semesters[semester.id] = semester
        backend.users["stu-70"] = User("stu-70", "Estudiante Límite 70", "s70@edu.test", UserRole.STUDENT)
        backend.users["stu-65"] = User("stu-65", "Estudiante Riesgo 65", "s65@edu.test", UserRole.STUDENT)
        backend.users["stu-rnd"] = User("stu-rnd", "Estudiante Redondeo", "sr@edu.test", UserRole.STUDENT)

        backend.courses["c-10"] = Course("c-10", "EDGE-10", "Diez Sesiones", 4, "p1", semester.id, "Lun")
        backend.courses["c-0"] = Course("c-0", "EDGE-00", "Sin Sesiones", 3, "p1", semester.id, "Mar")

        backend.enrollments["e1"] = Enrollment("e1", "stu-70", "c-10", semester.id, 1_000L, EnrollmentStatus.ACTIVE)
        backend.enrollments["e2"] = Enrollment("e2", "stu-65", "c-10", semester.id, 1_000L, EnrollmentStatus.ACTIVE)
        backend.enrollments["e3"] = Enrollment("e3", "stu-70", "c-0", semester.id, 1_000L, EnrollmentStatus.ACTIVE)

        // Curso de 10 sesiones: 7/10 = 70.0% (NO riesgo), 6/10 = 60.0% (RIESGO)
        for (i in 1..10) {
            val sid = "s-$i"
            backend.sessions[sid] = Session(sid, "c-10", "p1", semester.id, 2_000L, 2_000L, 3_000L, 60, "QR-$i", false)
            backend.attendances["a70-$i"] = Attendance(
                "a70-$i", sid, "stu-70", 2_100L,
                if (i <= 7) AttendanceStatus.PRESENT else AttendanceStatus.ABSENT
            )
            backend.attendances["a65-$i"] = Attendance(
                "a65-$i", sid, "stu-65", 2_100L,
                if (i <= 6) AttendanceStatus.LATE else AttendanceStatus.ABSENT
            )
        }
        backend.syncFlows()

        val c10Report = backend.generateReportUseCase().forCourse("c-10").getOrThrow()
        val r70 = c10Report.studentReports.first { it.studentId == "stu-70" }
        val r65 = c10Report.studentReports.first { it.studentId == "stu-65" }

        assertEquals(70.0, r70.attendanceRate, 0.001)
        assertFalse(r70.isAtRisk) // >= 70.0 no está en riesgo
        assertEquals(60.0, r65.attendanceRate, 0.001)
        assertTrue(r65.isAtRisk) // < 70.0 sí está en riesgo
        assertEquals(65.0, c10Report.averageAttendanceRate, 0.001)

        // Curso sin sesiones: asistencia por defecto 100.0% y 0 en riesgo
        val c0Report = backend.generateReportUseCase().forCourse("c-0").getOrThrow()
        assertEquals(0, c0Report.totalSessions)
        assertEquals(100.0, c0Report.averageAttendanceRate, 0.001)
        assertEquals(0, c0Report.studentsAtRiskCount)
    }

    @Test
    fun `calculo de progreso de cierre detecta dias negativos e isRecordsOverdue al vencer recordsCloseDate`() {
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val now = 2_000_000_000_000L
        val overdueSemester = Semester(
            id = "sem-overdue",
            name = "2026-Closing",
            startDate = now - 100 * dayMs,
            endDate = now - 10 * dayMs,
            status = SemesterStatus.CLOSING_RECORDS,
            recordsCloseDate = now - 3 * dayMs // Venció hace 3 días
        )
        val courses = listOf(Course("c1", "CS-1", "Curso 1", 4, "p1", overdueSemester.id, "Lun"))
        val sessions = listOf(
            Session("s1", "c1", "p1", overdueSemester.id, 1L, 1L, 2L, 60, "QR1", isActive = false),
            Session("s2", "c1", "p1", overdueSemester.id, 3L, 3L, 4L, 60, "QR2", isActive = true)
        )
        val justifications = listOf(
            Justification("j1", "a1", "stu1", "s1", "Motivo", 5L, JustificationStatus.PENDING),
            Justification("j2", "a2", "stu2", "s2", "Motivo", 6L, JustificationStatus.REJECTED)
        )

        val summary = SemesterViewModel.calculateSemesterProgress(
            semester = overdueSemester,
            courses = courses,
            sessions = sessions,
            attendances = emptyList(),
            justifications = justifications,
            currentTimeMillis = now
        )

        assertEquals(50, summary.completionPercentage) // 1 cerrada de 2 = 50%
        assertEquals(-3L, summary.daysRemainingToRecordsClose)
        assertTrue(summary.isRecordsOverdue)
        assertEquals(1, summary.pendingJustificationsCount)
    }

    @Test
    fun `seed respeta semestre ACTIVE existente y clear elimina solo registros bench sin tocar datos reales`() = runTest {
        val backend = InMemoryMetricsBackend()
        val realSemester = Semester("real-sem-2026", "2026-I Real", 10_000L, 90_000L, SemesterStatus.ACTIVE)
        val realCourse = Course("real-course-1", "REAL-101", "Matemática Discreta", 4, "real-prof", realSemester.id, "Lun 08:00")
        val realUser = User("real-prof", "Prof. Real", "real@edutrack.edu", UserRole.PROFESSOR)

        backend.semesters[realSemester.id] = realSemester
        backend.courses[realCourse.id] = realCourse
        backend.users[realUser.id] = realUser
        backend.syncFlows()

        // Sembrar banco de pruebas debe vincularse al semestre ACTIVE real sin duplicar semestre ACTIVE
        val seedSummary = backend.seedUseCase().invoke().getOrThrow()
        assertEquals("real-sem-2026", seedSummary.targetSemesterId)
        assertEquals(2, backend.semesters.size) // real-sem-2026 (ACTIVE) + bench_sem_2025_2 (CLOSED)
        assertEquals(5, backend.courses.size) // 1 real + 3 activos bench + 1 histórico bench

        // Limpiar banco de pruebas debe preservar íntegramente los datos reales
        val deleted = backend.clearUseCase().invoke().getOrThrow()
        assertTrue(deleted > 0)
        assertEquals(setOf("real-sem-2026"), backend.semesters.keys)
        assertEquals(setOf("real-course-1"), backend.courses.keys)
        assertEquals(setOf("real-prof"), backend.users.keys)
        assertTrue(backend.sessions.isEmpty())
        assertTrue(backend.attendances.isEmpty())
        assertTrue(backend.justifications.isEmpty())
    }

    @Test
    fun `ReportViewModel carga banco de pruebas actualiza AcademicReport y limpia datos correctamente`() = runTest {
        val backend = InMemoryMetricsBackend()
        val activeSemester = Semester("sem-vm-1", "2026-I", 10_000L, 90_000L, SemesterStatus.ACTIVE)
        backend.semesters[activeSemester.id] = activeSemester
        backend.syncFlows()

        val store = SelectedSemesterStore()
        val reportViewModel = ReportViewModel(
            generateReportUseCase = backend.generateReportUseCase(),
            seedMetricsTestBenchUseCase = backend.seedUseCase(),
            clearMetricsTestBenchUseCase = backend.clearUseCase(),
            semesterRepository = backend.semesterRepository,
            courseRepository = backend.courseRepository,
            selectedSemesterStore = store
        )

        // Inicialmente sin cursos
        assertEquals(0, reportViewModel.uiState.value.academicReport?.totalCourses)

        // Cargar banco de pruebas desde el ViewModel
        reportViewModel.seedMetricsTestBench()

        val seededReport = reportViewModel.uiState.value.academicReport
        assertNotNull(seededReport)
        assertEquals(3, seededReport?.totalCourses)
        assertEquals(12, seededReport?.totalSessions)
        assertEquals(77.78, seededReport?.globalAttendanceRate ?: 0.0, 0.001)
        assertTrue(reportViewModel.uiState.value.successMessage?.contains("Banco cargado") == true)

        // Limpiar banco de pruebas desde el ViewModel
        reportViewModel.clearMetricsTestBench()

        val clearedReport = reportViewModel.uiState.value.academicReport
        assertEquals(0, clearedReport?.totalCourses)
        assertTrue(reportViewModel.uiState.value.successMessage?.contains("eliminaron") == true)
    }

    @Test
    fun `cursos sin sesiones realizadas son excluidos del promedio global de asistencia`() = runTest {
        val backend = InMemoryMetricsBackend()
        val sem = Semester("sem-excl", "2026-II", 10_000L, 90_000L, SemesterStatus.ACTIVE)
        backend.semesters[sem.id] = sem
        backend.syncFlows()

        // Sembrar el banco (3 cursos activos -> 77.78%)
        backend.seedUseCase()(sem.id).getOrThrow()

        // Añadir un 4to curso sin sesiones (CS-101 - Lógica)
        backend.courses["course_no_sessions"] = Course(
            id = "course_no_sessions",
            code = "CS-101",
            name = "lógica",
            professorId = "bench_prof_1",
            semesterId = sem.id,
            credits = 3,
            schedule = "Vie 10:00-12:00"
        )
        backend.syncFlows()

        val report = backend.generateReportUseCase()(sem.id).getOrThrow()

        // totalCourses incluye los 4, pero globalAttendanceRate solo promedia los 3 con sesiones > 0
        assertEquals(4, report.totalCourses)
        assertEquals(12, report.totalSessions)
        assertEquals(77.78, report.globalAttendanceRate, 0.001)
    }
}
