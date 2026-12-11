package com.edutrack.domain.usecase

import com.edutrack.domain.model.Course
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.Session
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.SessionRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas estructurales (caja blanca) para [CreateSessionUseCase].
 * Cubre validaciones de parámetros, límites geográficos, propiedad docente, estado de semestre
 * y cierre automático de sesiones activas previas.
 */
class CreateSessionStructuralTest {

    private lateinit var sessionRepository: SessionRepository
    private lateinit var courseRepository: CourseRepository
    private lateinit var semesterRepository: SemesterRepository
    private lateinit var useCase: CreateSessionUseCase

    private val activeSemester = Semester("sem-1", "2026-II", 1_000L, 9_000L, SemesterStatus.ACTIVE)
    private val planningSemester = Semester("sem-plan", "2027-I", 10_000L, 20_000L, SemesterStatus.PLANNING)
    private val validCourse = Course("course-1", "BD-204", "Bases de Datos", 4, "prof-carlos", "sem-1", "Mar 10:00")

    @Before
    fun setUp() {
        sessionRepository = mockk(relaxed = true)
        courseRepository = mockk()
        semesterRepository = mockk()

        coEvery { courseRepository.getCourseById("course-1") } returns validCourse
        coEvery { courseRepository.getCourseById("missing") } returns null
        coEvery { semesterRepository.getSemesterById("sem-1") } returns activeSemester
        coEvery { semesterRepository.getSemesterById("sem-plan") } returns planningSemester
        coEvery { semesterRepository.getSemesterById("missing-sem") } returns null
        coEvery { sessionRepository.getActiveSession("course-1") } returns null

        useCase = CreateSessionUseCase(sessionRepository, courseRepository, semesterRepository)
    }

    @Test
    fun `rechaza parametros obligatorios vacios o duracion no positiva`() = runTest {
        assertTrue(useCase("", "prof-carlos", "sem-1", 60).isFailure)
        assertTrue(useCase("course-1", "", "sem-1", 60).isFailure)
        assertTrue(useCase("course-1", "prof-carlos", "", 60).isFailure)
        assertTrue(useCase("course-1", "prof-carlos", "sem-1", 0).isFailure)
        assertTrue(useCase("course-1", "prof-carlos", "sem-1", -15).isFailure)
    }

    @Test
    fun `rechaza coordenadas GPS o radio fuera de limites`() = runTest {
        assertTrue(useCase("course-1", "prof-carlos", "sem-1", 30, latitude = 95.0, longitude = -70.0).isFailure)
        assertTrue(useCase("course-1", "prof-carlos", "sem-1", 30, latitude = -91.0, longitude = -70.0).isFailure)
        assertTrue(useCase("course-1", "prof-carlos", "sem-1", 30, latitude = 8.6, longitude = 185.0).isFailure)
        assertTrue(useCase("course-1", "prof-carlos", "sem-1", 30, latitude = 8.6, longitude = -181.0).isFailure)
        assertTrue(useCase("course-1", "prof-carlos", "sem-1", 30, radiusMeters = 0).isFailure)
    }

    @Test
    fun `rechaza cuando el curso o el semestre no existen`() = runTest {
        assertTrue(useCase("missing", "prof-carlos", "sem-1", 30).isFailure)
        assertTrue(useCase("course-1", "prof-carlos", "missing-sem", 30).isFailure)
    }

    @Test
    fun `rechaza cuando otro docente intenta abrir sesion en un curso ajeno`() = runTest {
        val result = useCase("course-1", "prof-intruso", "sem-1", 45)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("no está autorizado") == true)
        coVerify(exactly = 0) { sessionRepository.createSession(any()) }
    }

    @Test
    fun `rechaza abrir sesion cuando el semestre esta en PLANNING`() = runTest {
        coEvery { courseRepository.getCourseById("course-plan") } returns validCourse.copy(id = "course-plan", semesterId = "sem-plan")
        val result = useCase("course-plan", "prof-carlos", "sem-plan", 45)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("no activo") == true)
    }

    @Test
    fun `cierra sesion activa previa y genera nueva sesion con token QR dinamico`() = runTest {
        val previousActive = Session(
            id = "sess-prev",
            courseId = "course-1",
            professorId = "prof-carlos",
            semesterId = "sem-1",
            date = 1_000L,
            startTime = 1_000L,
            endTime = 2_000L,
            durationMinutes = 30,
            qrCode = "OLD-QR",
            isActive = true
        )
        coEvery { sessionRepository.getActiveSession("course-1") } returns previousActive

        val result = useCase(
            courseId = "course-1",
            professorId = "prof-carlos",
            semesterId = "sem-1",
            durationMinutes = 45,
            startTime = 10_000L,
            latitude = 8.6588,
            longitude = -70.2595,
            radiusMeters = 50
        )

        assertTrue(result.isSuccess)
        val created = result.getOrThrow()
        assertTrue(created.qrCode.startsWith("EDUTRACK-QR-course-1-"))
        assertEquals(10_000L + 45 * 60_000L, created.endTime)
        assertTrue(created.isActive)
        coVerify(exactly = 1) { sessionRepository.updateSession(previousActive.copy(isActive = false)) }
        coVerify(exactly = 1) { sessionRepository.createSession(any()) }
    }
}
