package com.edutrack.domain.usecase

import com.edutrack.domain.model.User
import com.edutrack.domain.repository.AuthRepository
import java.util.regex.Pattern
import javax.inject.Inject

class SignInWithEmailUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    private val emailPattern = Pattern.compile(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    suspend operator fun invoke(email: String, password: String): Result<User> {
        val trimmedEmail = email.trim().lowercase()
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

        return authRepository.signInWithEmail(trimmedEmail, password)
    }
}
