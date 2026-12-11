package com.edutrack.domain.repository

import com.edutrack.domain.model.Enrollment
import kotlinx.coroutines.flow.Flow

interface EnrollmentRepository {
    fun getEnrollments(): Flow<List<Enrollment>>
    fun getEnrollmentsByStudent(studentId: String): Flow<List<Enrollment>>
    suspend fun getEnrollmentsByStudentOnce(studentId: String): List<Enrollment>
    fun getEnrollmentsByCourse(courseId: String): Flow<List<Enrollment>>
    suspend fun createEnrollment(enrollment: Enrollment)
    suspend fun updateEnrollment(enrollment: Enrollment)
    suspend fun deleteEnrollment(enrollmentId: String)

    suspend fun createEnrollments(enrollments: List<Enrollment>)

    suspend fun deleteEnrollments(enrollmentIds: List<String>)
}
