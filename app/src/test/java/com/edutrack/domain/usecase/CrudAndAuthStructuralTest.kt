package com.edutrack.domain.usecase

import com.edutrack.domain.model.AttendanceStatus
import com.edutrack.domain.model.Course
import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.Justification
import com.edutrack.domain.model.JustificationStatus
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.Session
import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.AttendanceRepository
import com.edutrack.domain.repository.AuthRepository
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.JustificationRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.SessionRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas estructurales (caja blanca) para autenticación, CRUD de matrículas,
 * borrado protegido de cursos y flujo de revisión de justificaciones.
 */
class CrudAndAuthStructuralTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var courseRepository: CourseRepository
    private lateinit var enrollmentRepository: EnrollmentRepository
    private lateinit var sessionRepository: SessionRepository
    private lateinit var semesterRepository: SemesterRepository
    private lateinit var justificationRepository: JustificationRepository
    private lateinit var attendanceRepository: AttendanceRepository

    private val activeSemester = Semester("sem-active", "2026-II", 1_000L, 9_000L, SemesterStatus.ACTIVE)
    private val sampleCourse = Course("c-1", "BD-204", "Bases de Datos", 4, "prof-1", "sem-active", "Lun 08:00")
    private val sampleEnrollment = Enrollment("enr-1", "stu-1", "c-1", "sem-active", 2_000L, EnrollmentStatus.ACTIVE)

    @Before
    fun setUp() {
        authRepository = mockk(relaxed = true)
        courseRepository = mockk(relaxed = true)
        enrollmentRepository = mockk(relaxed = true)
        sessionRepository = mockk(relaxed = true)
        semesterRepository = mockk(relaxed = true)
        justificationRepository = mockk(relaxed = true)
        attendanceRepository = mockk(relaxed = true)

        coEvery { courseRepository.getCourseById("c-1") } returns sampleCourse
        coEvery { courseRepository.getCourseById("missing") } returns null
        coEvery { semesterRepository.getSemesterById("sem-active") } returns activeSemester
        coEvery { semesterRepository.getSemesterById("missing-sem") } returns null
    }

    @Test
    fun `SignInWithEmailUseCase cubre todas las ramas de validacion y normalizacion`() = runTest {
        val expectedUser = User("u-1", "Sofía", "estudiante@edutrack.edu", UserRole.STUDENT)
        coEvery { authRepository.signInWithEmail("estudiante@edutrack.edu", "password123") } returns Result.success(expectedUser)

        val useCase = SignInWithEmailUseCase(authRepository)

        assertTrue(useCase("   ", "password123").isFailure)
        assertTrue(useCase("correo-invalido", "password123").isFailure)
        assertTrue(useCase("estudiante@edutrack.edu", "   ").isFailure)
        assertTrue(useCase("estudiante@edutrack.edu", "12345").isFailure)

        val ok = useCase("  ESTUDIANTE@Edutrack.edu ", "password123")
        assertTrue(ok.isSuccess)
        assertEquals("u-1", ok.getOrThrow().id)
    }

    @Test
    fun `CreateEnrollmentUseCase valida campos, duplicados activos y permite reingreso tras retiro`() = runTest {
        val useCase = CreateEnrollmentUseCase(enrollmentRepository, courseRepository, semesterRepository)

        // Campos vacíos
        assertTrue(useCase(sampleEnrollment.copy(studentId = ""), UserRole.COORDINATOR).isFailure)
        assertTrue(useCase(sampleEnrollment.copy(courseId = ""), UserRole.COORDINATOR).isFailure)
        assertTrue(useCase(sampleEnrollment.copy(semesterId = ""), UserRole.COORDINATOR).isFailure)
        assertTrue(useCase(sampleEnrollment.copy(courseId = "missing"), UserRole.COORDINATOR).isFailure)
        assertTrue(useCase(sampleEnrollment.copy(semesterId = "missing-sem"), UserRole.COORDINATOR).isFailure)

        // Bloqueo por matrícula duplicada ACTIVE
        every { enrollmentRepository.getEnrollmentsByStudent("stu-1") } returns flowOf(listOf(sampleEnrollment))
        assertTrue(useCase(sampleEnrollment.copy(id = "enr-dup"), UserRole.COORDINATOR).isFailure)

        // Permitido cuando la matrícula previa estaba WITHDRAWN
        every {
            enrollmentRepository.getEnrollmentsByStudent("stu-1")
        } returns flowOf(listOf(sampleEnrollment.copy(status = EnrollmentStatus.WITHDRAWN)))
        assertTrue(useCase(sampleEnrollment.copy(id = "enr-new"), UserRole.COORDINATOR).isSuccess)
        coVerify(exactly = 1) { enrollmentRepository.createEnrollment(match { it.id == "enr-new" }) }
    }

    @Test
    fun `UpdateEnrollmentUseCase y DeleteEnrollmentUseCase validan rol COORDINATOR y campos`() = runTest {
        val updateUseCase = UpdateEnrollmentUseCase(enrollmentRepository, courseRepository, semesterRepository)
        val deleteUseCase = DeleteEnrollmentUseCase(enrollmentRepository, semesterRepository)

        assertTrue(updateUseCase(sampleEnrollment, UserRole.ADMIN).isFailure)
        assertTrue(updateUseCase(sampleEnrollment.copy(id = ""), UserRole.COORDINATOR).isFailure)
        assertTrue(updateUseCase(sampleEnrollment.copy(status = EnrollmentStatus.COMPLETED), UserRole.COORDINATOR).isSuccess)

        every { enrollmentRepository.getEnrollments() } returns flowOf(listOf(sampleEnrollment))
        assertTrue(deleteUseCase("enr-1", UserRole.PROFESSOR).isFailure)
        assertTrue(deleteUseCase("   ", UserRole.COORDINATOR).isFailure)
        assertTrue(deleteUseCase("enr-1", UserRole.COORDINATOR).isSuccess)
        coVerify(exactly = 1) { enrollmentRepository.deleteEnrollment("enr-1") }
    }

    @Test
    fun `DeleteCourseUseCase bloquea cursos con matriculas o sesiones y elimina cursos limpios`() = runTest {
        val useCase = DeleteCourseUseCase(courseRepository, enrollmentRepository, sessionRepository, semesterRepository)

        assertTrue(useCase("").isFailure)
        assertTrue(useCase("missing").isFailure)

        // Bloqueado si tiene matrículas
        every { enrollmentRepository.getEnrollmentsByCourse("c-1") } returns flowOf(listOf(sampleEnrollment))
        assertTrue(useCase("c-1").isFailure)

        // Bloqueado si no tiene matrículas pero sí sesiones
        every { enrollmentRepository.getEnrollmentsByCourse("c-1") } returns flowOf(emptyList())
        every { sessionRepository.getSessionsByCourse("c-1") } returns flowOf(
            listOf(Session("s-1", "c-1", "prof-1", "sem-active", 1L, 1L, 2L, 30, "QR", false))
        )
        assertTrue(useCase("c-1").isFailure)

        // Exitoso cuando no tiene matrículas ni sesiones
        every { sessionRepository.getSessionsByCourse("c-1") } returns flowOf(emptyList())
        assertTrue(useCase("c-1").isSuccess)
        coVerify(exactly = 1) { courseRepository.deleteCourse("c-1") }
    }

    @Test
    fun `ReviewJustificationUseCase diferencia entre REJECTED y APPROVED actualizando asistencia`() = runTest {
        val pendingJust = Justification("j-1", "att-1", "stu-1", "s-1", "Reposo médico", 3_000L, JustificationStatus.PENDING)
        val approvedJust = pendingJust.copy(id = "j-done", status = JustificationStatus.APPROVED)
        val session = Session("s-1", "c-1", "prof-1", "sem-active", 1_000L, 1_000L, 2_000L, 30, "QR", false)

        every { justificationRepository.getJustifications() } returns flowOf(listOf(pendingJust, approvedJust))
        every { sessionRepository.getSessions() } returns flowOf(listOf(session))

        val useCase = ReviewJustificationUseCase(
            justificationRepository,
            attendanceRepository,
            sessionRepository,
            semesterRepository
        )

        assertTrue(useCase("", JustificationStatus.APPROVED).isFailure)
        assertTrue(useCase("j-1", JustificationStatus.PENDING).isFailure)
        assertTrue(useCase("inexistente", JustificationStatus.APPROVED).isFailure)
        assertTrue(useCase("j-done", JustificationStatus.REJECTED).isFailure)

        // Rechazar NO cambia la asistencia a JUSTIFIED
        assertTrue(useCase("j-1", JustificationStatus.REJECTED).isSuccess)
        coVerify(exactly = 0) { attendanceRepository.updateAttendanceStatus(any(), any()) }

        // Aprobar SÍ actualiza la asistencia a JUSTIFIED
        assertTrue(useCase("j-1", JustificationStatus.APPROVED).isSuccess)
        coVerify(exactly = 1) { attendanceRepository.updateAttendanceStatus("att-1", AttendanceStatus.JUSTIFIED) }
    }
}
