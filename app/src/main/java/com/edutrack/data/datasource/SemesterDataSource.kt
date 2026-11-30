package com.edutrack.data.datasource

import android.util.Log
import com.edutrack.data.model.SemesterDto
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SemesterDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection("semesters")

    private fun DocumentSnapshot.toSemesterDto(): SemesterDto? {
        if (!exists()) return null
        val resolvedStatus = getStringCompat("status")
            ?: if (getBooleanCompat("isActive", "active") == true) "ACTIVE" else "PLANNING"
        return SemesterDto(
            id = getStringCompat("id") ?: id,
            name = getStringCompat("name", "title") ?: "",
            startDate = getLongCompat("startDate") ?: 0L,
            endDate = getLongCompat("endDate") ?: 0L,
            recordsCloseDate = getLongCompat("recordsCloseDate"),
            status = resolvedStatus
        )
    }

    fun getSemesters(): Flow<List<SemesterDto>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("SemesterDataSource", "Error listening to semesters", error)
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val semesters = snapshot.mapDocumentsSafely("SemesterDataSource") { it.toSemesterDto() }
                trySend(semesters)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun getSemesterById(semesterId: String): SemesterDto? {
        return try {
            collection.document(semesterId).get().await().toSemesterDto()
        } catch (e: Exception) {
            Log.e("SemesterDataSource", "Error getting semester $semesterId", e)
            null
        }
    }

    suspend fun getCurrentSemester(): SemesterDto? {
        return try {
            val snapshot = collection.get().await()
            val semesters = snapshot.mapDocumentsSafely("SemesterDataSource") { it.toSemesterDto() }
            semesters.firstOrNull { it.status.equals("ACTIVE", ignoreCase = true) }
        } catch (e: Exception) {
            Log.e("SemesterDataSource", "Error getting current semester", e)
            null
        }
    }

    suspend fun createSemester(semester: SemesterDto) {
        collection.requireDocument(semester.id).set(semester).await()
    }

    suspend fun updateSemester(semester: SemesterDto) {
        collection.requireDocument(semester.id).set(semester).await()
    }

    suspend fun deleteSemester(semesterId: String) {
        collection.document(semesterId).delete().await()
    }

    suspend fun createSemesters(semesters: List<SemesterDto>) {
        collection.writeInBatches(semesters) { set(collection.requireDocument(it.id), it) }
    }

    suspend fun deleteSemesters(semesterIds: List<String>) {
        collection.writeInBatches(semesterIds) { delete(collection.requireDocument(it)) }
    }
}
