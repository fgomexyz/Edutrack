package com.edutrack.domain.usecase

import com.edutrack.domain.model.Course
import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.Justification
import com.edutrack.domain.model.JustificationStatus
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
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Suite de pruebas que valida la regla de integridad histórica (solo lectura) en semestres
 * con estado [SemesterStatus.CLOSED] sobre Course, Enrollment, Session, Attendance y Justification.
 */
class ClosedSemesterIntegrityTest {

    private lateinit var courseRepository: CourseRepository
    private lateinit var enrollmentRepository: EnrollmentRepository
    private lateinit var sessionRepository: SessionRepository
    private lateinit var attendanceRepository: AttendanceRepository
    private lateinit var justificationRepository: JustificationRepository
    private lateinit var semesterRepository: SemesterRepository
    private lateinit var professorRepository: ProfessorRepository
    private lateinit var userRepository: UserRepository

    private val closedSemester = Semester("sem-closed", "2025-II", 1_000L, 5_000L, SemesterStatus.CLOSED)
    private val closingSemester = Semester("sem-closing", "2026-I", 6_000L, 10_000L, SemesterStatus.CLOSING_RECORDS, 12_000L)
    private val sampleCourse = Course("course-1", "CS-201", "Arquitectura", 4, "prof-1", "sem-closed", "Lun 10:00")
    private val sampleEnrollment = Enrollment("enr-1", "stu-1", "course-1", "sem-closed", 2_000L, EnrollmentStatus.ACTIVE)

    @Before
    fun setUp() {
        courseRepository = mockk(relaxed = true)
        enrollmentRepository = mockk(relaxed = true)
        sessionRepository = mockk(relaxed = true)
        attendanceRepository = mockk(relaxed = true)
        justificationRepository = mockk(relaxed = true)
        semesterRepository = mockk()
        professorRepository = mockk(relaxed = true)
        userRepository = mockk(relaxed = true)

        coEvery { semesterRepository.getSemesterById("sem-closed") } returns closedSemester
        coEvery { semesterRepository.getSemesterById("sem-closing") } returns closingSemester
        coEvery { professorRepository.getProfessorById("prof-1") } returns Professor("prof-1", "u-1", "EMP-01")
        coEvery { courseRepository.getCourseById("course-1") } returns sampleCourse
    }

    @Test
    fun `CreateCourseUseCase bloquea crear cursos en semestre CLOSED`() = runTest {
        val useCase = CreateCourseUseCase(courseRepository, semesterRepository, professorRepository, userRepository)
        val result = useCase(sampleCourse)
        assertTrue(result.isFailure)
        coVerify(exactly = 0) { courseRepository.createCourse(any()) }
    }

    @Test
    fun `CreateCourseUseCase acepta usuario con rol PROFESSOR aunque no exista documento en professors`() = runTest {
        coEvery { professorRepository.getProfessorById("user-prof-uid") } returns null
        coEvery { professorRepository.getProfessorByUserId("user-prof-uid") } returns null
        coEvery { userRepository.getUserById("user-prof-uid") } returns User(
            id = "user-prof-uid",
            name = "Docente",
            email = "docente@edutrack.test",
            role = UserRole.PROFESSOR
        )

        val useCase = CreateCourseUseCase(courseRepository, semesterRepository, professorRepository, userRepository)
        val result = useCase(sampleCourse.copy(professorId = "user-prof-uid", semesterId = "sem-closing"))

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { courseRepository.createCourse(any()) }
    }

    @Test
    fun `UpdateCourseUseCase bloquea modificar cursos en semestre CLOSED`() = runTest {
        val useCase = UpdateCourseUseCase(courseRepository, semesterRepository, professorRepository, userRepository)
        val result = useCase(sampleCourse.copy(name = "Arquitectura Editada"))
        assertTrue(result.isFailure)
        coVerify(exactly = 0) { courseRepository.updateCourse(any()) }
    }

    @Test
    fun `DeleteCourseUseCase bloquea eliminar cursos en semestre CLOSED`() = runTest {
        val useCase = DeleteCourseUseCase(courseRepository, enrollmentRepository, sessionRepository, semesterRepository)
        val result = useCase("course-1")
        assertTrue(result.isFailure)
        coVerify(exactly = 0) { courseRepository.deleteCourse(any()) }
    }

    @Test
    fun `CreateEnrollment, UpdateEnrollment y DeleteEnrollment bloquean mutaciones en semestre CLOSED`() = runTest {
        every { enrollmentRepository.getEnrollments() } returns flowOf(listOf(sampleEnrollment))

        val createUseCase = CreateEnrollmentUseCase(enrollmentRepository, courseRepository, semesterRepository)
        val updateUseCase = UpdateEnrollmentUseCase(enrollmentRepository, courseRepository, semesterRepository)
        val deleteUseCase = DeleteEnrollmentUseCase(enrollmentRepository, semesterRepository)

        assertTrue(createUseCase(sampleEnrollment).isFailure)
        assertTrue(updateUseCase(sampleEnrollment.copy(status = EnrollmentStatus.WITHDRAWN)).isFailure)
        assertTrue(deleteUseCase("enr-1").isFailure)

        coVerify(exactly = 0) { enrollmentRepository.createEnrollment(any()) }
        coVerify(exactly = 0) { enrollmentRepository.updateEnrollment(any()) }
        coVerify(exactly = 0) { enrollmentRepository.deleteEnrollment(any()) }
    }

