package com.edutrack.presentation.viewmodel

import com.edutrack.domain.model.Coordinates
import com.edutrack.domain.model.Session
import com.edutrack.domain.repository.AttendanceRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.LocationRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.SessionRepository
import com.edutrack.domain.usecase.GetCurrentLocationUseCase
import com.edutrack.domain.usecase.RegisterAttendanceUseCase
import com.edutrack.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AttendanceViewModelLocationTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun createViewModel(
        locationRepository: LocationRepository,
        sessionRepository: SessionRepository = mockk(relaxed = true)
    ): AttendanceViewModel {
        return AttendanceViewModel(
            attendanceRepository = mockk<AttendanceRepository>(relaxed = true),
            sessionRepository = sessionRepository,
            registerAttendanceUseCase = RegisterAttendanceUseCase(
                sessionRepository = mockk<SessionRepository>(relaxed = true),
                enrollmentRepository = mockk<EnrollmentRepository>(relaxed = true),
                attendanceRepository = mockk<AttendanceRepository>(relaxed = true),
                semesterRepository = mockk<SemesterRepository>(relaxed = true)
            ),
            getCurrentLocationUseCase = GetCurrentLocationUseCase(locationRepository)
        )
    }

    @Test
    fun `loadCurrentLocation publica las coordenadas obtenidas`() = runTest {
        val expected = Coordinates(latitude = 10.4806, longitude = -66.9036)
        val viewModel = createViewModel(object : LocationRepository {
            override suspend fun getCurrentLocation(): Coordinates? = expected
        })

        viewModel.loadCurrentLocation()
        advanceUntilIdle()

        assertEquals(expected, viewModel.uiState.value.currentLocation)
        assertFalse(viewModel.uiState.value.isLocating)
        assertNull(viewModel.uiState.value.locationError)
    }

    @Test
    fun `loadCurrentLocation informa cuando no hay ubicacion disponible`() = runTest {
        val viewModel = createViewModel(object : LocationRepository {
            override suspend fun getCurrentLocation(): Coordinates? = null
        })

        viewModel.loadCurrentLocation()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.currentLocation)
        assertFalse(viewModel.uiState.value.isLocating)
        assertNotNull(viewModel.uiState.value.locationError)
    }

    @Test
    fun `requiresLocationForQr solo activa GPS para sesiones con geocerca`() = runTest {
        val sessionRepository = mockk<SessionRepository>()
        val gpsSession = Session(
            id = "session-gps",
            courseId = "course",
            professorId = "professor",
            semesterId = "semester",
            date = 1L,
            startTime = 1L,
            endTime = 10L,
            durationMinutes = 60,
            qrCode = "QR-GPS",
            isActive = true,
            latitude = 10.0,
            longitude = -66.0,
            radiusMeters = 50
        )
        coEvery { sessionRepository.getSessionByQrCode("QR-GPS") } returns gpsSession
        coEvery { sessionRepository.getSessionByQrCode("QR-UNKNOWN") } returns null
        val viewModel = createViewModel(
            locationRepository = mockk(relaxed = true),
            sessionRepository = sessionRepository
        )

        assertTrue(viewModel.requiresLocationForQr("QR-GPS").getOrThrow())
        assertFalse(viewModel.requiresLocationForQr("QR-UNKNOWN").getOrThrow())
    }
}
