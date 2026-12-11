package com.edutrack.data.datasource

import android.util.Log
import com.edutrack.data.model.SessionDto
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection("sessions")

    private fun DocumentSnapshot.toSessionDto(): SessionDto? {
        if (!exists()) return null
        return SessionDto(
            id = getStringCompat("id") ?: id,
            courseId = getStringCompat("courseId") ?: "",
            professorId = getStringCompat("professorId") ?: "",
            semesterId = getStringCompat("semesterId") ?: "",
            date = getLongCompat("date") ?: 0L,
            startTime = getLongCompat("startTime") ?: 0L,
            endTime = getLongCompat("endTime") ?: 0L,
            durationMinutes = getIntCompat("durationMinutes") ?: 0,
            qrCode = getStringCompat("qrCode") ?: "",
            isActive = getBooleanCompat("isActive", "active") ?: false,
            latitude = getDoubleCompat("latitude"),
            longitude = getDoubleCompat("longitude"),
            radiusMeters = getIntCompat("radiusMeters") ?: 50
        )
    }

    fun getSessions(): Flow<List<SessionDto>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("SessionDataSource", "Error listening to sessions", error)
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val sessions = snapshot.mapDocumentsSafely("SessionDataSource") { it.toSessionDto() }
                trySend(sessions)
            }
        }
        awaitClose { listener.remove() }
    }

    fun getSessionsByCourse(courseId: String): Flow<List<SessionDto>> = callbackFlow {
        val listener = collection.whereEqualTo("courseId", courseId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("SessionDataSource", "Error listening to course sessions", error)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val sessions = snapshot.mapDocumentsSafely("SessionDataSource") { it.toSessionDto() }
                    trySend(sessions)
                }
            }
        awaitClose { listener.remove() }
    }

    fun getSessionsByProfessor(professorId: String): Flow<List<SessionDto>> = callbackFlow {
        val listener = collection.whereEqualTo("professorId", professorId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("SessionDataSource", "Error listening to professor sessions", error)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val sessions = snapshot.mapDocumentsSafely("SessionDataSource") { it.toSessionDto() }
                    trySend(sessions)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun getSessionByQrCode(qrCode: String): SessionDto? {
        val trimmedQr = qrCode.trim()
        if (trimmedQr.isEmpty()) return null
        val snapshot = collection
            .whereEqualTo("qrCode", trimmedQr)
            .limit(1)
            .getServerFirst("No se pudo conectar con el servidor para verificar el código QR.")
        return snapshot.documents.firstOrNull()?.toSessionDto()
    }

    suspend fun getActiveSession(courseId: String): SessionDto? {
        return try {
            val snapshot = collection
                .whereEqualTo("courseId", courseId)
                .whereEqualTo("isActive", true)
                .limit(1)
                .get()
                .await()
            snapshot.documents.firstOrNull()?.toSessionDto()
        } catch (e: Exception) {
            Log.e("SessionDataSource", "Error getting active session for $courseId", e)
            null
        }
    }

    suspend fun createSession(session: SessionDto) {
        collection.requireDocument(session.id).set(session).await()
    }

    suspend fun updateSession(session: SessionDto) {
        collection.requireDocument(session.id).set(session).await()
    }

    suspend fun deleteSession(sessionId: String) {
        collection.document(sessionId).delete().await()
    }

    suspend fun createSessions(sessions: List<SessionDto>) {
        collection.writeInBatches(sessions) { set(collection.requireDocument(it.id), it) }
    }

    suspend fun deleteSessions(sessionIds: List<String>) {
        collection.writeInBatches(sessionIds) { delete(collection.requireDocument(it)) }
    }
}
