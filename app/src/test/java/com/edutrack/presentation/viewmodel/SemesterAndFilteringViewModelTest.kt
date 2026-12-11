package com.edutrack.presentation.viewmodel

import com.edutrack.domain.model.AcademicReport
import com.edutrack.domain.model.Attendance
import com.edutrack.domain.model.AttendanceStatus
import com.edutrack.domain.model.Course
import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.Justification
import com.edutrack.domain.model.JustificationStatus
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.Session
import com.edutrack.domain.repository.AttendanceRepository
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.JustificationRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.SessionRepository
import com.edutrack.domain.usecase.CloneSemesterOfferUseCase
import com.edutrack.domain.usecase.CreateCourseUseCase
import com.edutrack.domain.usecase.CreateEnrollmentUseCase
import com.edutrack.domain.usecase.CreateEnrollmentsBatchUseCase
import com.edutrack.domain.usecase.CreateSemesterUseCase
import com.edutrack.domain.usecase.CreateSessionUseCase
import com.edutrack.domain.usecase.DeleteCourseUseCase
import com.edutrack.domain.usecase.DeleteEnrollmentUseCase
import com.edutrack.domain.usecase.DeleteSemesterUseCase
import com.edutrack.domain.usecase.GenerateReportUseCase
import com.edutrack.domain.usecase.ReviewJustificationUseCase
import com.edutrack.domain.usecase.UpdateCourseUseCase
import com.edutrack.domain.usecase.UpdateEnrollmentUseCase
import com.edutrack.domain.usecase.UpdateSemesterUseCase
import com.edutrack.presentation.state.SelectedSemesterStore
import com.edutrack.presentation.state.UiState
import com.edutrack.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas de integración de capa Presentación (MVVM) para verificar:
 * 1. Cálculo de progreso de cierre de semestre, días restantes y justificaciones pendientes.
 * 2. Flujo de apertura/clonación `openSemesterFromPrevious` conectado a [UiState].
 * 3. Filtrado reactivo en [CourseViewModel], [EnrollmentViewModel], [SessionViewModel] y [ReportViewModel]
 *    al cambiar el semestre en el selector global [SelectedSemesterStore] hacia un período histórico [SemesterStatus.CLOSED].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SemesterAndFilteringViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var selectedSemesterStore: SelectedSemesterStore
    private lateinit var semesterRepository: SemesterRepository
    private lateinit var courseRepository: CourseRepository
    private lateinit var sessionRepository: SessionRepository
    private lateinit var attendanceRepository: AttendanceRepository
    private lateinit var enrollmentRepository: EnrollmentRepository
    private lateinit var justificationRepository: JustificationRepository

    private val activeSemester = Semester("sem-2026-2", "2026-II", 20_000L, 30_000L, SemesterStatus.ACTIVE, 35_000L)
    private val closedSemester = Semester("sem-2026-1", "2026-I", 1_000L, 10_000L, SemesterStatus.CLOSED, 12_000L)

    private val courses = listOf(
        Course("c-active", "CS-201", "Móviles II", 4, "prof-1", "sem-2026-2", "Lun 08:00"),
        Course("c-closed", "CS-101", "Móviles I", 4, "prof-1", "sem-2026-1", "Mar 08:00")
    )
    private val sessions = listOf(
        Session("s-1", "c-active", "prof-1", "sem-2026-2", 21_000L, 21_000L, 22_000L, 60, "QR-A", isActive = false),
        Session("s-2", "c-active", "prof-1", "sem-2026-2", 23_000L, 23_000L, 24_000L, 60, "QR-B", isActive = true),
        Session("s-3", "c-closed", "prof-1", "sem-2026-1", 5_000L, 5_000L, 6_000L, 60, "QR-C", isActive = false)
    )
    private val attendances = listOf(
        Attendance("a-1", "s-1", "stu-1", 21_100L, AttendanceStatus.PRESENT),
        Attendance("a-2", "s-3", "stu-1", 5_100L, AttendanceStatus.PRESENT)
    )
    private val enrollments = listOf(
        Enrollment("e-1", "stu-1", "c-active", "sem-2026-2", 20_000L, EnrollmentStatus.ACTIVE),
        Enrollment("e-2", "stu-1", "c-closed", "sem-2026-1", 1_000L, EnrollmentStatus.COMPLETED)
    )
    private val justifications = listOf(
        Justification("j-1", "a-1", "stu-1", "s-1", "Cita médica", 21_500L, JustificationStatus.PENDING),
        Justification("j-2", "a-2", "stu-1", "s-3", "Viaje", 5_500L, JustificationStatus.APPROVED)
    )

    @Before
    fun setUp() {
        selectedSemesterStore = SelectedSemesterStore()
        semesterRepository = mockk(relaxed = true)
        courseRepository = mockk(relaxed = true)
        sessionRepository = mockk(relaxed = true)
        attendanceRepository = mockk(relaxed = true)
        enrollmentRepository = mockk(relaxed = true)
        justificationRepository = mockk(relaxed = true)

        every { semesterRepository.getSemesters() } returns flowOf(listOf(activeSemester, closedSemester))
        coEvery { semesterRepository.getCurrentSemester() } returns activeSemester
        coEvery { semesterRepository.getSemesterById("sem-2026-2") } returns activeSemester
        coEvery { semesterRepository.getSemesterById("sem-2026-1") } returns closedSemester

        every { courseRepository.getCourses() } returns flowOf(courses)
        every { sessionRepository.getSessions() } returns flowOf(sessions)
        every { sessionRepository.getSessionsByProfessor("prof-1") } returns flowOf(sessions)
        every { attendanceRepository.getAllAttendance() } returns flowOf(attendances)
        every { enrollmentRepository.getEnrollments() } returns flowOf(enrollments)
        every { justificationRepository.getJustifications() } returns flowOf(justifications)
    }

    @Test
    fun `calculateSemesterProgress calcula porcentaje, asistencias, dias y justificaciones pendientes`() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 10_000L
        val sem = activeSemester.copy(recordsCloseDate = now + (5L * dayMs))

        val summary = SemesterViewModel.calculateSemesterProgress(
            semester = sem,
            courses = courses,
            sessions = sessions,
            attendances = attendances,
            justifications = justifications,
            currentTimeMillis = now
        )

        assertEquals(1, summary.totalCourses)
        assertEquals(2, summary.totalSessions)
        assertEquals(1, summary.completedSessions)
        assertEquals(50, summary.completionPercentage)
        assertEquals(1, summary.totalAttendanceRecords)
        assertEquals(5L, summary.daysRemainingToRecordsClose)
        assertFalse(summary.isRecordsOverdue)
        assertEquals(1, summary.pendingJustificationsCount)
    }

    @Test
    fun `selector global filtra CourseViewModel, EnrollmentViewModel, SessionViewModel y ReportViewModel y activa modo historico`() = runTest {
        val generateReportUseCase = mockk<GenerateReportUseCase>()
        coEvery { generateReportUseCase("sem-2026-2") } returns Result.success(
            AcademicReport("sem-2026-2", 1_000L, 1, 2, 95.0, 0, emptyList())
        )
        coEvery { generateReportUseCase("sem-2026-1") } returns Result.success(
            AcademicReport("sem-2026-1", 1_000L, 1, 1, 100.0, 0, emptyList())
        )

        val semesterViewModel = SemesterViewModel(
            semesterRepository = semesterRepository,
            courseRepository = courseRepository,
            sessionRepository = sessionRepository,
            attendanceRepository = attendanceRepository,
            justificationRepository = justificationRepository,
            createSemesterUseCase = CreateSemesterUseCase(semesterRepository),
            updateSemesterUseCase = UpdateSemesterUseCase(semesterRepository),
            deleteSemesterUseCase = DeleteSemesterUseCase(semesterRepository, courseRepository),
            cloneSemesterOfferUseCase = CloneSemesterOfferUseCase(semesterRepository, courseRepository),
            reviewJustificationUseCase = ReviewJustificationUseCase(
                justificationRepository,
                attendanceRepository,
                sessionRepository,
                semesterRepository
            ),
            selectedSemesterStore = selectedSemesterStore
        )

        val courseViewModel = CourseViewModel(
            courseRepository = courseRepository,
            createCourseUseCase = CreateCourseUseCase(courseRepository, semesterRepository, mockk(relaxed = true), mockk(relaxed = true)),
            updateCourseUseCase = UpdateCourseUseCase(courseRepository, semesterRepository, mockk(relaxed = true), mockk(relaxed = true)),
            deleteCourseUseCase = DeleteCourseUseCase(courseRepository, enrollmentRepository, sessionRepository, semesterRepository),
            selectedSemesterStore = selectedSemesterStore
        )

        val enrollmentViewModel = EnrollmentViewModel(
            enrollmentRepository = enrollmentRepository,
            createEnrollmentUseCase = CreateEnrollmentUseCase(enrollmentRepository, courseRepository, semesterRepository),
            createEnrollmentsBatchUseCase = CreateEnrollmentsBatchUseCase(enrollmentRepository, courseRepository, semesterRepository),
            updateEnrollmentUseCase = UpdateEnrollmentUseCase(enrollmentRepository, courseRepository, semesterRepository),
            deleteEnrollmentUseCase = DeleteEnrollmentUseCase(enrollmentRepository, semesterRepository),
            selectedSemesterStore = selectedSemesterStore
        )

        val sessionViewModel = SessionViewModel(
            sessionRepository = sessionRepository,
            createSessionUseCase = CreateSessionUseCase(sessionRepository, courseRepository, semesterRepository),
            selectedSemesterStore = selectedSemesterStore,
            getCurrentLocationUseCase = mockk(relaxed = true)
        )
        sessionViewModel.loadSessionsByProfessor("prof-1")

        val reportViewModel = ReportViewModel(
            generateReportUseCase = generateReportUseCase,
            seedMetricsTestBenchUseCase = mockk(relaxed = true),
            clearMetricsTestBenchUseCase = mockk(relaxed = true),
            semesterRepository = semesterRepository,
            courseRepository = courseRepository,
            selectedSemesterStore = selectedSemesterStore
        )

        // Estado inicial: semestre ACTIVE (2026-II)
        assertEquals("sem-2026-2", semesterViewModel.currentSemester.value?.id)
        assertEquals(listOf("c-active"), courseViewModel.uiState.value.courses.map { it.id })
        assertFalse(courseViewModel.uiState.value.isHistoricalReadOnly)
        assertEquals(listOf("e-1"), enrollmentViewModel.uiState.value.enrollments.map { it.id })
        assertEquals(listOf("s-1", "s-2"), sessionViewModel.uiState.value.sessions.map { it.id })
        assertEquals("sem-2026-2", reportViewModel.uiState.value.academicReport?.semesterId)

        // Cambio en el selector global hacia período histórico CLOSED (2026-I)
        semesterViewModel.selectSemester(closedSemester)

        assertEquals("sem-2026-1", semesterViewModel.currentSemester.value?.id)
        assertEquals(listOf("c-closed"), courseViewModel.uiState.value.courses.map { it.id })
        assertTrue(courseViewModel.uiState.value.isHistoricalReadOnly)
        assertEquals(listOf("e-2"), enrollmentViewModel.uiState.value.enrollments.map { it.id })
        assertTrue(enrollmentViewModel.uiState.value.isHistoricalReadOnly)
        assertEquals(listOf("s-3"), sessionViewModel.uiState.value.sessions.map { it.id })
        assertTrue(sessionViewModel.uiState.value.isHistoricalReadOnly)
        assertEquals("sem-2026-1", reportViewModel.uiState.value.academicReport?.semesterId)
        assertTrue(reportViewModel.uiState.value.isHistoricalReadOnly)
    }

    @Test
    fun `openSemesterFromPrevious emite UiState Success al crear semestre y clonar cursos`() = runTest {
        val semesterViewModel = SemesterViewModel(
            semesterRepository = semesterRepository,
            courseRepository = courseRepository,
            sessionRepository = sessionRepository,
            attendanceRepository = attendanceRepository,
            justificationRepository = justificationRepository,
            createSemesterUseCase = CreateSemesterUseCase(semesterRepository),
            updateSemesterUseCase = UpdateSemesterUseCase(semesterRepository),
            deleteSemesterUseCase = DeleteSemesterUseCase(semesterRepository, courseRepository),
            cloneSemesterOfferUseCase = CloneSemesterOfferUseCase(semesterRepository, courseRepository),
            reviewJustificationUseCase = ReviewJustificationUseCase(
                justificationRepository,
                attendanceRepository,
                sessionRepository,
                semesterRepository
            ),
            selectedSemesterStore = selectedSemesterStore
        )

        val newSemester = Semester("sem-2027-1", "2027-I", 40_000L, 50_000L, SemesterStatus.PLANNING, 55_000L)
        coEvery { semesterRepository.getSemesterById("sem-2027-1") } returns newSemester

        semesterViewModel.openSemesterFromPrevious(newSemester, sourceSemesterId = "sem-2026-2")

        val opState = semesterViewModel.uiState.value.operationState
        assertTrue(opState is UiState.Success)
        assertTrue((opState as UiState.Success).data.contains("1 curso(s) clonado(s)"))
    }

    @Test
    fun `CourseViewModel incluye cursos por nombre de semestre o sin asignar y soporta mostrar todos`() = runTest {
        val mixedCourses = listOf(
            Course("c-id", "CS-201", "Móviles II", 4, "prof-1", "sem-2026-2", "Lun 08:00"),
            Course("c-name", "CS-202", "Base de Datos", 4, "prof-1", "2026-II", "Mar 10:00"),
            Course("c-legacy", "CS-203", "Algoritmos", 3, "prof-1", "", "Mie 12:00"),
            Course("c-other", "CS-101", "Móviles I", 4, "prof-1", "sem-2026-1", "Jue 08:00")
        )
        every { courseRepository.getCourses() } returns flowOf(mixedCourses)
        selectedSemesterStore.selectSemester(activeSemester)

        val courseViewModel = CourseViewModel(
            courseRepository = courseRepository,
            createCourseUseCase = CreateCourseUseCase(courseRepository, semesterRepository, mockk(relaxed = true), mockk(relaxed = true)),
            updateCourseUseCase = UpdateCourseUseCase(courseRepository, semesterRepository, mockk(relaxed = true), mockk(relaxed = true)),
            deleteCourseUseCase = DeleteCourseUseCase(courseRepository, enrollmentRepository, sessionRepository, semesterRepository),
            selectedSemesterStore = selectedSemesterStore
        )

        assertEquals(4, courseViewModel.uiState.value.allCoursesCount)
        assertFalse(courseViewModel.uiState.value.showAllSemesters)
        assertEquals(
            listOf("c-id", "c-name", "c-legacy"),
            courseViewModel.uiState.value.courses.map { it.id }
        )

        courseViewModel.setShowAllSemesters(true)

        assertTrue(courseViewModel.uiState.value.showAllSemesters)
        assertEquals(
            listOf("c-id", "c-name", "c-legacy", "c-other"),
            courseViewModel.uiState.value.courses.map { it.id }
        )

        courseViewModel.setShowAllSemesters(false)
        assertEquals(
            listOf("c-id", "c-name", "c-legacy"),
            courseViewModel.uiState.value.courses.map { it.id }
        )
    }
}
