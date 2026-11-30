package com.edutrack.data.datasource

import android.util.Log
import com.edutrack.data.model.CourseDto
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CourseDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection("courses")

    private fun DocumentSnapshot.toCourseDto(): CourseDto? {
        if (!exists()) return null
        return CourseDto(
            id = getStringCompat("id") ?: id,
            code = getStringCompat("code", "courseCode") ?: "",
            name = getStringCompat("name", "courseName", "title") ?: "",
            credits = getIntCompat("credits") ?: 0,
            professorId = getStringCompat("professorId", "teacherId", "instructorId") ?: "",
            semesterId = getStringCompat("semesterId", "semester", "periodId", "termId") ?: "",
            schedule = getStringCompat("schedule", "room") ?: ""
        )
    }

    fun getCourses(): Flow<List<CourseDto>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("CourseDataSource", "Error listening to courses", error)
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val courses = snapshot.mapDocumentsSafely("CourseDataSource") { it.toCourseDto() }
                trySend(courses)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun getCourseById(courseId: String): CourseDto? {
        return try {
            collection.document(courseId).get().await().toCourseDto()
        } catch (e: Exception) {
            Log.e("CourseDataSource", "Error getting course $courseId", e)
            null
        }
    }

    fun getCoursesByProfessor(professorId: String): Flow<List<CourseDto>> = callbackFlow {
        val listener = collection.whereEqualTo("professorId", professorId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("CourseDataSource", "Error listening to professor courses", error)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val courses = snapshot.mapDocumentsSafely("CourseDataSource") { it.toCourseDto() }
                    trySend(courses)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun createCourse(course: CourseDto) {
        collection.requireDocument(course.id).set(course).await()
    }

    suspend fun updateCourse(course: CourseDto) {
        collection.requireDocument(course.id).set(course).await()
    }

    suspend fun deleteCourse(courseId: String) {
        collection.document(courseId).delete().await()
    }

    suspend fun createCourses(courses: List<CourseDto>) {
        collection.writeInBatches(courses) { set(collection.requireDocument(it.id), it) }
    }

    suspend fun deleteCourses(courseIds: List<String>) {
        collection.writeInBatches(courseIds) { delete(collection.requireDocument(it)) }
    }
}
