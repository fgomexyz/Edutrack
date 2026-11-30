package com.edutrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edutrack.domain.repository.AttendanceRepository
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
                    _uiState.update {
                        it.copy(
                            isRegistering = false,
                            lastRegisteredAttendance = attendance,
                            successMessage = "Asistencia registrada correctamente con estado: ${attendance.status.name}."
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
            val locationResult = getCurrentLocationUseCase()
            if (locationResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isRegistering = false,
                        error = "No se pudo obtener la ubicación. Active el GPS e intente de nuevo."
                    )
                }
                return@launch
            }
            val coordinates = locationResult.getOrNull()
            registerAttendance(
                qrCode = qrCode,
                studentId = studentId,
                studentLatitude = coordinates?.latitude,
                studentLongitude = coordinates?.longitude
            )
        }
    }

    fun reportLocationPermissionDenied() {
        _uiState.update {
            it.copy(
                error = "Se necesita permiso de ubicación para las sesiones con geocerca. " +
                    "Habilítalo en Ajustes para registrar tu asistencia."
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }
}
