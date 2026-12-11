package com.edutrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.usecase.CreateEnrollmentUseCase
import com.edutrack.domain.usecase.CreateEnrollmentsBatchUseCase
import com.edutrack.domain.usecase.DeleteEnrollmentUseCase
import com.edutrack.domain.usecase.UpdateEnrollmentUseCase
import com.edutrack.presentation.state.EnrollmentUiState
import com.edutrack.presentation.state.SelectedSemesterStore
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
 * ViewModel para gestionar y consultar matrículas estudiantiles filtradas automáticamente
 * por el semestre seleccionado globalmente en [SelectedSemesterStore].
 */
@HiltViewModel
class EnrollmentViewModel @Inject constructor(
    private val enrollmentRepository: EnrollmentRepository,
    private val createEnrollmentUseCase: CreateEnrollmentUseCase,
    private val createEnrollmentsBatchUseCase: CreateEnrollmentsBatchUseCase,
    private val updateEnrollmentUseCase: UpdateEnrollmentUseCase,
    private val deleteEnrollmentUseCase: DeleteEnrollmentUseCase,
    private val selectedSemesterStore: SelectedSemesterStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(EnrollmentUiState(isLoading = true))
    val uiState: StateFlow<EnrollmentUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadEnrollments()
    }

    fun loadEnrollments() {
        observeFilteredEnrollments(
            sourceFlow = enrollmentRepository.getEnrollments(),
            errorFallback = "Error al cargar la lista de matrículas."
        )
    }

    fun loadEnrollmentsByStudent(studentId: String) {
        observeFilteredEnrollments(
            sourceFlow = enrollmentRepository.getEnrollmentsByStudent(studentId),
            errorFallback = "Error al cargar matrículas del estudiante."
        )
    }

    fun loadEnrollmentsByCourse(courseId: String) {
        observeFilteredEnrollments(
            sourceFlow = enrollmentRepository.getEnrollmentsByCourse(courseId),
            errorFallback = "Error al cargar matrículas del curso."
        )
    }

    private fun observeFilteredEnrollments(
        sourceFlow: Flow<List<Enrollment>>,
        errorFallback: String
    ) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            combine(
                sourceFlow,
                selectedSemesterStore.currentSemester
            ) { enrollmentList, selectedSemester ->
                val filtered = if (selectedSemester != null) {
                    enrollmentList.filter { it.semesterId == selectedSemester.id }
                } else {
                    enrollmentList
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
                .collect { (filtered, semesterId, isReadOnly) ->
                    _uiState.update {
                        it.copy(
                            enrollments = filtered,
                            selectedSemesterId = semesterId,
                            isHistoricalReadOnly = isReadOnly,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun enrollStudent(enrollment: Enrollment, actorRole: UserRole = UserRole.COORDINATOR) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, userMessage = null) }
            val result = createEnrollmentUseCase(enrollment, actorRole)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            userMessage = "Matrícula registrada exitosamente."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            error = error.message ?: "Error al registrar la matrícula."
                        )
                    }
                }
            )
        }
    }

    fun enrollStudentsBatch(
        studentIds: List<String>,
        courseId: String,
        courseName: String,
        actorRole: UserRole = UserRole.COORDINATOR
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, userMessage = null) }
            val result = createEnrollmentsBatchUseCase(
                studentIds = studentIds,
                courseId = courseId,
                actorRole = actorRole
            )
            result.fold(
                onSuccess = { count ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            userMessage = "Se matricularon $count estudiante(s) en '$courseName'."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            error = error.message ?: "Error al registrar matrículas grupales."
                        )
                    }
                }
            )
        }
    }

    fun updateEnrollment(enrollment: Enrollment, actorRole: UserRole = UserRole.COORDINATOR) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, userMessage = null) }
            val result = updateEnrollmentUseCase(enrollment, actorRole)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            userMessage = "Estado de matrícula actualizado exitosamente."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            error = error.message ?: "Error al actualizar la matrícula."
                        )
                    }
                }
            )
        }
    }

    fun deleteEnrollment(enrollmentId: String, actorRole: UserRole = UserRole.COORDINATOR) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, userMessage = null) }
            val result = deleteEnrollmentUseCase(enrollmentId, actorRole)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            userMessage = "Matrícula eliminada exitosamente."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            error = error.message ?: "Error al eliminar la matrícula."
                        )
                    }
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, userMessage = null) }
    }
}
