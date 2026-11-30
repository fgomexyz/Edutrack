package com.edutrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edutrack.domain.model.Justification
import com.edutrack.domain.model.JustificationStatus
import com.edutrack.domain.repository.JustificationRepository
import com.edutrack.domain.usecase.ReviewJustificationUseCase
import com.edutrack.presentation.state.JustificationUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class JustificationViewModel @Inject constructor(
    private val justificationRepository: JustificationRepository,
    private val reviewJustificationUseCase: ReviewJustificationUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(JustificationUiState(isLoading = true))
    val uiState: StateFlow<JustificationUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadJustifications()
    }

    fun loadJustifications() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            justificationRepository.getJustifications()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: "Error al cargar las justificaciones."
                        )
                    }
                }
                .collect { list ->
                    _uiState.update {
                        it.copy(
                            justifications = list.sortedByDescending { j -> j.date },
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun loadJustificationsByStudent(studentId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            justificationRepository.getJustificationsByStudent(studentId)
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: "Error al cargar las justificaciones del estudiante."
                        )
                    }
                }
                .collect { list ->
                    _uiState.update {
                        it.copy(
                            justifications = list.sortedByDescending { j -> j.date },
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun submitJustification(
        attendanceId: String,
        studentId: String,
        sessionId: String,
        reason: String
    ) {
        viewModelScope.launch {
            if (reason.isBlank()) {
                _uiState.update { it.copy(error = "El motivo de la justificación no puede estar vacío.") }
                return@launch
            }

            _uiState.update { it.copy(isActionLoading = true, error = null, successMessage = null) }
            try {
                val justification = Justification(
                    id = UUID.randomUUID().toString(),
                    attendanceId = attendanceId,
                    studentId = studentId,
                    sessionId = sessionId,
                    reason = reason.trim(),
                    date = System.currentTimeMillis(),
                    status = JustificationStatus.PENDING
                )
                justificationRepository.createJustification(justification)
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        successMessage = "Solicitud de justificación enviada exitosamente para revisión."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        error = e.message ?: "Error al registrar la solicitud de justificación."
                    )
                }
            }
        }
    }

    fun reviewJustification(justificationId: String, newStatus: JustificationStatus) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, successMessage = null) }
            val result = reviewJustificationUseCase(justificationId, newStatus)
            result.fold(
                onSuccess = {
                    val statusText = if (newStatus == JustificationStatus.APPROVED) "aprobada" else "rechazada"
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            successMessage = "La justificación fue $statusText exitosamente."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            error = error.message ?: "Error al revisar la justificación."
                        )
                    }
                }
            )
        }
    }

    fun deleteJustification(justificationId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, successMessage = null) }
            try {
                justificationRepository.deleteJustification(justificationId)
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        successMessage = "Justificación eliminada correctamente."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        error = e.message ?: "Error al eliminar la justificación."
                    )
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }
}
