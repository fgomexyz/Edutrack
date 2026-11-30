package com.edutrack.presentation.state

import com.edutrack.domain.model.Course

/**
 * Estado observable para la gestión de cursos filtrados por el semestre seleccionado.
 */
data class CourseUiState(
    val courses: List<Course> = emptyList(),
    val allCoursesCount: Int = 0,
    val showAllSemesters: Boolean = false,
    val selectedCourse: Course? = null,
    val selectedSemesterId: String? = null,
    val isHistoricalReadOnly: Boolean = false,
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val error: String? = null,
    val userMessage: String? = null
)
