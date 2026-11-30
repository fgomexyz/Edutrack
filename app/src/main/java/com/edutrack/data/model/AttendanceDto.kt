package com.edutrack.data.model

import com.google.firebase.firestore.PropertyName

data class AttendanceDto(
    @get:PropertyName("id") @set:PropertyName("id") var id: String? = null,
    @get:PropertyName("sessionId") @set:PropertyName("sessionId") var sessionId: String? = null,
    @get:PropertyName("studentId") @set:PropertyName("studentId") var studentId: String? = null,
    @get:PropertyName("timestamp") @set:PropertyName("timestamp") var timestamp: Long? = null,
    @get:PropertyName("status") @set:PropertyName("status") var status: String? = null
)
