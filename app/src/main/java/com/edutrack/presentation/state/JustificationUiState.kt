package com.edutrack.presentation.state

import com.edutrack.domain.model.Justification

data class JustificationUiState(
    val justifications: List<Justification> = emptyList(),
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)
