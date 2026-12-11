package com.edutrack.data.repository

import com.edutrack.data.datasource.UserDataSource
import com.edutrack.data.mapper.toDomain
import com.edutrack.data.mapper.toDto
import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserInvitation
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.UserRepository
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val userDataSource: UserDataSource,
    private val firebaseFunctions: FirebaseFunctions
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

    override suspend fun createManagedUser(
        email: String,
        displayName: String,
        role: UserRole
    ): UserInvitation {
        val result = firebaseFunctions
            .getHttpsCallable("createManagedUser")
            .call(
                mapOf(
                    "email" to email,
                    "displayName" to displayName,
                    "role" to role.name
                )
            )
            .await()
        val response = result.data as? Map<*, *>
            ?: throw IllegalStateException("La respuesta de creación de usuario no es válida.")
        val userId = response["uid"] as? String
            ?: throw IllegalStateException("La función no devolvió el identificador del usuario.")
        val returnedEmail = response["email"] as? String
            ?: throw IllegalStateException("La función no devolvió el correo del usuario.")
        val returnedName = response["displayName"] as? String
            ?: throw IllegalStateException("La función no devolvió el nombre del usuario.")
        val returnedRole = (response["role"] as? String)?.let { roleName ->
            UserRole.entries.firstOrNull { it.name == roleName }
        } ?: throw IllegalStateException("La función devolvió un rol no reconocido.")
        val resetLink = response["passwordResetLink"] as? String
            ?: throw IllegalStateException("La función no devolvió el enlace para establecer la contraseña.")

        return UserInvitation(
            user = User(
                id = userId,
                name = returnedName,
                email = returnedEmail,
                role = returnedRole
            ),
            passwordResetLink = resetLink
        )
    }

    override suspend fun createUser(user: User) {
        userDataSource.createUser(user.toDto())
    }

    override suspend fun updateUser(user: User) {
        userDataSource.updateUser(user.toDto())
    }

    override suspend fun deleteUser(userId: String) {
        if (userId.startsWith("bench_")) {
            userDataSource.deleteUser(userId)
            return
        }
        firebaseFunctions
            .getHttpsCallable("deleteManagedUser")
            .call(mapOf("uid" to userId))
            .await()
    }

    override suspend fun createUsers(users: List<User>) {
        userDataSource.createUsers(users.map { it.toDto() })
    }

    override suspend fun deleteUsers(userIds: List<String>) {
        userDataSource.deleteUsers(userIds)
    }
}
