package com.edutrack.domain.repository

import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<User?>
    suspend fun signInWithEmail(email: String, password: String): Result<User>
    suspend fun signOut()
    suspend fun setUserRole(userId: String, role: UserRole)
    suspend fun sendPasswordResetEmail(email: String)
    suspend fun createAccount(email: String, password: String, displayName: String, role: UserRole): Result<String>
}
