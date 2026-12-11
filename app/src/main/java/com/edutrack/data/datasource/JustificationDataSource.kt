package com.edutrack.data.datasource

import android.util.Log
import com.edutrack.data.model.JustificationDto
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JustificationDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection("justifications")

    private fun DocumentSnapshot.toJustificationDto(): JustificationDto? {
        if (!exists()) return null
        return JustificationDto(
            id = getStringCompat("id") ?: id,
            attendanceId = getStringCompat("attendanceId") ?: "",
            studentId = getStringCompat("studentId") ?: "",
            sessionId = getStringCompat("sessionId") ?: "",
            reason = getStringCompat("reason") ?: "",
            date = getLongCompat("date") ?: 0L,
            status = getStringCompat("status") ?: "PENDING"
        )
    }

    fun getJustifications(): Flow<List<JustificationDto>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("JustificationDataSource", "Error listening to justifications", error)
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val justifications = snapshot.mapDocumentsSafely("JustificationDataSource") { it.toJustificationDto() }
                trySend(justifications)
            }
        }
        awaitClose { listener.remove() }
    }

    fun getJustificationsByStudent(studentId: String): Flow<List<JustificationDto>> = callbackFlow {
        val listener = collection.whereEqualTo("studentId", studentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("JustificationDataSource", "Error listening to student justifications", error)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val justifications = snapshot.mapDocumentsSafely("JustificationDataSource") { it.toJustificationDto() }
                    trySend(justifications)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun createJustification(justification: JustificationDto) {
        collection.requireDocument(justification.id).set(justification).await()
    }

    suspend fun updateJustificationStatus(justificationId: String, status: String) {
        collection.requireDocument(justificationId).update("status", status).await()
    }

    suspend fun deleteJustification(justificationId: String) {
        collection.requireDocument(justificationId).delete().await()
    }

    suspend fun createJustifications(justifications: List<JustificationDto>) {
        collection.writeInBatches(justifications) { set(collection.requireDocument(it.id), it) }
    }

    suspend fun deleteJustifications(justificationIds: List<String>) {
        collection.writeInBatches(justificationIds) { delete(collection.requireDocument(it)) }
    }
}
