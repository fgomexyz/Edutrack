package com.edutrack.domain.model

data class UserInvitation(
    val user: User,
    val passwordResetLink: String
)
