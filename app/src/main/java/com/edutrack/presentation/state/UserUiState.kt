package com.edutrack.presentation.state

import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserInvitation

data class UserUiState(
    val users: List<User> = emptyList(),
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val createdInvitation: UserInvitation? = null,
    val userMessage: String? = null,
    val error: String? = null
)
