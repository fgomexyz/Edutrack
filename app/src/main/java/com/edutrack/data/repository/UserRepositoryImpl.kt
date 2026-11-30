package com.edutrack.data.repository

import com.edutrack.data.datasource.UserDataSource
import com.edutrack.data.mapper.toDomain
import com.edutrack.data.mapper.toDto
import com.edutrack.domain.model.User
import com.edutrack.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val userDataSource: UserDataSource
) : UserRepository {

    override fun getUsers(): Flow<List<User>> {
        return userDataSource.getUsers().map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override suspend fun getUserById(userId: String): User? {
        return userDataSource.getUserById(userId)?.toDomain()
    }

    override suspend fun getUserByEmail(email: String): User? {
        return userDataSource.getUserByEmail(email)?.toDomain()
    }

    override suspend fun createUser(user: User) {
        userDataSource.createUser(user.toDto())
    }

    override suspend fun updateUser(user: User) {
        userDataSource.updateUser(user.toDto())
    }

    override suspend fun deleteUser(userId: String) {
        userDataSource.deleteUser(userId)
    }

    override suspend fun createUsers(users: List<User>) {
        userDataSource.createUsers(users.map { it.toDto() })
    }

    override suspend fun deleteUsers(userIds: List<String>) {
        userDataSource.deleteUsers(userIds)
    }
}
