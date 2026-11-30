package com.edutrack.presentation.state

import com.edutrack.domain.model.User

data class UserUiState(
    val users: List<User> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)
