package com.edutrack.data.repository

import com.edutrack.data.datasource.FirebaseAuthDataSource
import com.edutrack.data.datasource.UserDataSource
import com.edutrack.data.mapper.toDomain
import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.AuthRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuthDataSource: FirebaseAuthDataSource,
    private val userDataSource: UserDataSource
) : AuthRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val currentUser: Flow<User?> = firebaseAuthDataSource.authState.flatMapLatest { firebaseUser ->
        if (firebaseUser == null) {
            flowOf(null)
        } else {
            userDataSource.getUsers().map { users ->
                users.find { it.id == firebaseUser.uid }?.toDomain()
            }
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<User> {
        return try {
            val firebaseUser = firebaseAuthDataSource.signInWithEmail(email, password)
            val userDto = userDataSource.getUserById(firebaseUser.uid)
                ?: throw IllegalStateException("Perfil de usuario no encontrado en la base de datos.")
            Result.success(userDto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signOut() {
        firebaseAuthDataSource.signOut()
    }

    override suspend fun setUserRole(userId: String, role: UserRole) {
        userDataSource.setUserRole(userId, role.name)
    }

    override suspend fun sendPasswordResetEmail(email: String) {
        firebaseAuthDataSource.sendPasswordResetEmail(email)
    }

    override suspend fun createAccount(
        email: String,
        password: String,
        displayName: String,
        role: UserRole
    ): Result<String> {
        return try {
            val firebaseUser = firebaseAuthDataSource.createAccount(email, password)
            firebaseAuthDataSource.updateProfile(displayName, null)
            Result.success(firebaseUser.uid)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
