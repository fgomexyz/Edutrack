package com.edutrack.data.datasource

import android.util.Log
import com.edutrack.data.model.AttendanceDto
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AttendanceDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection("attendance")

    private fun DocumentSnapshot.toAttendanceDto(): AttendanceDto? {
        if (!exists()) return null
        return AttendanceDto(
            id = getStringCompat("id") ?: id,
            sessionId = getStringCompat("sessionId") ?: "",
            studentId = getStringCompat("studentId") ?: "",
            timestamp = getLongCompat("timestamp") ?: 0L,
            status = getStringCompat("status") ?: "ABSENT"
        )
    }

    fun getAllAttendance(): Flow<List<AttendanceDto>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("AttendanceDataSource", "Error listening to attendance", error)
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val attendances = snapshot.mapDocumentsSafely("AttendanceDataSource") { it.toAttendanceDto() }
                trySend(attendances)
            }
        }
        awaitClose { listener.remove() }
    }

    fun getAttendanceByStudent(studentId: String): Flow<List<AttendanceDto>> = callbackFlow {
        val listener = collection.whereEqualTo("studentId", studentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("AttendanceDataSource", "Error listening to student attendance", error)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val attendances = snapshot.mapDocumentsSafely("AttendanceDataSource") { it.toAttendanceDto() }
                    trySend(attendances)
                }
            }
        awaitClose { listener.remove() }
    }

    fun getAttendanceBySession(sessionId: String): Flow<List<AttendanceDto>> = callbackFlow {
        val listener = collection.whereEqualTo("sessionId", sessionId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("AttendanceDataSource", "Error listening to session attendance", error)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val attendances = snapshot.mapDocumentsSafely("AttendanceDataSource") { it.toAttendanceDto() }
                    trySend(attendances)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun getAttendanceByStudentAndSession(studentId: String, sessionId: String): AttendanceDto? {
        return try {
            val snapshot = collection
                .whereEqualTo("studentId", studentId)
                .whereEqualTo("sessionId", sessionId)
                .limit(1)
                .get()
                .await()
            snapshot.documents.firstOrNull()?.toAttendanceDto()
        } catch (e: Exception) {
            Log.e("AttendanceDataSource", "Error getting attendance for $studentId / $sessionId", e)
            null
        }
    }

    suspend fun registerAttendance(attendance: AttendanceDto) {
        collection.requireDocument(attendance.id).set(attendance).await()
    }

    suspend fun updateAttendanceStatus(attendanceId: String, status: String) {
        collection.document(attendanceId).update("status", status).await()
    }

    suspend fun deleteAttendance(attendanceId: String) {
        collection.document(attendanceId).delete().await()
    }

    suspend fun createAttendances(attendances: List<AttendanceDto>) {
        collection.writeInBatches(attendances) { set(collection.requireDocument(it.id), it) }
    }

    suspend fun deleteAttendances(attendanceIds: List<String>) {
        collection.writeInBatches(attendanceIds) { delete(collection.requireDocument(it)) }
    }
}
