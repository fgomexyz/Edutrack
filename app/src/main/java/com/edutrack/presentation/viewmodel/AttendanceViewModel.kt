package com.edutrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edutrack.domain.repository.AttendanceRepository
import com.edutrack.domain.repository.SessionRepository
import com.edutrack.domain.usecase.GetCurrentLocationUseCase
import com.edutrack.domain.usecase.RegisterAttendanceUseCase
import com.edutrack.presentation.state.AttendanceUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AttendanceViewModel @Inject constructor(
    private val attendanceRepository: AttendanceRepository,
    private val sessionRepository: SessionRepository,
    private val registerAttendanceUseCase: RegisterAttendanceUseCase,
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AttendanceUiState())
    val uiState: StateFlow<AttendanceUiState> = _uiState.asStateFlow()

    fun loadAttendanceByStudent(studentId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            attendanceRepository.getAttendanceByStudent(studentId)
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: "Error al cargar el historial de asistencia."
                        )
                    }
                }
                .collect { list ->
                    _uiState.update {
                        it.copy(
                            attendanceList = list.sortedByDescending { att -> att.timestamp },
                            isLoading = false
                        )
                    }
                }
        }
    }

    fun loadAttendanceBySession(sessionId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            attendanceRepository.getAttendanceBySession(sessionId)
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: "Error al cargar asistencias de la sesión."
                        )
                    }
                }
                .collect { list ->
                    _uiState.update {
                        it.copy(
                            attendanceList = list,
                            isLoading = false
                        )
                    }
                }
        }
    }

    /**
     * Carga la ubicación actual al abrir la pantalla del estudiante. No bloquea
     * el resto de la interfaz: el estado se refleja en [AttendanceUiState].
     */
    fun loadCurrentLocation() {
        if (_uiState.value.isLocating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLocating = true, locationError = null) }
            getCurrentLocationUseCase().fold(
                onSuccess = { coordinates ->
                    _uiState.update {
                        it.copy(
                            isLocating = false,
                            currentLocation = coordinates,
                            locationError = if (coordinates == null) {
                                "No se pudo obtener la ubicación. Activa el GPS y concede el permiso de ubicación."
                            } else {
                                null
                            }
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLocating = false,
                            currentLocation = null,
                            locationError = error.message ?: "No se pudo obtener la ubicación."
                        )
                    }
                }
            )
        }
    }

    fun registerAttendance(
        qrCode: String,
        studentId: String,
        studentLatitude: Double? = null,
        studentLongitude: Double? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRegistering = true, error = null, successMessage = null) }
            val result = registerAttendanceUseCase(
                qrCode = qrCode,
                studentId = studentId,
                studentLatitude = studentLatitude,
                studentLongitude = studentLongitude
            )
            result.fold(
                onSuccess = { attendance ->
                    val statusLabel = when (attendance.status) {
                        com.edutrack.domain.model.AttendanceStatus.PRESENT -> "Presente"
                        com.edutrack.domain.model.AttendanceStatus.LATE -> "Tardanza"
                        com.edutrack.domain.model.AttendanceStatus.ABSENT -> "Ausente"
                        com.edutrack.domain.model.AttendanceStatus.JUSTIFIED -> "Justificada"
                    }
                    _uiState.update {
                        it.copy(
                            isRegistering = false,
                            lastRegisteredAttendance = attendance,
                            successMessage = "Asistencia registrada correctamente: $statusLabel."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isRegistering = false,
                            error = error.message ?: "Error al registrar asistencia."
                        )
                    }
                }
            )
        }
    }

    /**
     * Obtiene la ubicación real antes de registrar la asistencia. Si no se puede
     * resolver, se pasan coordenadas nulas y RegisterAttendanceUseCase decidirá
     * si la sesión requiere GPS y debe rechazar el registro.
     */
    fun registerAttendanceWithLocation(qrCode: String, studentId: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isRegistering = true, isLocating = true, error = null, successMessage = null)
            }
            val locationResult = getCurrentLocationUseCase()
            if (locationResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isRegistering = false,
                        isLocating = false,
                        error = "No se pudo obtener la ubicación. Active el GPS e intente de nuevo."
                    )
                }
                return@launch
            }
            val coordinates = locationResult.getOrNull()
            _uiState.update {
                it.copy(
                    currentLocation = coordinates,
                    isLocating = false,
                    locationError = null
                )
            }
            registerAttendance(
                qrCode = qrCode,
                studentId = studentId,
                studentLatitude = coordinates?.latitude,
                studentLongitude = coordinates?.longitude
            )
        }
    }

    suspend fun requiresLocationForQr(qrCode: String): Result<Boolean> {
        _uiState.update {
            it.copy(isRegistering = true, error = null, successMessage = null)
        }
        val result = try {
            val session = sessionRepository.getSessionByQrCode(qrCode.trim())
            Result.success(
                session?.let {
                    it.latitude != null && it.longitude != null && it.radiusMeters != null
                } ?: false
            )
        } catch (error: Exception) {
            Result.failure(error)
        }
        if (result.isFailure) {
            _uiState.update {
                it.copy(
                    isRegistering = false,
                    error = result.exceptionOrNull()?.message
                        ?: "No se pudo verificar la sesión del código QR."
                )
            }
        }
        return result
    }

    fun reportAttendanceError(message: String) {
        _uiState.update { it.copy(error = message, isRegistering = false, isLocating = false) }
    }

    fun reportLocationPermissionDenied() {
        _uiState.update {
            it.copy(
                isRegistering = false,
                locationError = "Se necesita permiso de ubicación para las sesiones con geocerca. " +
                    "Habilítalo en Ajustes para registrar tu asistencia."
            )
        }
    }

    fun reportLocationSettingsDisabled() {
        _uiState.update {
            it.copy(
                isRegistering = false,
                locationError = "Activa los servicios de ubicación del dispositivo para obtener tu posición."
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }
}
