package com.edutrack.data.repository

import com.edutrack.data.datasource.CourseDataSource
import com.edutrack.data.mapper.toDomain
import com.edutrack.data.mapper.toDto
import com.edutrack.domain.model.Course
import com.edutrack.domain.repository.CourseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CourseRepositoryImpl @Inject constructor(
    private val courseDataSource: CourseDataSource
) : CourseRepository {

    override fun getCourses(): Flow<List<Course>> {
        return courseDataSource.getCourses().map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override suspend fun getCourseById(courseId: String): Course? {
        return courseDataSource.getCourseById(courseId)?.toDomain()
    }

    override fun getCoursesByProfessor(professorId: String): Flow<List<Course>> {
        return courseDataSource.getCoursesByProfessor(professorId).map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override suspend fun createCourse(course: Course) {
        courseDataSource.createCourse(course.toDto())
    }

    override suspend fun updateCourse(course: Course) {
        courseDataSource.updateCourse(course.toDto())
    }

    override suspend fun deleteCourse(courseId: String) {
        courseDataSource.deleteCourse(courseId)
    }

    override suspend fun createCourses(courses: List<Course>) {
        courseDataSource.createCourses(courses.map { it.toDto() })
    }

    override suspend fun deleteCourses(courseIds: List<String>) {
        courseDataSource.deleteCourses(courseIds)
    }
}
