package com.edutrack.presentation.viewmodel

import com.edutrack.domain.model.Course
import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.usecase.CreateEnrollmentUseCase
import com.edutrack.domain.usecase.CreateEnrollmentsBatchUseCase
import com.edutrack.domain.usecase.DeleteEnrollmentUseCase
import com.edutrack.domain.usecase.UpdateEnrollmentUseCase
import com.edutrack.presentation.state.SelectedSemesterStore
import com.edutrack.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas estructurales de estado reactivo para [EnrollmentViewModel].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EnrollmentViewModelStructuralTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var enrollmentRepository: EnrollmentRepository
    private lateinit var courseRepository: CourseRepository
    private lateinit var semesterRepository: SemesterRepository
    private lateinit var selectedSemesterStore: SelectedSemesterStore
    private lateinit var viewModel: EnrollmentViewModel

    private val activeSemester = Semester("sem-active", "2026-II", 1_000L, 9_000L, SemesterStatus.ACTIVE)
    private val sampleCourse = Course("c-1", "BD-204", "Bases de Datos", 4, "prof-1", "sem-active", "Mar 10:00")
    private val enrollmentsFlow = MutableStateFlow(
        listOf(
            Enrollment("e-1", "stu-1", "c-1", "sem-active", 2_000L, EnrollmentStatus.ACTIVE),
            Enrollment("e-old", "stu-1", "c-old", "sem-old", 500L, EnrollmentStatus.COMPLETED)
        )
    )

    @Before
    fun setUp() {
        enrollmentRepository = mockk(relaxed = true)
        courseRepository = mockk(relaxed = true)
        semesterRepository = mockk(relaxed = true)
        selectedSemesterStore = SelectedSemesterStore().apply { selectSemester(activeSemester) }

        every { enrollmentRepository.getEnrollments() } returns enrollmentsFlow
        every { enrollmentRepository.getEnrollmentsByStudent(any()) } returns flowOf(emptyList())
        every { enrollmentRepository.getEnrollmentsByCourse("c-1") } returns flowOf(emptyList())
        coEvery { courseRepository.getCourseById("c-1") } returns sampleCourse
        coEvery { semesterRepository.getSemesterById("sem-active") } returns activeSemester

        viewModel = EnrollmentViewModel(
            enrollmentRepository = enrollmentRepository,
            createEnrollmentUseCase = CreateEnrollmentUseCase(enrollmentRepository, courseRepository, semesterRepository),
            createEnrollmentsBatchUseCase = CreateEnrollmentsBatchUseCase(enrollmentRepository, courseRepository, semesterRepository),
            updateEnrollmentUseCase = UpdateEnrollmentUseCase(enrollmentRepository, courseRepository, semesterRepository),
            deleteEnrollmentUseCase = DeleteEnrollmentUseCase(enrollmentRepository, semesterRepository),
            selectedSemesterStore = selectedSemesterStore
        )
    }

    @Test
    fun `filtra matriculas por semestre seleccionado y limpia mensajes bajo demanda`() = runTest {
        advanceUntilIdle()
        assertEquals(listOf("e-1"), viewModel.uiState.value.enrollments.map { it.id })

        viewModel.enrollStudent(
            Enrollment("e-2", "stu-2", "c-1", "sem-active", 3_000L, EnrollmentStatus.ACTIVE),
            actorRole = UserRole.COORDINATOR
        )
        advanceUntilIdle()
        assertEquals("Matrícula registrada exitosamente.", viewModel.uiState.value.userMessage)

        viewModel.clearMessages()
        assertNull(viewModel.uiState.value.userMessage)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `enrollStudentsBatch publica conteo en exito y mensaje de error si rol es ADMIN`() = runTest {
        viewModel.enrollStudentsBatch(
            studentIds = listOf("stu-2", "stu-3"),
            courseId = "c-1",
            courseName = "BD-204",
            actorRole = UserRole.COORDINATOR
        )
        advanceUntilIdle()
        assertEquals("Se matricularon 2 estudiante(s) en 'BD-204'.", viewModel.uiState.value.userMessage)

        viewModel.enrollStudentsBatch(
            studentIds = listOf("stu-4"),
            courseId = "c-1",
            courseName = "BD-204",
            actorRole = UserRole.ADMIN
        )
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `updateEnrollment y deleteEnrollment actualizan mensajes de estado`() = runTest {
        viewModel.updateEnrollment(
            Enrollment("e-1", "stu-1", "c-1", "sem-active", 2_000L, EnrollmentStatus.WITHDRAWN),
            actorRole = UserRole.COORDINATOR
        )
        advanceUntilIdle()
        assertEquals("Estado de matrícula actualizado exitosamente.", viewModel.uiState.value.userMessage)

        viewModel.deleteEnrollment("e-1", actorRole = UserRole.COORDINATOR)
        advanceUntilIdle()
        assertEquals("Matrícula eliminada exitosamente.", viewModel.uiState.value.userMessage)
    }
}
