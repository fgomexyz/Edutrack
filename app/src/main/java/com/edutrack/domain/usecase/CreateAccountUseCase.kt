package com.edutrack.domain.usecase

import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.AuthRepository
import com.edutrack.domain.repository.UserRepository
import java.util.regex.Pattern
import javax.inject.Inject

class CreateAccountUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) {
    private val emailPattern = Pattern.compile(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    suspend operator fun invoke(
        email: String,
        password: String,
        displayName: String
    ): Result<User> {
        val trimmedEmail = email.trim().lowercase()
        val trimmedName = displayName.trim()

        if (trimmedEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("El correo electrónico no puede estar vacío."))
        }
        if (!emailPattern.matcher(trimmedEmail).matches()) {
            return Result.failure(IllegalArgumentException("El formato del correo electrónico no es válido."))
        }
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("La contraseña no puede estar vacía."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("La contraseña debe tener al menos 6 caracteres."))
        }
        if (trimmedName.isBlank()) {
            return Result.failure(IllegalArgumentException("El nombre no puede estar vacío."))
        }

        val role = UserRole.STUDENT
        val authResult = authRepository.createAccount(trimmedEmail, password, trimmedName)
        return authResult.fold(
            onSuccess = { userId ->
                try {
                    val newUser = User(
                        id = userId,
                        name = trimmedName,
                        email = trimmedEmail,
                        role = role,
                        profilePictureUrl = null
                    )
                    userRepository.createUser(newUser)
                    Result.success(newUser)
                } catch (e: Exception) {
                    val rollbackError = runCatching { authRepository.deleteAccount() }.exceptionOrNull()
                    val message = if (rollbackError == null) {
                        "No se pudo completar el registro. Inténtalo de nuevo."
                    } else {
                        "No se pudo completar el registro y tampoco revertir la cuenta. Contacta con soporte."
                    }
                    Result.failure(Exception(message, e))
                }
            },
            onFailure = { error ->
                Result.failure(error)
            }
        )
    }
}
