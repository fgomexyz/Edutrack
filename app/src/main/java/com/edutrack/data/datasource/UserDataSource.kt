package com.edutrack.data.datasource

import android.util.Log
import com.edutrack.data.model.UserDto
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val collection = firestore.collection("users")

    private fun DocumentSnapshot.toUserDto(): UserDto? {
        if (!exists()) return null
        return UserDto(
            id = getStringCompat("id") ?: id,
            name = getStringCompat("name", "displayName", "fullName") ?: "",
            email = getStringCompat("email") ?: "",
            role = getStringCompat("role") ?: "",
            profilePictureUrl = getStringCompat("profilePictureUrl", "photoUrl", "avatarUrl")
        )
    }

    fun getUsers(): Flow<List<UserDto>> = callbackFlow {
        val listener = collection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("UserDataSource", "Error listening to users", error)
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val users = snapshot.mapDocumentsSafely("UserDataSource") { it.toUserDto() }
                trySend(users)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun getUserById(userId: String): UserDto? {
        return try {
            collection.document(userId).get().await().toUserDto()
        } catch (e: Exception) {
            Log.e("UserDataSource", "Error getting user $userId", e)
            null
        }
    }

    fun getUserByIdFlow(userId: String): Flow<UserDto?> = callbackFlow {
        val listener = collection.document(userId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("UserDataSource", "Error listening to user $userId", error)
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.toUserDto())
        }
        awaitClose { listener.remove() }
    }

    suspend fun getUserByEmail(email: String): UserDto? {
        return try {
            val snapshot = collection.whereEqualTo("email", email).limit(1).get().await()
            snapshot.documents.firstOrNull()?.toUserDto()
        } catch (e: Exception) {
            Log.e("UserDataSource", "Error getting user by email $email", e)
            null
        }
    }

    suspend fun createUser(user: UserDto) {
        collection.requireDocument(user.id).set(user).await()
    }

    suspend fun updateUser(user: UserDto) {
        collection.requireDocument(user.id).set(user).await()
    }

    suspend fun deleteUser(userId: String) {
        collection.document(userId).delete().await()
    }

    suspend fun createUsers(users: List<UserDto>) {
        collection.writeInBatches(users) { set(collection.requireDocument(it.id), it) }
    }

    suspend fun deleteUsers(userIds: List<String>) {
        collection.writeInBatches(userIds) { delete(collection.requireDocument(it)) }
    }
}
