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
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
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

        every { sessionRepository.getSessions() } returns flowOf(listOf(session))
        every { enrollmentRepository.getEnrollmentsByStudent("stu-1") } returns flowOf(listOf(enrollment))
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
}
