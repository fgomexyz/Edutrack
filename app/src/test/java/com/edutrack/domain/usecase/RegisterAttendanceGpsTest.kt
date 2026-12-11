package com.edutrack.domain.usecase

import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.Session
import com.edutrack.domain.repository.AttendanceRepository
import com.edutrack.domain.repository.EnrollmentRepository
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
 * Fase 2: una sesión con geocerca solo se registra con coordenadas reales
 * dentro del radio permitido.
 */
class RegisterAttendanceGpsTest {

    private lateinit var sessionRepository: SessionRepository
    private lateinit var enrollmentRepository: EnrollmentRepository
    private lateinit var attendanceRepository: AttendanceRepository
    private lateinit var semesterRepository: SemesterRepository
    private lateinit var useCase: RegisterAttendanceUseCase

    @Before
    fun setUp() {
        sessionRepository = mockk(relaxed = true)
        enrollmentRepository = mockk(relaxed = true)
        attendanceRepository = mockk(relaxed = true)
        semesterRepository = mockk(relaxed = true)

        val session = Session(
            id = "sess-gps",
            courseId = "course-1",
            professorId = "prof-1",
            semesterId = "sem-1",
            date = 1_000L,
            startTime = 1_000L,
            endTime = 10_000L,
            durationMinutes = 60,
            qrCode = "QR-GPS",
            isActive = true,
            latitude = 0.0,
            longitude = 0.0,
            radiusMeters = 50
        )
        val enrollment = Enrollment(
            id = "enr-1",
            studentId = "stu-1",
            courseId = "course-1",
            semesterId = "sem-1",
            enrollmentDate = 500L,
            status = EnrollmentStatus.ACTIVE
        )
        val semester = Semester(
            id = "sem-1",
            name = "2026-I",
            startDate = 0L,
            endDate = 20_000L,
            status = SemesterStatus.ACTIVE
        )

        coEvery { sessionRepository.getSessionByQrCode("QR-GPS") } returns session
        coEvery { sessionRepository.getSessionByQrCode(match { it != "QR-GPS" }) } returns null
        coEvery { enrollmentRepository.getEnrollmentsByStudentOnce("stu-1") } returns listOf(enrollment)
        coEvery { semesterRepository.getSemesterById("sem-1") } returns semester
        coEvery { attendanceRepository.getAttendanceByStudentAndSession(any(), any()) } returns null

        useCase = RegisterAttendanceUseCase(
            sessionRepository,
            enrollmentRepository,
            attendanceRepository,
            semesterRepository
        )
    }

    @Test
    fun `registra asistencia dentro de la geocerca`() = runTest {
        val result = useCase(
            qrCode = "QR-GPS",
            studentId = "stu-1",
            studentLatitude = 0.0001,
            studentLongitude = 0.0,
            currentTimestamp = 2_000L
        )

        assertTrue(result.isSuccess)
        assertEquals(
            java.util.UUID.nameUUIDFromBytes("sess-gps\u0000stu-1".toByteArray(Charsets.UTF_8)).toString(),
            result.getOrThrow().id
        )
        coVerify(exactly = 1) { attendanceRepository.registerAttendance(any()) }
    }

    @Test
    fun `rechaza asistencia fuera de la geocerca`() = runTest {
        val result = useCase(
            qrCode = "QR-GPS",
            studentId = "stu-1",
            studentLatitude = 0.01,
            studentLongitude = 0.0,
            currentTimestamp = 2_000L
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("Ubicación fuera del rango") == true)
        coVerify(exactly = 0) { attendanceRepository.registerAttendance(any()) }
    }

    @Test
    fun `rechaza asistencia sin coordenadas cuando la sesion exige GPS`() = runTest {
        val result = useCase(
            qrCode = "QR-GPS",
            studentId = "stu-1",
            currentTimestamp = 2_000L
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("validación de ubicación GPS") == true)
        coVerify(exactly = 0) { attendanceRepository.registerAttendance(any()) }
    }

    @Test
    fun `falla de consulta de duplicados no permite registrar asistencia`() = runTest {
        coEvery {
            attendanceRepository.getAttendanceByStudentAndSession("stu-1", "sess-gps")
        } throws IllegalStateException("No se pudo consultar la asistencia.")

        val result = useCase(
            qrCode = "QR-GPS",
            studentId = "stu-1",
            studentLatitude = 0.0001,
            studentLongitude = 0.0,
            currentTimestamp = 2_000L
        )

        assertTrue(result.isFailure)
        assertEquals("No se pudo consultar la asistencia.", result.exceptionOrNull()?.message)
        coVerify(exactly = 0) { attendanceRepository.registerAttendance(any()) }
    }

    @Test
    fun `sesion expirada devuelve mensaje claro aunque updateSession falle por permisos`() = runTest {
        coEvery {
            sessionRepository.updateSession(any())
        } throws IllegalStateException("PERMISSION_DENIED")

        val result = useCase(
            qrCode = "QR-GPS",
            studentId = "stu-1",
            studentLatitude = 0.0001,
            studentLongitude = 0.0,
            currentTimestamp = 70_000L
        )

        assertTrue(result.isFailure)
        assertEquals(
            "La ventana temporal para el registro de asistencia ha expirado.",
            result.exceptionOrNull()?.message
        )
        coVerify(exactly = 0) { attendanceRepository.registerAttendance(any()) }
    }

    @Test
    fun `error de red al consultar sesion no se enmascara como QR invalido`() = runTest {
        coEvery {
            sessionRepository.getSessionByQrCode("QR-GPS")
        } throws IllegalStateException("No se pudo conectar con el servidor para verificar el código QR.")

        val result = useCase(
            qrCode = "QR-GPS",
            studentId = "stu-1",
            studentLatitude = 0.0001,
            studentLongitude = 0.0,
            currentTimestamp = 2_000L
        )

        assertTrue(result.isFailure)
        assertEquals(
            "No se pudo conectar con el servidor para verificar el código QR.",
            result.exceptionOrNull()?.message
        )
        coVerify(exactly = 0) { attendanceRepository.registerAttendance(any()) }
    }
}
