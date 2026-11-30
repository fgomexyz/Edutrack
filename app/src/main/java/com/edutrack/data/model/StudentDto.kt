package com.edutrack.data.model

import com.google.firebase.firestore.PropertyName

data class StudentDto(
    @get:PropertyName("id") @set:PropertyName("id") var id: String? = null,
    @get:PropertyName("userId") @set:PropertyName("userId") var userId: String? = null,
    @get:PropertyName("studentCode") @set:PropertyName("studentCode") var studentCode: String? = null
)
