package com.edutrack.data.datasource

import android.util.Log
import com.edutrack.data.model.EnrollmentDto
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EnrollmentDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection("enrollments")

    private fun DocumentSnapshot.toEnrollmentDto(): EnrollmentDto? {
        if (!exists()) return null
        return EnrollmentDto(
            id = getStringCompat("id") ?: id,
            studentId = getStringCompat("studentId") ?: "",
            courseId = getStringCompat("courseId") ?: "",
            semesterId = getStringCompat("semesterId") ?: "",
            enrollmentDate = getLongCompat("enrollmentDate") ?: 0L,
            status = getStringCompat("status") ?: "ACTIVE"
        )
    }

    fun getEnrollments(): Flow<List<EnrollmentDto>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("EnrollmentDataSource", "Error listening to enrollments", error)
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val enrollments = snapshot.mapDocumentsSafely("EnrollmentDataSource") { it.toEnrollmentDto() }
                trySend(enrollments)
            }
        }
        awaitClose { listener.remove() }
    }

    fun getEnrollmentsByStudent(studentId: String): Flow<List<EnrollmentDto>> = callbackFlow {
        val listener = collection.whereEqualTo("studentId", studentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("EnrollmentDataSource", "Error listening to student enrollments", error)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val enrollments = snapshot.mapDocumentsSafely("EnrollmentDataSource") { it.toEnrollmentDto() }
                    trySend(enrollments)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun getEnrollmentsByStudentOnce(studentId: String): List<EnrollmentDto> {
        val snapshot = collection
            .whereEqualTo("studentId", studentId)
            .getServerFirst("No se pudo conectar con el servidor para verificar tu matrícula.")
        return snapshot.mapDocumentsSafely("EnrollmentDataSource") { it.toEnrollmentDto() }
    }

    fun getEnrollmentsByCourse(courseId: String): Flow<List<EnrollmentDto>> = callbackFlow {
        val listener = collection.whereEqualTo("courseId", courseId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("EnrollmentDataSource", "Error listening to course enrollments", error)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val enrollments = snapshot.mapDocumentsSafely("EnrollmentDataSource") { it.toEnrollmentDto() }
                    trySend(enrollments)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun createEnrollment(enrollment: EnrollmentDto) {
        collection.requireDocument(enrollment.id).set(enrollment).await()
    }

    suspend fun updateEnrollment(enrollment: EnrollmentDto) {
        collection.requireDocument(enrollment.id).set(enrollment).await()
    }

    suspend fun deleteEnrollment(enrollmentId: String) {
        collection.document(enrollmentId).delete().await()
    }

    suspend fun createEnrollments(enrollments: List<EnrollmentDto>) {
        collection.writeInBatches(enrollments) { set(collection.requireDocument(it.id), it) }
    }

    suspend fun deleteEnrollments(enrollmentIds: List<String>) {
        collection.writeInBatches(enrollmentIds) { delete(collection.requireDocument(it)) }
    }
}
