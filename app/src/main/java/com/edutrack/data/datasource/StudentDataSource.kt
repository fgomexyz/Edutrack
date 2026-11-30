package com.edutrack.data.datasource

import android.util.Log
import com.edutrack.data.model.StudentDto
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StudentDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection("students")

    private fun DocumentSnapshot.toStudentDto(): StudentDto? {
        if (!exists()) return null
        return StudentDto(
            id = getStringCompat("id") ?: id,
            userId = getStringCompat("userId") ?: "",
            studentCode = getStringCompat("studentCode") ?: ""
        )
    }

    fun getStudents(): Flow<List<StudentDto>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("StudentDataSource", "Error listening to students", error)
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val students = snapshot.mapDocumentsSafely("StudentDataSource") { it.toStudentDto() }
                trySend(students)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun getStudentById(studentId: String): StudentDto? {
        return try {
            collection.document(studentId).get().await().toStudentDto()
        } catch (e: Exception) {
            Log.e("StudentDataSource", "Error getting student $studentId", e)
            null
        }
    }

    suspend fun getStudentByUserId(userId: String): StudentDto? {
        return try {
            val snapshot = collection.whereEqualTo("userId", userId).limit(1).get().await()
            snapshot.documents.firstOrNull()?.toStudentDto()
        } catch (e: Exception) {
            Log.e("StudentDataSource", "Error getting student by userId $userId", e)
            null
        }
    }

    suspend fun createStudent(student: StudentDto) {
        collection.document(student.id.orEmpty()).set(student).await()
    }

    suspend fun updateStudent(student: StudentDto) {
        collection.document(student.id.orEmpty()).set(student).await()
    }

    suspend fun deleteStudent(studentId: String) {
        collection.document(studentId).delete().await()
    }
}
