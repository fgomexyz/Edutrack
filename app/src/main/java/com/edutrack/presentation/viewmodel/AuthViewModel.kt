package com.edutrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.AuthRepository
import com.edutrack.domain.usecase.CreateAccountUseCase
import com.edutrack.domain.usecase.SignInWithEmailUseCase
import com.edutrack.domain.usecase.SignOutUseCase
import com.edutrack.presentation.state.AuthUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val signInWithEmailUseCase: SignInWithEmailUseCase,
    private val createAccountUseCase: CreateAccountUseCase,
    private val signOutUseCase: SignOutUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState(isLoading = true))
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        observeCurrentUser()
    }

    private fun observeCurrentUser() {
        viewModelScope.launch {
            authRepository.currentUser
                .catch { exception ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = exception.message ?: "Error al escuchar estado de autenticación."
                        )
                    }
                }
                .collect { user ->
                    _uiState.update {
                        it.copy(
                            currentUser = user,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthenticating = true, error = null, successMessage = null) }
            val result = signInWithEmailUseCase(email, password)
            result.fold(
                onSuccess = { user ->
                    _uiState.update {
                        it.copy(
                            currentUser = user,
                            isAuthenticating = false,
                            successMessage = "Bienvenido, ${user.name}."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isAuthenticating = false,
                            error = error.message ?: "Error al iniciar sesión."
                        )
                    }
                }
            )
        }
    }

    fun createAccount(email: String, password: String, displayName: String, role: UserRole) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthenticating = true, error = null, successMessage = null) }
            val result = createAccountUseCase(email, password, displayName, role)
            result.fold(
                onSuccess = { user ->
                    _uiState.update {
                        it.copy(
                            currentUser = user,
                            isAuthenticating = false,
                            successMessage = "Cuenta creada exitosamente para ${user.name}."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isAuthenticating = false,
                            error = error.message ?: "Error al crear la cuenta."
                        )
                    }
                }
            )
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            if (email.isBlank()) {
                _uiState.update { it.copy(error = "Ingrese su correo para restablecer la contraseña.") }
                return@launch
            }
            _uiState.update { it.copy(isAuthenticating = true, error = null) }
            try {
                authRepository.sendPasswordResetEmail(email.trim())
                _uiState.update {
                    it.copy(
                        isAuthenticating = false,
                        successMessage = "Correo de recuperación enviado exitosamente a $email."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isAuthenticating = false,
                        error = e.message ?: "Error al enviar correo de recuperación."
                    )
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = signOutUseCase()
            result.fold(
                onSuccess = {
                    _uiState.update {
                        AuthUiState(
                            currentUser = null,
                            isLoading = false,
                            successMessage = "Sesión cerrada correctamente."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: "Error al cerrar sesión."
                        )
                    }
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }
}
