package com.edutrack.domain.model

data class Enrollment(
    val id: String,
    val studentId: String,
    val courseId: String,
    val semesterId: String,
    val enrollmentDate: Long,
    val status: EnrollmentStatus
)
