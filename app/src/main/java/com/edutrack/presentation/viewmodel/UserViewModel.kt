package com.edutrack.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.UserRepository
import com.edutrack.domain.usecase.CreateManagedUserUseCase
import com.edutrack.presentation.state.UserUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val createManagedUserUseCase: CreateManagedUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(UserUiState(isLoading = true))
    val uiState: StateFlow<UserUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadUsers()
    }

    fun loadUsers() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            userRepository.getUsers()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: "Error al cargar la lista de usuarios."
                        )
                    }
                }
                .collect { userList ->
                    _uiState.update {
                        it.copy(
                            users = userList,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun createManagedUser(email: String, displayName: String, role: UserRole) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isActionLoading = true,
                    createdInvitation = null,
                    userMessage = null,
                    error = null
                )
            }
            createManagedUserUseCase(email, displayName, role).fold(
                onSuccess = { invitation ->
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            createdInvitation = invitation,
                            userMessage = "Cuenta creada. Comparte el enlace para que ${invitation.user.email} establezca su contraseña."
                        )
                    }
                },
                onFailure = { error ->
                    Log.e("UserViewModel", "Error creating managed user", error)
                    _uiState.update {
                        it.copy(
                            isActionLoading = false,
                            error = error.message ?: "No se pudo crear el usuario."
                        )
                    }
                }
            )
        }
    }

    fun updateUser(
        user: User,
        currentUserId: String,
        actorRole: UserRole
    ) {
        val trimmedName = user.name.trim()
        if (trimmedName.isBlank()) {
            _uiState.update { it.copy(error = "El nombre del usuario no puede estar vacío.") }
            return
        }
        if (user.id == currentUserId) {
            _uiState.update { it.copy(error = "No puedes modificar tu propio rol desde este panel.") }
            return
        }
        if (user.role == UserRole.ADMIN && actorRole != UserRole.ADMIN) {
            _uiState.update { it.copy(error = "Solo un administrador puede asignar el rol ADMIN.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, userMessage = null) }
            try {
                userRepository.updateUser(user.copy(name = trimmedName))
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        userMessage = "Usuario '${trimmedName}' actualizado correctamente."
                    )
                }
            } catch (error: Exception) {
                Log.e("UserViewModel", "Error updating user ${user.id}", error)
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        error = error.message ?: "No se pudo actualizar el usuario."
                    )
                }
            }
        }
    }

    fun deleteUser(
        userId: String,
        currentUserId: String,
        targetRole: UserRole,
        actorRole: UserRole
    ) {
        if (userId == currentUserId) {
            _uiState.update { it.copy(error = "No puedes eliminar tu propia cuenta mientras tienes la sesión activa.") }
            return
        }
        if (targetRole == UserRole.ADMIN && actorRole != UserRole.ADMIN) {
            _uiState.update { it.copy(error = "Solo un administrador puede eliminar otra cuenta ADMIN.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionLoading = true, error = null, userMessage = null) }
            try {
                userRepository.deleteUser(userId)
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        userMessage = "Usuario eliminado correctamente."
                    )
                }
            } catch (error: Exception) {
                Log.e("UserViewModel", "Error deleting user $userId", error)
                _uiState.update {
                    it.copy(
                        isActionLoading = false,
                        error = error.message ?: "No se pudo eliminar el usuario."
                    )
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update {
            it.copy(
                createdInvitation = null,
                userMessage = null,
                error = null,
                isActionLoading = false
            )
        }
    }
}
