package com.edutrack.domain.usecase

import com.edutrack.domain.model.Attendance
import com.edutrack.domain.model.AttendanceStatus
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
 * Pruebas estructurales (caja blanca) para [RegisterAttendanceUseCase].
 * Cubre todas las decisiones, condiciones de borde temporal, unicidad y estados PRESENT/LATE.
 */
class RegisterAttendanceStructuralTest {

    private lateinit var sessionRepository: SessionRepository
    private lateinit var enrollmentRepository: EnrollmentRepository
    private lateinit var attendanceRepository: AttendanceRepository
    private lateinit var semesterRepository: SemesterRepository
    private lateinit var useCase: RegisterAttendanceUseCase

    private val activeSemester = Semester(
        id = "sem-active",
        name = "2026-II",
        startDate = 0L,
        endDate = 10_000_000L,
        status = SemesterStatus.ACTIVE
    )

    private val openSession = Session(
        id = "sess-1",
        courseId = "course-bd",
        professorId = "prof-1",
        semesterId = "sem-active",
        date = 1_000_000L,
        startTime = 1_000_000L,
        endTime = 4_600_000L, // +60 minutos
        durationMinutes = 60,
        qrCode = "EDUTRACK-QR-VALID",
        isActive = true,
        latitude = null,
        longitude = null,
        radiusMeters = null
    )

    private val activeEnrollment = Enrollment(
        id = "enr-1",
        studentId = "stu-sofia",
        courseId = "course-bd",
        semesterId = "sem-active",
        enrollmentDate = 500_000L,
        status = EnrollmentStatus.ACTIVE
    )

    @Before
    fun setUp() {
        sessionRepository = mockk(relaxed = true)
        enrollmentRepository = mockk(relaxed = true)
        attendanceRepository = mockk(relaxed = true)
        semesterRepository = mockk(relaxed = true)

        coEvery { sessionRepository.getSessionByQrCode("EDUTRACK-QR-VALID") } returns openSession
        coEvery { sessionRepository.getSessionByQrCode(match { it != "EDUTRACK-QR-VALID" }) } returns null
        coEvery { semesterRepository.getSemesterById("sem-active") } returns activeSemester
        coEvery { enrollmentRepository.getEnrollmentsByStudentOnce("stu-sofia") } returns listOf(activeEnrollment)
        coEvery { attendanceRepository.getAttendanceByStudentAndSession(any(), any()) } returns null

        useCase = RegisterAttendanceUseCase(
            sessionRepository = sessionRepository,
            enrollmentRepository = enrollmentRepository,
            attendanceRepository = attendanceRepository,
            semesterRepository = semesterRepository
        )
    }

    @Test
    fun `rama 1 - rechaza codigo QR vacio o solo espacios`() = runTest {
        val result = useCase(qrCode = "   ", studentId = "stu-sofia")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `rama 2 - rechaza studentId vacio`() = runTest {
        val result = useCase(qrCode = "EDUTRACK-QR-VALID", studentId = " ")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `rama 3 - rechaza codigo QR que no pertenece a ninguna sesion`() = runTest {
        val result = useCase(qrCode = "QR-INEXISTENTE", studentId = "stu-sofia")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("Código QR inválido") == true)
    }

    @Test
    fun `rama 4 - rechaza sesion marcada como inactiva`() = runTest {
        coEvery { sessionRepository.getSessionByQrCode("EDUTRACK-QR-VALID") } returns openSession.copy(isActive = false)
        val result = useCase(
            qrCode = "EDUTRACK-QR-VALID",
            studentId = "stu-sofia",
            currentTimestamp = 1_100_000L
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("no se encuentra activa") == true)
    }

    @Test
    fun `rama 5 - rechaza registro antes del inicio de la sesion`() = runTest {
        val result = useCase(
            qrCode = "EDUTRACK-QR-VALID",
            studentId = "stu-sofia",
            currentTimestamp = 999_999L
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("aún no ha comenzado") == true)
    }

    @Test
    fun `rama 6 - rechaza registro despues del cierre y desactiva la sesion`() = runTest {
        val result = useCase(
            qrCode = "EDUTRACK-QR-VALID",
            studentId = "stu-sofia",
            currentTimestamp = 4_600_001L
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("ha expirado") == true)
        coVerify(exactly = 1) { sessionRepository.updateSession(openSession.copy(isActive = false)) }
    }

    @Test
    fun `rama 7 - rechaza estudiante con matricula retirada o inexistente`() = runTest {
        coEvery {
            enrollmentRepository.getEnrollmentsByStudentOnce("stu-sofia")
        } returns listOf(activeEnrollment.copy(status = EnrollmentStatus.WITHDRAWN))

        val result = useCase(
            qrCode = "EDUTRACK-QR-VALID",
            studentId = "stu-sofia",
            currentTimestamp = 1_100_000L
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("matriculado en este curso") == true)
    }

    @Test
    fun `rama 8 - rechaza registro duplicado en la misma sesion`() = runTest {
        coEvery {
            attendanceRepository.getAttendanceByStudentAndSession("stu-sofia", "sess-1")
        } returns Attendance("att-1", "sess-1", "stu-sofia", 1_050_000L, AttendanceStatus.PRESENT)

        val result = useCase(
            qrCode = "EDUTRACK-QR-VALID",
            studentId = "stu-sofia",
            currentTimestamp = 1_100_000L
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("registro previo") == true)
    }

    @Test
    fun `rama 9 - registra estado PRESENT dentro de los 15 minutos de tolerancia`() = runTest {
        val exactLimitTimestamp = openSession.startTime + (15 * 60 * 1000L)
        val result = useCase(
            qrCode = "  EDUTRACK-QR-VALID  ",
            studentId = "stu-sofia",
            currentTimestamp = exactLimitTimestamp
        )

        assertTrue(result.isSuccess)
        assertEquals(AttendanceStatus.PRESENT, result.getOrThrow().status)
        coVerify(exactly = 1) { attendanceRepository.registerAttendance(match { it.status == AttendanceStatus.PRESENT }) }
    }

    @Test
    fun `rama 10 - registra estado LATE superados los 15 minutos de tolerancia`() = runTest {
        val lateTimestamp = openSession.startTime + (15 * 60 * 1000L) + 1L
        val result = useCase(
            qrCode = "EDUTRACK-QR-VALID",
            studentId = "stu-sofia",
            currentTimestamp = lateTimestamp
        )

        assertTrue(result.isSuccess)
        assertEquals(AttendanceStatus.LATE, result.getOrThrow().status)
        coVerify(exactly = 1) { attendanceRepository.registerAttendance(match { it.status == AttendanceStatus.LATE }) }
    }

    @Test
    fun `rama 11 - propaga error si falla la escritura final en repositorio`() = runTest {
        coEvery { attendanceRepository.registerAttendance(any()) } throws IllegalStateException("Fallo de escritura")
        val result = useCase(
            qrCode = "EDUTRACK-QR-VALID",
            studentId = "stu-sofia",
            currentTimestamp = 1_050_000L
        )

        assertTrue(result.isFailure)
        assertEquals("Fallo de escritura", result.exceptionOrNull()?.message)
    }
}
