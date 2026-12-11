package com.edutrack.presentation.state

import com.edutrack.domain.model.Coordinates
import com.edutrack.domain.model.Session

/**
 * Estado observable para sesiones de clase filtradas por el semestre seleccionado.
 */
data class SessionUiState(
    val sessions: List<Session> = emptyList(),
    val activeSession: Session? = null,
    val newlyCreatedSession: Session? = null,
    val selectedSemesterId: String? = null,
    val isHistoricalReadOnly: Boolean = false,
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val currentLocation: Coordinates? = null,
    val isLocating: Boolean = false,
    val locationError: String? = null,
    val error: String? = null,
    val userMessage: String? = null
)
