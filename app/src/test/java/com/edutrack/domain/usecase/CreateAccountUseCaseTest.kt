package com.edutrack.domain.usecase

import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.AuthRepository
import com.edutrack.domain.repository.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas de la Fase 1: el registro nunca puede elegir rol y una cuenta de Auth
 * huérfana se elimina cuando falla la escritura del perfil en Firestore.
 */
class CreateAccountUseCaseTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var userRepository: UserRepository
    private lateinit var useCase: CreateAccountUseCase

    @Before
    fun setUp() {
        authRepository = mockk(relaxed = true)
        userRepository = mockk(relaxed = true)
        useCase = CreateAccountUseCase(authRepository, userRepository)
    }

    @Test
    fun `registro crea perfil como STUDENT`() = runTest {
        coEvery {
            authRepository.createAccount("ana@edutrack.edu", "clave123", "Ana")
        } returns Result.success("uid-123")

        val result = useCase(" ana@edutrack.edu ", "clave123", " Ana ")

        assertTrue(result.isSuccess)
        assertEquals(
            User(
                id = "uid-123",
                name = "Ana",
                email = "ana@edutrack.edu",
                role = UserRole.STUDENT
            ),
            result.getOrNull()
        )
        coVerify(exactly = 1) {
            authRepository.createAccount("ana@edutrack.edu", "clave123", "Ana")
        }
        coVerify(exactly = 0) { authRepository.deleteAccount() }
    }

    @Test
    fun `fallo al guardar perfil elimina la cuenta creada en Auth`() = runTest {
        val firestoreError = IllegalStateException("Permiso denegado")
        coEvery {
            authRepository.createAccount("ana@edutrack.edu", "clave123", "Ana")
        } returns Result.success("uid-123")
        coEvery { userRepository.createUser(any()) } throws firestoreError
        coEvery { authRepository.deleteAccount() } returns Unit

        val result = useCase("ana@edutrack.edu", "clave123", "Ana")

        assertTrue(result.isFailure)
        assertEquals("No se pudo completar el registro. Inténtalo de nuevo.", result.exceptionOrNull()?.message)
        assertEquals(firestoreError, result.exceptionOrNull()?.cause)
        coVerify(exactly = 1) { authRepository.deleteAccount() }
    }

    @Test
    fun `fallo al revertir la cuenta avisa de contacto con soporte`() = runTest {
        coEvery {
            authRepository.createAccount("ana@edutrack.edu", "clave123", "Ana")
        } returns Result.success("uid-123")
        coEvery { userRepository.createUser(any()) } throws IllegalStateException("Permiso denegado")
        coEvery { authRepository.deleteAccount() } throws IllegalStateException("Sesión expirada")

        val result = useCase("ana@edutrack.edu", "clave123", "Ana")

        assertTrue(result.isFailure)
        assertEquals(
            "No se pudo completar el registro y tampoco revertir la cuenta. Contacta con soporte.",
            result.exceptionOrNull()?.message
        )
        coVerify(exactly = 1) { authRepository.deleteAccount() }
    }

    @Test
    fun `registro normaliza el correo a minusculas para coincidir con Auth`() = runTest {
        coEvery {
            authRepository.createAccount("ana.perez@edutrack.edu", "clave123", "Ana Pérez")
        } returns Result.success("uid-456")

        val result = useCase(" Ana.Perez@EduTrack.EDU ", "clave123", " Ana Pérez ")

        assertTrue(result.isSuccess)
        assertEquals("ana.perez@edutrack.edu", result.getOrNull()?.email)
        coVerify(exactly = 1) {
            userRepository.createUser(
                match { it.id == "uid-456" && it.email == "ana.perez@edutrack.edu" && it.role == UserRole.STUDENT }
            )
        }
    }

    @Test
    fun `rechaza correo invalido antes de crear cuenta`() = runTest {
        val result = useCase("correo-malo", "clave123", "Ana")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { authRepository.createAccount(any(), any(), any()) }
        coVerify(exactly = 0) { userRepository.createUser(any()) }
    }
}
