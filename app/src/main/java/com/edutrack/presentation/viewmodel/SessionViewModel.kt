package com.edutrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edutrack.domain.usecase.GetCurrentLocationUseCase
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.Session
import com.edutrack.domain.repository.SessionRepository
import com.edutrack.domain.usecase.CreateSessionUseCase
import com.edutrack.presentation.state.SelectedSemesterStore
import com.edutrack.presentation.state.SessionUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel encargado de administrar sesiones de clase y códigos QR dinámicos,
 * filtrando automáticamente por el semestre seleccionado en [SelectedSemesterStore].
 */
@HiltViewModel
class SessionViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val createSessionUseCase: CreateSessionUseCase,
    private val selectedSemesterStore: SelectedSemesterStore,
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun loadCurrentLocation() {
        if (_uiState.value.isLocating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLocating = true, locationError = null) }
            getCurrentLocationUseCase().fold(
                onSuccess = { coordinates ->
                    _uiState.update {
                        it.copy(
                            currentLocation = coordinates,
                            isLocating = false,
                            locationError = if (coordinates == null) {
                                "No se pudo obtener la ubicación. Verifica el GPS y los permisos."
                            } else {
                                null
                            }
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            currentLocation = null,
                            isLocating = false,
                            locationError = error.message ?: "No se pudo obtener la ubicación."
                        )
                    }
                }
            )
        }
    }

    fun reportLocationPermissionDenied() {
        _uiState.update {
            it.copy(
                isLocating = false,
                locationError = "Concede el permiso de ubicación para detectar el aula."
            )
        }
    }

    fun reportLocationSettingsDisabled() {
        _uiState.update {
            it.copy(
                isLocating = false,
                locationError = "Activa los servicios de ubicación del dispositivo."
            )
        }
    }

    fun loadSessionsByCourse(courseId: String) {
        observeFilteredSessions(
            sourceFlow = sessionRepository.getSessionsByCourse(courseId),
            errorFallback = "Error al cargar sesiones del curso."
        )
    }

    fun loadSessionsByProfessor(professorId: String) {
        observeFilteredSessions(
            sourceFlow = sessionRepository.getSessionsByProfessor(professorId),
            errorFallback = "Error al cargar sesiones del profesor."
        )
    }

    private fun observeFilteredSessions(
        sourceFlow: Flow<List<Session>>,
        errorFallback: String
    ) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            combine(
                sourceFlow,
                selectedSemesterStore.currentSemester
            ) { sessionList, selectedSemester ->
                val filtered = if (selectedSemester != null) {
                    sessionList.filter { it.semesterId == selectedSemester.id }
                } else {
                    sessionList
                }
                Triple(filtered, selectedSemester?.id, selectedSemester?.isReadOnly ?: false)
            }
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: errorFallback
                        )
                    }
                }
                .collect { (filteredSessions, semesterId, isReadOnly) ->
                    val active = filteredSessions.find {
                        it.isActive && System.currentTimeMillis() in it.startTime..it.endTime
                    }
                    _uiState.update {
                        it.copy(
                            sessions = filteredSessions,
                            activeSession = active,
                            selectedSemesterId = semesterId,
                            isHistoricalReadOnly = isReadOnly,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun createSession(
        courseId: String,
        professorId: String,
        semesterId: String,
        durationMinutes: Int,
        startTime: Long = System.currentTimeMillis(),
        latitude: Double? = null,
        longitude: Double? = null,
        radiusMeters: Int? = 50
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, userMessage = null) }
            val result = createSessionUseCase(
                courseId = courseId,
                professorId = professorId,
                semesterId = semesterId,
                durationMinutes = durationMinutes,
                startTime = startTime,
                latitude = latitude,
                longitude = longitude,
                radiusMeters = radiusMeters
            )
            result.fold(
                onSuccess = { session ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            activeSession = session,
                            newlyCreatedSession = session,
                            userMessage = "Sesión iniciada con código QR activo durante $durationMinutes minutos."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            error = error.message ?: "Error al iniciar la sesión."
                        )
                    }
                }
            )
        }
    }

    fun closeSession(session: Session) {
        viewModelScope.launch {
            if (selectedSemesterStore.currentSemester.value?.status == SemesterStatus.CLOSED) {
                _uiState.update {
                    it.copy(error = "No se puede modificar una sesión perteneciente a un semestre cerrado.")
                }
                return@launch
            }
            _uiState.update { it.copy(isActionLoading = true, error = null) }
            try {
                sessionRepository.updateSession(session.copy(isActive = false))
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        activeSession = null,
                        userMessage = "Sesión de clase finalizada correctamente."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        error = e.message ?: "Error al finalizar la sesión."
                    )
                }
            }
        }
    }

    fun clearNewlyCreatedSession() {
        _uiState.update { it.copy(newlyCreatedSession = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, userMessage = null) }
    }
}