    @Test
    fun `CreateEnrollment, UpdateEnrollment y DeleteEnrollment solo permiten a COORDINATOR`() = runTest {
        val activeEnrollment = sampleEnrollment.copy(semesterId = "sem-closing")
        every { enrollmentRepository.getEnrollments() } returns flowOf(listOf(activeEnrollment))
        every { enrollmentRepository.getEnrollmentsByStudent("stu-1") } returns flowOf(emptyList())

        val createUseCase = CreateEnrollmentUseCase(enrollmentRepository, courseRepository, semesterRepository)
        val updateUseCase = UpdateEnrollmentUseCase(enrollmentRepository, courseRepository, semesterRepository)
        val deleteUseCase = DeleteEnrollmentUseCase(enrollmentRepository, semesterRepository)

        assertTrue(createUseCase(activeEnrollment, UserRole.ADMIN).isFailure)
        assertTrue(updateUseCase(activeEnrollment, UserRole.ADMIN).isFailure)
        assertTrue(deleteUseCase(activeEnrollment.id, UserRole.ADMIN).isFailure)
        assertTrue(createUseCase(activeEnrollment, UserRole.STUDENT).isFailure)

        assertTrue(createUseCase(activeEnrollment, UserRole.COORDINATOR).isSuccess)
        assertTrue(updateUseCase(activeEnrollment.copy(status = EnrollmentStatus.WITHDRAWN), UserRole.COORDINATOR).isSuccess)
        assertTrue(deleteUseCase(activeEnrollment.id, UserRole.COORDINATOR).isSuccess)
    }

    @Test
    fun `CreateSessionUseCase bloquea abrir sesiones en semestre CLOSED`() = runTest {
        val useCase = CreateSessionUseCase(sessionRepository, courseRepository, semesterRepository)
        val result = useCase(
            courseId = "course-1",
            professorId = "prof-1",
            semesterId = "sem-closed",
            durationMinutes = 15
        )
        assertTrue(result.isFailure)
        coVerify(exactly = 0) { sessionRepository.createSession(any()) }
    }

    @Test
    fun `RegisterAttendanceUseCase bloquea registrar asistencia en semestre CLOSED`() = runTest {
        val session = Session(
            id = "sess-1",
            courseId = "course-1",
            professorId = "prof-1",
            semesterId = "sem-closed",
            date = 2_000L,
            startTime = 2_000L,
            endTime = 5_000L,
            durationMinutes = 30,
            qrCode = "QR-VALID-123",
            isActive = true
        )
        coEvery { sessionRepository.getSessionByQrCode("QR-VALID-123") } returns session
        every { sessionRepository.getSessions() } returns flowOf(listOf(session))

        val useCase = RegisterAttendanceUseCase(
            sessionRepository,
            enrollmentRepository,
            attendanceRepository,
            semesterRepository
        )
        val result = useCase(qrCode = "QR-VALID-123", studentId = "stu-1", currentTimestamp = 2_500L)

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { attendanceRepository.registerAttendance(any()) }
    }

    @Test
    fun `ReviewJustificationUseCase bloquea revisar en CLOSED pero permite en CLOSING_RECORDS`() = runTest {
        val jClosed = Justification("j-1", "att-1", "stu-1", "sess-closed", "Salud", 3_000L, JustificationStatus.PENDING)
        val jClosing = Justification("j-2", "att-2", "stu-1", "sess-closing", "Salud", 8_000L, JustificationStatus.PENDING)
        val sessClosed = Session("sess-closed", "course-1", "prof-1", "sem-closed", 2_000L, 2_000L, 3_000L, 15, "QR1", false)
        val sessClosing = Session("sess-closing", "course-2", "prof-1", "sem-closing", 8_000L, 8_000L, 9_000L, 15, "QR2", false)

        every { justificationRepository.getJustifications() } returns flowOf(listOf(jClosed, jClosing))
        every { sessionRepository.getSessions() } returns flowOf(listOf(sessClosed, sessClosing))

        val useCase = ReviewJustificationUseCase(
            justificationRepository,
            attendanceRepository,
            sessionRepository,
            semesterRepository
        )

        assertTrue(useCase("j-1", JustificationStatus.APPROVED).isFailure)
        assertTrue(useCase("j-2", JustificationStatus.APPROVED).isSuccess)
    }
}
