package com.edutrack.data.model

import com.google.firebase.firestore.PropertyName

data class SessionDto(
    @get:PropertyName("id") @set:PropertyName("id") var id: String? = null,
    @get:PropertyName("courseId") @set:PropertyName("courseId") var courseId: String? = null,
    @get:PropertyName("professorId") @set:PropertyName("professorId") var professorId: String? = null,
    @get:PropertyName("semesterId") @set:PropertyName("semesterId") var semesterId: String? = null,
    @get:PropertyName("date") @set:PropertyName("date") var date: Long? = null,
    @get:PropertyName("startTime") @set:PropertyName("startTime") var startTime: Long? = null,
    @get:PropertyName("endTime") @set:PropertyName("endTime") var endTime: Long? = null,
    @get:PropertyName("durationMinutes") @set:PropertyName("durationMinutes") var durationMinutes: Int? = null,
    @get:PropertyName("qrCode") @set:PropertyName("qrCode") var qrCode: String? = null,
    @get:PropertyName("isActive") @set:PropertyName("isActive") var isActive: Boolean? = null,
    @get:PropertyName("latitude") @set:PropertyName("latitude") var latitude: Double? = null,
    @get:PropertyName("longitude") @set:PropertyName("longitude") var longitude: Double? = null,
    @get:PropertyName("radiusMeters") @set:PropertyName("radiusMeters") var radiusMeters: Int? = 50
)
