package com.edutrack.domain.model

data class Session(
    val id: String,
    val courseId: String,
    val professorId: String,
    val semesterId: String,
    val date: Long,
    val startTime: Long,
    val endTime: Long,
    val durationMinutes: Int,
    val qrCode: String,
    val isActive: Boolean,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Int? = 50
)
