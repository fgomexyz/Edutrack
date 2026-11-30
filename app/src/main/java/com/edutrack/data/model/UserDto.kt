package com.edutrack.data.model

import com.google.firebase.firestore.PropertyName

data class UserDto(
    @get:PropertyName("id") @set:PropertyName("id") var id: String? = null,
    @get:PropertyName("name") @set:PropertyName("name") var name: String? = null,
    @get:PropertyName("email") @set:PropertyName("email") var email: String? = null,
    @get:PropertyName("role") @set:PropertyName("role") var role: String? = null,
    @get:PropertyName("profilePictureUrl") @set:PropertyName("profilePictureUrl") var profilePictureUrl: String? = null
)
