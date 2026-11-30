package com.edutrack.presentation.state

import com.edutrack.domain.model.Enrollment

/**
 * Estado observable para matrículas estudiantiles filtradas por el semestre seleccionado.
 */
data class EnrollmentUiState(
    val enrollments: List<Enrollment> = emptyList(),
    val selectedSemesterId: String? = null,
    val isHistoricalReadOnly: Boolean = false,
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val error: String? = null,
    val userMessage: String? = null
)
