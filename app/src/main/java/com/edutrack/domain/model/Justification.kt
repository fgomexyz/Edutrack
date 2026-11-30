package com.edutrack.domain.model

data class Justification(
    val id: String,
    val attendanceId: String,
    val studentId: String,
    val sessionId: String,
    val reason: String,
    val date: Long,
    val status: JustificationStatus
)
