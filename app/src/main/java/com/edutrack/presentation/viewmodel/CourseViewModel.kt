package com.edutrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edutrack.domain.model.Course
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.usecase.CreateCourseUseCase
import com.edutrack.domain.usecase.DeleteCourseUseCase
import com.edutrack.domain.usecase.UpdateCourseUseCase
import com.edutrack.presentation.state.CourseUiState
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
 * ViewModel para la gestión y consulta de cursos.
 *
 * Filtra automáticamente la oferta académica según el semestre seleccionado en [SelectedSemesterStore]
 * (admitiendo coincidencia por `id`, por `name` o cursos legados sin `semesterId` en el período activo)
 * y expone `isHistoricalReadOnly` cuando dicho semestre está en estado [SemesterStatus.CLOSED].
 */
@HiltViewModel
class CourseViewModel @Inject constructor(
    private val courseRepository: CourseRepository,
    private val createCourseUseCase: CreateCourseUseCase,
    private val updateCourseUseCase: UpdateCourseUseCase,
    private val deleteCourseUseCase: DeleteCourseUseCase,
    private val selectedSemesterStore: SelectedSemesterStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(CourseUiState(isLoading = true))
    val uiState: StateFlow<CourseUiState> = _uiState.asStateFlow()

    private val showAllSemestersFilter = MutableStateFlow(false)
    private var loadJob: Job? = null

    init {
        loadCourses()
    }

    /**
     * Observa todos los cursos y los filtra reactivamente según el semestre seleccionado globalmente.
     */
    fun loadCourses() {
        observeFilteredCourses(
            sourceFlow = courseRepository.getCourses(),
            errorFallback = "Error al cargar la lista de cursos."
        )
    }

    /**
     * Observa los cursos de un profesor filtrados por el semestre seleccionado globalmente.
     */
    fun loadCoursesByProfessor(professorId: String) {
        observeFilteredCourses(
            sourceFlow = courseRepository.getCoursesByProfessor(professorId),
            errorFallback = "Error al cargar cursos del profesor."
        )
    }

    /**
     * Alterna entre mostrar únicamente los cursos del semestre seleccionado o todos los cursos registrados.
     */
    fun setShowAllSemesters(showAll: Boolean) {
        showAllSemestersFilter.value = showAll
    }

    private fun observeFilteredCourses(
        sourceFlow: Flow<List<Course>>,
        errorFallback: String
    ) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            combine(
                sourceFlow,
                selectedSemesterStore.currentSemester,
                showAllSemestersFilter
            ) { courseList, selectedSemester, showAll ->
                val filtered = if (selectedSemester != null && !showAll) {
                    courseList.filter { it.belongsToSemester(selectedSemester) }
                } else {
                    courseList
                }
                CourseFilterSnapshot(
                    filtered = filtered,
                    totalCount = courseList.size,
                    showAll = showAll,
                    semesterId = selectedSemester?.id,
                    isReadOnly = selectedSemester?.isReadOnly ?: false
                )
            }
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: errorFallback
                        )
                    }
                }
                .collect { snapshot ->
                    _uiState.update {
                        it.copy(
                            courses = snapshot.filtered,
                            allCoursesCount = snapshot.totalCount,
                            showAllSemesters = snapshot.showAll,
                            selectedSemesterId = snapshot.semesterId,
                            isHistoricalReadOnly = snapshot.isReadOnly,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    private fun Course.belongsToSemester(semester: Semester): Boolean {
        if (semesterId == semester.id) return true
        if (semesterId.equals(semester.name, ignoreCase = true)) return true
        return semesterId.isBlank() && semester.status == SemesterStatus.ACTIVE
    }

    private data class CourseFilterSnapshot(
        val filtered: List<Course>,
        val totalCount: Int,
        val showAll: Boolean,
        val semesterId: String?,
        val isReadOnly: Boolean
    )

    fun createCourse(course: Course) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, userMessage = null) }
            val result = createCourseUseCase(course)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            userMessage = "Curso '${course.name}' creado exitosamente."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            error = error.message ?: "Error al crear el curso."
                        )
                    }
                }
            )
        }
    }

    fun updateCourse(course: Course) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, userMessage = null) }
            val result = updateCourseUseCase(course)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            userMessage = "Curso '${course.name}' actualizado exitosamente."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            error = error.message ?: "Error al actualizar el curso."
                        )
                    }
                }
            )
        }
    }

    fun deleteCourse(courseId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, userMessage = null) }
            val result = deleteCourseUseCase(courseId)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            userMessage = "Curso eliminado correctamente."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            error = error.message ?: "Error al eliminar el curso."
                        )
                    }
                }
            )
        }
    }

    fun selectCourse(course: Course?) {
        _uiState.update { it.copy(selectedCourse = course) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, userMessage = null) }
    }
}
