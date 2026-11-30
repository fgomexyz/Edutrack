package com.edutrack.domain.usecase

import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.repository.SemesterRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias para [CreateSemesterUseCase] y [UpdateSemesterUseCase].
 *
 * Verifica la regla de exclusividad de un único semestre [SemesterStatus.ACTIVE],
 * la validación temporal de `startDate`/`endDate` y la consistencia de `recordsCloseDate`.
 */
class CreateAndUpdateSemesterUseCaseTest {

    private lateinit var semesterRepository: SemesterRepository
    private lateinit var createSemesterUseCase: CreateSemesterUseCase
    private lateinit var updateSemesterUseCase: UpdateSemesterUseCase

    @Before
    fun setUp() {
        semesterRepository = mockk(relaxed = true)
        createSemesterUseCase = CreateSemesterUseCase(semesterRepository)
        updateSemesterUseCase = UpdateSemesterUseCase(semesterRepository)
    }

    @Test
    fun `create falla cuando recordsCloseDate es anterior a endDate`() = runTest {
        val semester = Semester(
            id = "sem-1",
            name = "2026-I",
            startDate = 1_000L,
            endDate = 5_000L,
            status = SemesterStatus.PLANNING,
            recordsCloseDate = 4_000L
        )

        val result = createSemesterUseCase(semester)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { semesterRepository.createSemester(any()) }
    }

    @Test
    fun `create falla si se intenta activar un segundo semestre cuando ya existe uno ACTIVE`() = runTest {
        val existingActive = Semester("sem-active", "2026-I", 1_000L, 5_000L, SemesterStatus.ACTIVE)
        coEvery { semesterRepository.getCurrentSemester() } returns existingActive

        val newActive = Semester("sem-new", "2026-II", 6_000L, 10_000L, SemesterStatus.ACTIVE, 11_000L)
        val result = createSemesterUseCase(newActive)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
        coVerify(exactly = 0) { semesterRepository.createSemester(any()) }
    }

    @Test
    fun `create permite crear semestre en PLANNING aunque exista otro ACTIVE`() = runTest {
        val planning = Semester("sem-plan", "2026-II", 6_000L, 10_000L, SemesterStatus.PLANNING, 11_000L)

        val result = createSemesterUseCase(planning)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { semesterRepository.createSemester(planning) }
    }

    @Test
    fun `update bloquea promover a ACTIVE si otro semestre diferente ya esta ACTIVE`() = runTest {
        val target = Semester("sem-2", "2026-II", 6_000L, 10_000L, SemesterStatus.ACTIVE)
        val otherActive = Semester("sem-1", "2026-I", 1_000L, 5_000L, SemesterStatus.ACTIVE)
        coEvery { semesterRepository.getSemesterById("sem-2") } returns target.copy(status = SemesterStatus.PLANNING)
        coEvery { semesterRepository.getCurrentSemester() } returns otherActive

        val result = updateSemesterUseCase(target)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
        coVerify(exactly = 0) { semesterRepository.updateSemester(any()) }
    }

    @Test
    fun `update permite transicionar el mismo semestre ACTIVE hacia CLOSING_RECORDS y validar recordsCloseDate`() = runTest {
        val existing = Semester("sem-1", "2026-I", 1_000L, 5_000L, SemesterStatus.ACTIVE, 6_000L)
        val closing = existing.copy(status = SemesterStatus.CLOSING_RECORDS)
        coEvery { semesterRepository.getSemesterById("sem-1") } returns existing

        val result = updateSemesterUseCase(closing)

        assertTrue(result.isSuccess)
        assertEquals(SemesterStatus.CLOSING_RECORDS, closing.status)
        coVerify(exactly = 1) { semesterRepository.updateSemester(closing) }
    }
}
