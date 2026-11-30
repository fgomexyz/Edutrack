package com.edutrack.data.datasource

import android.util.Log
import com.edutrack.data.model.ProfessorDto
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfessorDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection("professors")

    private fun DocumentSnapshot.toProfessorDto(): ProfessorDto? {
        if (!exists()) return null
        return ProfessorDto(
            id = getStringCompat("id") ?: id,
            userId = getStringCompat("userId") ?: "",
            employeeCode = getStringCompat("employeeCode") ?: ""
        )
    }

    fun getProfessors(): Flow<List<ProfessorDto>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("ProfessorDataSource", "Error listening to professors", error)
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val professors = snapshot.mapDocumentsSafely("ProfessorDataSource") { it.toProfessorDto() }
                trySend(professors)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun getProfessorById(professorId: String): ProfessorDto? {
        return try {
            collection.document(professorId).get().await().toProfessorDto()
        } catch (e: Exception) {
            Log.e("ProfessorDataSource", "Error getting professor $professorId", e)
            null
        }
    }

    suspend fun getProfessorByUserId(userId: String): ProfessorDto? {
        return try {
            val snapshot = collection.whereEqualTo("userId", userId).limit(1).get().await()
            snapshot.documents.firstOrNull()?.toProfessorDto()
        } catch (e: Exception) {
            Log.e("ProfessorDataSource", "Error getting professor by userId $userId", e)
            null
        }
    }

    suspend fun createProfessor(professor: ProfessorDto) {
        collection.requireDocument(professor.id).set(professor).await()
    }

    suspend fun updateProfessor(professor: ProfessorDto) {
        collection.requireDocument(professor.id).set(professor).await()
    }

    suspend fun deleteProfessor(professorId: String) {
        collection.document(professorId).delete().await()
    }

    suspend fun createProfessors(professors: List<ProfessorDto>) {
        collection.writeInBatches(professors) { set(collection.requireDocument(it.id), it) }
    }

    suspend fun deleteProfessors(professorIds: List<String>) {
        collection.writeInBatches(professorIds) { delete(collection.requireDocument(it)) }
    }
}
