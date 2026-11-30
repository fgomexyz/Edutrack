package com.edutrack.domain.repository

import com.edutrack.domain.model.User
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    fun getUsers(): Flow<List<User>>
    suspend fun getUserById(userId: String): User?
    suspend fun getUserByEmail(email: String): User?
    suspend fun createUser(user: User)
    suspend fun updateUser(user: User)
    suspend fun deleteUser(userId: String)

    suspend fun createUsers(users: List<User>)

    suspend fun deleteUsers(userIds: List<String>)
}
