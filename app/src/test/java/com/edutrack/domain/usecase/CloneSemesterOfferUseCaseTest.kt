package com.edutrack.domain.usecase

import com.edutrack.domain.model.Course
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.SemesterRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias para [CloneSemesterOfferUseCase].
 *
 * Comprueba la duplicación limpia de la oferta de cursos hacia un nuevo semestre,
 * la generación de nuevos IDs, la prevención de duplicados por código y el bloqueo
 * cuando el semestre destino está cerrado ([SemesterStatus.CLOSED]).
 */
class CloneSemesterOfferUseCaseTest {

    private lateinit var semesterRepository: SemesterRepository
    private lateinit var courseRepository: CourseRepository
    private lateinit var cloneUseCase: CloneSemesterOfferUseCase

    private val sourceSemester = Semester("sem-2026-1", "2026-I", 1_000L, 5_000L, SemesterStatus.CLOSED)
    private val targetSemester = Semester("sem-2026-2", "2026-II", 6_000L, 10_000L, SemesterStatus.PLANNING)

    @Before
    fun setUp() {
        semesterRepository = mockk()
        courseRepository = mockk(relaxed = true)
        cloneUseCase = CloneSemesterOfferUseCase(semesterRepository, courseRepository)
    }

    @Test
    fun `clona cursos del semestre origen al semestre destino generando nuevos IDs`() = runTest {
        val sourceCourses = listOf(
            Course("c-1", "CS-101", "Algoritmos", 4, "prof-1", "sem-2026-1", "Lun 08:00"),
            Course("c-2", "CS-102", "Bases de Datos", 4, "prof-2", "sem-2026-1", "Mar 10:00"),
            Course("c-other", "MAT-100", "Cálculo", 3, "prof-3", "other-sem", "Vie 14:00")
        )
        coEvery { semesterRepository.getSemesterById("sem-2026-1") } returns sourceSemester
        coEvery { semesterRepository.getSemesterById("sem-2026-2") } returns targetSemester
        every { courseRepository.getCourses() } returns flowOf(sourceCourses)

        val result = cloneUseCase(sourceSemesterId = "sem-2026-1", targetSemesterId = "sem-2026-2")

        assertTrue(result.isSuccess)
        val cloned = result.getOrThrow()
        assertEquals(2, cloned.size)
        assertTrue(cloned.all { it.semesterId == "sem-2026-2" })
        assertNotEquals("c-1", cloned[0].id)
        assertNotEquals("c-2", cloned[1].id)
        assertEquals(listOf("CS-101", "CS-102"), cloned.map { it.code })
        coVerify(exactly = 1) { courseRepository.createCourses(any()) }
    }

    @Test
    fun `omite cursos cuyo codigo ya exista en el semestre destino`() = runTest {
        val courses = listOf(
            Course("c-1", "CS-101", "Algoritmos", 4, "prof-1", "sem-2026-1", "Lun 08:00"),
            Course("c-2", "CS-102", "Bases de Datos", 4, "prof-2", "sem-2026-1", "Mar 10:00"),
            Course("c-existing", "cs-101", "Algoritmos", 4, "prof-1", "sem-2026-2", "Lun 08:00")
        )
        coEvery { semesterRepository.getSemesterById("sem-2026-1") } returns sourceSemester
        coEvery { semesterRepository.getSemesterById("sem-2026-2") } returns targetSemester
        every { courseRepository.getCourses() } returns flowOf(courses)

        val result = cloneUseCase("sem-2026-1", "sem-2026-2")

        assertTrue(result.isSuccess)
        val cloned = result.getOrThrow()
        assertEquals(1, cloned.size)
        assertEquals("CS-102", cloned.first().code)
    }

    @Test
    fun `bloquea clonacion cuando el semestre destino esta CLOSED`() = runTest {
        val closedTarget = targetSemester.copy(status = SemesterStatus.CLOSED)
        coEvery { semesterRepository.getSemesterById("sem-2026-1") } returns sourceSemester
        coEvery { semesterRepository.getSemesterById("sem-2026-2") } returns closedTarget

        val result = cloneUseCase("sem-2026-1", "sem-2026-2")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
        coVerify(exactly = 0) { courseRepository.createCourses(any()) }
    }

    @Test
    fun `falla si el semestre origen no tiene cursos para clonar`() = runTest {
        coEvery { semesterRepository.getSemesterById("sem-2026-1") } returns sourceSemester
        coEvery { semesterRepository.getSemesterById("sem-2026-2") } returns targetSemester
        every { courseRepository.getCourses() } returns flowOf(emptyList())

        val result = cloneUseCase("sem-2026-1", "sem-2026-2")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
    }
}
