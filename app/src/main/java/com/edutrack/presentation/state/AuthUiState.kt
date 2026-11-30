package com.edutrack.presentation.state

import com.edutrack.domain.model.User

data class AuthUiState(
    val currentUser: User? = null,
    val isLoading: Boolean = false,
    val isAuthenticating: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)
