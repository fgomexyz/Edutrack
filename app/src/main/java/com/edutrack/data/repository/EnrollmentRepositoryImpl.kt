package com.edutrack.data.repository

import com.edutrack.data.datasource.EnrollmentDataSource
import com.edutrack.data.mapper.toDomain
import com.edutrack.data.mapper.toDto
import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.repository.EnrollmentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EnrollmentRepositoryImpl @Inject constructor(
    private val enrollmentDataSource: EnrollmentDataSource
) : EnrollmentRepository {

    override fun getEnrollments(): Flow<List<Enrollment>> {
        return enrollmentDataSource.getEnrollments().map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override fun getEnrollmentsByStudent(studentId: String): Flow<List<Enrollment>> {
        return enrollmentDataSource.getEnrollmentsByStudent(studentId).map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override suspend fun getEnrollmentsByStudentOnce(studentId: String): List<Enrollment> {
        return enrollmentDataSource.getEnrollmentsByStudentOnce(studentId).map { it.toDomain() }
    }

    override fun getEnrollmentsByCourse(courseId: String): Flow<List<Enrollment>> {
        return enrollmentDataSource.getEnrollmentsByCourse(courseId).map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override suspend fun createEnrollment(enrollment: Enrollment) {
        enrollmentDataSource.createEnrollment(enrollment.toDto())
    }

    override suspend fun updateEnrollment(enrollment: Enrollment) {
        enrollmentDataSource.updateEnrollment(enrollment.toDto())
    }

    override suspend fun deleteEnrollment(enrollmentId: String) {
        enrollmentDataSource.deleteEnrollment(enrollmentId)
    }

    override suspend fun createEnrollments(enrollments: List<Enrollment>) {
        enrollmentDataSource.createEnrollments(enrollments.map { it.toDto() })
    }

    override suspend fun deleteEnrollments(enrollmentIds: List<String>) {
        enrollmentDataSource.deleteEnrollments(enrollmentIds)
    }
}
