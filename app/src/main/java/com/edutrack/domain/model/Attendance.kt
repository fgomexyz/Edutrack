package com.edutrack.domain.model

data class Attendance(
    val id: String,
    val sessionId: String,
    val studentId: String,
    val timestamp: Long,
    val status: AttendanceStatus
)
