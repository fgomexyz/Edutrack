package com.edutrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edutrack.domain.model.Attendance
import com.edutrack.domain.model.Course
import com.edutrack.domain.model.Justification
import com.edutrack.domain.model.JustificationStatus
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.Session
import com.edutrack.domain.repository.AttendanceRepository
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.JustificationRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.SessionRepository
import com.edutrack.domain.usecase.CloneSemesterOfferUseCase
import com.edutrack.domain.usecase.CreateSemesterUseCase
import com.edutrack.domain.usecase.DeleteSemesterUseCase
import com.edutrack.domain.usecase.ReviewJustificationUseCase
import com.edutrack.domain.usecase.UpdateSemesterUseCase
import com.edutrack.presentation.state.SelectedSemesterStore
import com.edutrack.presentation.state.SemesterProgressSummary
import com.edutrack.presentation.state.SemesterUiState
import com.edutrack.presentation.state.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * ViewModel responsable del ciclo de vida de los semestres académicos, del selector global
 * de período en la barra superior, del cálculo de progreso de cierre y de la apertura/clonación
 * de semestres desde períodos anteriores.
 */
@HiltViewModel
class SemesterViewModel @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val sessionRepository: SessionRepository,
    private val attendanceRepository: AttendanceRepository,
    private val justificationRepository: JustificationRepository,
    private val createSemesterUseCase: CreateSemesterUseCase,
    private val updateSemesterUseCase: UpdateSemesterUseCase,
    private val deleteSemesterUseCase: DeleteSemesterUseCase,
    private val cloneSemesterOfferUseCase: CloneSemesterOfferUseCase,
    private val reviewJustificationUseCase: ReviewJustificationUseCase,
    private val selectedSemesterStore: SelectedSemesterStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(SemesterUiState(isLoading = true))
    val uiState: StateFlow<SemesterUiState> = _uiState.asStateFlow()

    /**
     * Flujo global con el semestre seleccionado actualmente para consulta u operación.
     */
    val currentSemester: StateFlow<Semester?> = selectedSemesterStore.currentSemester

    private var loadJob: Job? = null

    init {
        observeSelectedSemester()
        loadSemesters()
    }

    private fun observeSelectedSemester() {
        viewModelScope.launch {
            selectedSemesterStore.currentSemester.collect { selected ->
                _uiState.update { it.copy(currentSemester = selected) }
            }
        }
    }

    /**
     * Observa en tiempo real los semestres junto con cursos, sesiones, asistencias y justificaciones
     * para mantener sincronizados el selector global y las tarjetas de progreso de cierre.
     */
    fun loadSemesters() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val coursesFlow = courseRepository.getCourses()
                .onStart { emit(emptyList()) }
                .catch { emit(emptyList()) }
            val sessionsFlow = sessionRepository.getSessions()
                .onStart { emit(emptyList()) }
                .catch { emit(emptyList()) }
            val attendanceFlow = attendanceRepository.getAllAttendance()
                .onStart { emit(emptyList()) }
                .catch { emit(emptyList()) }
            val justificationsFlow = justificationRepository.getJustifications()
                .onStart { emit(emptyList()) }
                .catch { emit(emptyList()) }

            combine(
                semesterRepository.getSemesters(),
                coursesFlow,
                sessionsFlow,
                attendanceFlow,
                justificationsFlow
            ) { semesterList, courses, sessions, attendances, justifications ->
                val sortedSemesters = semesterList.sortedByDescending { it.startDate }
                val progressMap = sortedSemesters.associate { semester ->
                    semester.id to calculateSemesterProgress(
                        semester = semester,
                        courses = courses,
                        sessions = sessions,
                        attendances = attendances,
                        justifications = justifications
                    )
                }
                Triple(sortedSemesters, progressMap, sortedSemesters.firstOrNull { it.status == SemesterStatus.ACTIVE })
            }
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: "Error al cargar la lista de semestres."
                        )
                    }
                }
                .collect { (sortedSemesters, progressMap, activeSemester) ->
                    selectedSemesterStore.syncWithSemesters(sortedSemesters)
                    _uiState.update {
                        it.copy(
                            semesters = sortedSemesters,
                            currentSemester = selectedSemesterStore.currentSemester.value,
                            activeSemester = activeSemester,
                            progressBySemester = progressMap,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    /**
     * Cambia el semestre seleccionado globalmente en la aplicación, provocando el filtrado
     * reactivo de cursos, matrículas, sesiones y reportes hacia ese período.
     */
    fun selectSemester(semester: Semester) {
        selectedSemesterStore.selectSemester(semester)
    }

    /**
     * Registra un nuevo semestre académico validando las reglas de negocio.
     */
    fun createSemester(semester: Semester) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isActionLoading = true,
                    operationState = UiState.Loading,
                    error = null,
                    userMessage = null
                )
            }
            val result = createSemesterUseCase(semester)
            result.fold(
                onSuccess = {
                    val msg = "Semestre '${semester.name}' creado exitosamente."
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            operationState = UiState.Success(msg),
                            userMessage = msg
                        )
                    }
                },
                onFailure = { error ->
                    val msg = error.message ?: "Error al crear el semestre."
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            operationState = UiState.Error(msg),
                            error = msg
                        )
                    }
                }
            )
        }
    }

    /**
     * Ejecuta el flujo de "Aperturar Nuevo Semestre desde Anterior": crea el nuevo período y,
     * si se especifica [sourceSemesterId], clona la oferta académica base de cursos mediante [CloneSemesterOfferUseCase].
     */
    fun openSemesterFromPrevious(
        newSemester: Semester,
        sourceSemesterId: String?
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isActionLoading = true,
                    operationState = UiState.Loading,
                    error = null,
                    userMessage = null
                )
            }

            val createResult = createSemesterUseCase(newSemester)
            if (createResult.isFailure) {
                val msg = createResult.exceptionOrNull()?.message ?: "Error al aperturar el nuevo semestre."
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        operationState = UiState.Error(msg),
                        error = msg
                    )
                }
                return@launch
            }

            if (!sourceSemesterId.isNullOrBlank()) {
                val cloneResult = cloneSemesterOfferUseCase(
                    sourceSemesterId = sourceSemesterId,
                    targetSemesterId = newSemester.id
                )
                cloneResult.fold(
                    onSuccess = { clonedCourses ->
                        selectedSemesterStore.selectSemester(newSemester)
                        val msg = "Semestre '${newSemester.name}' aperturado con ${clonedCourses.size} curso(s) clonado(s)."
                        _uiState.update {
                            it.copy(
                                isActionLoading = false,
                                operationState = UiState.Success(msg),
                                userMessage = msg
                            )
                        }
                    },
                    onFailure = { error ->
                        val msg = "Semestre creado, pero no se pudo clonar la oferta: ${error.message}"
                        _uiState.update {
                            it.copy(
                                isActionLoading = false,
                                operationState = UiState.Error(msg),
                                error = msg
                            )
                        }
                    }
                )
            } else {
                selectedSemesterStore.selectSemester(newSemester)
                val msg = "Semestre '${newSemester.name}' aperturado exitosamente."
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        operationState = UiState.Success(msg),
                        userMessage = msg
                    )
                }
            }
        }
    }

    /**
     * Actualiza un semestre o realiza transiciones de su ciclo de vida (`PLANNING`, `ACTIVE`, `CLOSING_RECORDS`, `CLOSED`).
     */
    fun updateSemester(semester: Semester) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isActionLoading = true,
                    operationState = UiState.Loading,
                    error = null,
                    userMessage = null
                )
            }
            val result = updateSemesterUseCase(semester)
            result.fold(
                onSuccess = {
                    val msg = "Semestre '${semester.name}' actualizado a ${semester.status.name}."
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            operationState = UiState.Success(msg),
                            userMessage = msg
                        )
                    }
                },
                onFailure = { error ->
                    val msg = error.message ?: "Error al actualizar el semestre."
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            operationState = UiState.Error(msg),
                            error = msg
                        )
                    }
                }
            )
        }
    }

    /**
     * Cambia rápidamente el estado de ciclo de vida de un semestre.
     */
    fun transitionSemesterStatus(semester: Semester, newStatus: SemesterStatus) {
        updateSemester(semester.copy(status = newStatus))
    }

    /**
     * Resuelve una justificación pendiente vinculada al cierre de un semestre usando [ReviewJustificationUseCase].
     */
    fun reviewPendingJustification(justificationId: String, newStatus: JustificationStatus) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, userMessage = null) }
            val result = reviewJustificationUseCase(justificationId, newStatus)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            userMessage = "Justificación actualizada a ${newStatus.name}."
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

    /**
     * Elimina un semestre siempre que no esté activo ni tenga cursos asociados.
     */
    fun deleteSemester(semesterId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, userMessage = null) }
            val result = deleteSemesterUseCase(semesterId)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            userMessage = "Semestre eliminado exitosamente."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            error = error.message ?: "Error al eliminar el semestre."
                        )
                    }
                }
            )
        }
    }

    fun resetOperationState() {
        _uiState.update { it.copy(operationState = UiState.Idle) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, userMessage = null) }
    }

    companion object {
        /**
         * Calcula de forma pura las métricas operativas de cierre para un [semester] determinado.
         */
        fun calculateSemesterProgress(
            semester: Semester,
            courses: List<Course>,
            sessions: List<Session>,
            attendances: List<Attendance>,
            justifications: List<Justification>,
            currentTimeMillis: Long = System.currentTimeMillis()
        ): SemesterProgressSummary {
            val semesterCourses = courses.filter { it.semesterId == semester.id }
            val courseIds = semesterCourses.map { it.id }.toSet()
            val semesterSessions = sessions.filter {
                it.semesterId == semester.id || it.courseId in courseIds
            }
            val sessionIds = semesterSessions.map { it.id }.toSet()

            val completedSessions = semesterSessions.count { !it.isActive }
            val completionPercentage = when {
                semesterSessions.isNotEmpty() ->
                    ((completedSessions.toDouble() / semesterSessions.size.toDouble()) * 100.0)
                        .toInt()
                        .coerceIn(0, 100)
                semester.status == SemesterStatus.CLOSED -> 100
                else -> 0
            }

            val totalAttendanceRecords = attendances.count { it.sessionId in sessionIds }
            val pendingJustifications = justifications.count {
                it.status == JustificationStatus.PENDING && it.sessionId in sessionIds
            }

            val diffMillis = semester.effectiveRecordsCloseDate - currentTimeMillis
            val daysRemaining = TimeUnit.MILLISECONDS.toDays(diffMillis)

            return SemesterProgressSummary(
                semesterId = semester.id,
                totalCourses = semesterCourses.size,
                totalSessions = semesterSessions.size,
                completedSessions = completedSessions,
                totalAttendanceRecords = totalAttendanceRecords,
                completionPercentage = completionPercentage,
                daysRemainingToRecordsClose = daysRemaining,
                isRecordsOverdue = semester.isRecordsOverdue(currentTimeMillis),
                pendingJustificationsCount = pendingJustifications
            )
        }
    }
}
