package com.edutrack.domain.repository

import com.edutrack.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<User?>
    suspend fun signInWithEmail(email: String, password: String): Result<User>
    suspend fun signOut()
    suspend fun deleteAccount()
    suspend fun sendPasswordResetEmail(email: String)
    suspend fun createAccount(email: String, password: String, displayName: String): Result<String>
}
