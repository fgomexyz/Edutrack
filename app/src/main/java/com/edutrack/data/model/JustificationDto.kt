package com.edutrack.data.model

import com.google.firebase.firestore.PropertyName

data class JustificationDto(
    @get:PropertyName("id") @set:PropertyName("id") var id: String? = null,
    @get:PropertyName("attendanceId") @set:PropertyName("attendanceId") var attendanceId: String? = null,
    @get:PropertyName("studentId") @set:PropertyName("studentId") var studentId: String? = null,
    @get:PropertyName("sessionId") @set:PropertyName("sessionId") var sessionId: String? = null,
    @get:PropertyName("reason") @set:PropertyName("reason") var reason: String? = null,
    @get:PropertyName("date") @set:PropertyName("date") var date: Long? = null,
    @get:PropertyName("status") @set:PropertyName("status") var status: String? = null
)
