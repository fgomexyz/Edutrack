package com.edutrack.domain.repository

import com.edutrack.domain.model.Course
import kotlinx.coroutines.flow.Flow

interface CourseRepository {
    fun getCourses(): Flow<List<Course>>
    suspend fun getCourseById(courseId: String): Course?
    fun getCoursesByProfessor(professorId: String): Flow<List<Course>>
    suspend fun createCourse(course: Course)
    suspend fun updateCourse(course: Course)
    suspend fun deleteCourse(courseId: String)
}
