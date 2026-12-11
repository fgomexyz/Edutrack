package com.edutrack.presentation.viewmodel

import com.edutrack.domain.model.Coordinates
import com.edutrack.domain.repository.LocationRepository
import com.edutrack.domain.repository.SessionRepository
import com.edutrack.domain.usecase.CreateSessionUseCase
import com.edutrack.domain.usecase.GetCurrentLocationUseCase
import com.edutrack.presentation.state.SelectedSemesterStore
import com.edutrack.util.MainDispatcherRule
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelLocationTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun createViewModel(locationRepository: LocationRepository): SessionViewModel {
        return SessionViewModel(
            sessionRepository = mockk<SessionRepository>(relaxed = true),
            createSessionUseCase = mockk<CreateSessionUseCase>(relaxed = true),
            selectedSemesterStore = SelectedSemesterStore(),
            getCurrentLocationUseCase = GetCurrentLocationUseCase(locationRepository)
        )
    }

    @Test
    fun `loadCurrentLocation publica la ubicacion del profesor`() = runTest {
        val expected = Coordinates(latitude = 10.4806, longitude = -66.9036)
        val viewModel = createViewModel(object : LocationRepository {
            override suspend fun getCurrentLocation(): Coordinates = expected
        })

        viewModel.loadCurrentLocation()
        advanceUntilIdle()

        assertEquals(expected, viewModel.uiState.value.currentLocation)
        assertFalse(viewModel.uiState.value.isLocating)
        assertNull(viewModel.uiState.value.locationError)
    }

    @Test
    fun `loadCurrentLocation informa si no puede obtener la ubicacion`() = runTest {
        val viewModel = createViewModel(object : LocationRepository {
            override suspend fun getCurrentLocation(): Coordinates? = null
        })

        viewModel.loadCurrentLocation()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.currentLocation)
        assertFalse(viewModel.uiState.value.isLocating)
        assertNotNull(viewModel.uiState.value.locationError)
    }
}
