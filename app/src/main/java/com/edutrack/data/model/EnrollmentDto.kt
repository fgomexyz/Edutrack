package com.edutrack.data.model

import com.google.firebase.firestore.PropertyName

data class EnrollmentDto(
    @get:PropertyName("id") @set:PropertyName("id") var id: String? = null,
    @get:PropertyName("studentId") @set:PropertyName("studentId") var studentId: String? = null,
    @get:PropertyName("courseId") @set:PropertyName("courseId") var courseId: String? = null,
    @get:PropertyName("semesterId") @set:PropertyName("semesterId") var semesterId: String? = null,
    @get:PropertyName("enrollmentDate") @set:PropertyName("enrollmentDate") var enrollmentDate: Long? = null,
    @get:PropertyName("status") @set:PropertyName("status") var status: String? = null
)
