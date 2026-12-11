package com.edutrack.domain.usecase

import com.edutrack.domain.model.UserInvitation
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.UserRepository
import java.util.regex.Pattern
import javax.inject.Inject

class CreateManagedUserUseCase @Inject constructor(
    private val userRepository: UserRepository
) {
    private val emailPattern = Pattern.compile(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    suspend operator fun invoke(
        email: String,
        displayName: String,
        role: UserRole
    ): Result<UserInvitation> {
        val normalizedEmail = email.trim().lowercase()
        val normalizedName = displayName.trim()
        if (!emailPattern.matcher(normalizedEmail).matches()) {
            return Result.failure(IllegalArgumentException("Ingresa un correo electrónico válido."))
        }
        if (normalizedName.isBlank()) {
            return Result.failure(IllegalArgumentException("El nombre no puede estar vacío."))
        }
        if (role == UserRole.ADMIN) {
            return Result.failure(IllegalArgumentException("No se puede crear otra cuenta ADMIN desde este formulario."))
        }

        return try {
            Result.success(
                userRepository.createManagedUser(
                    email = normalizedEmail,
                    displayName = normalizedName,
                    role = role
                )
            )
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
}
