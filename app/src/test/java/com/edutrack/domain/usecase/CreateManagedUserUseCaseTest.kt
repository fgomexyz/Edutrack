package com.edutrack.domain.usecase

import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserInvitation
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CreateManagedUserUseCaseTest {

    private lateinit var userRepository: UserRepository
    private lateinit var useCase: CreateManagedUserUseCase

    @Before
    fun setUp() {
        userRepository = mockk()
        useCase = CreateManagedUserUseCase(userRepository)
    }

    @Test
    fun `crea una invitacion con correo normalizado`() = runTest {
        val invitation = UserInvitation(
            user = User("user-1", "Ana Pérez", "ana@example.com", UserRole.STUDENT),
            passwordResetLink = "https://example.com/reset"
        )
        coEvery {
            userRepository.createManagedUser("ana@example.com", "Ana Pérez", UserRole.STUDENT)
        } returns invitation

        val result = useCase(" ANA@EXAMPLE.COM ", " Ana Pérez ", UserRole.STUDENT)

        assertTrue(result.isSuccess)
        assertEquals(invitation, result.getOrThrow())
    }

    @Test
    fun `no permite crear otra cuenta ADMIN`() = runTest {
        val result = useCase("admin@example.com", "Admin", UserRole.ADMIN)

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { userRepository.createManagedUser(any(), any(), any()) }
    }
}
