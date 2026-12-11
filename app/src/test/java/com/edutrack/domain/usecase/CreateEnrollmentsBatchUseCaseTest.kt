package com.edutrack.domain.usecase

import com.edutrack.domain.model.Course
import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.SemesterRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CreateEnrollmentsBatchUseCaseTest {

    private lateinit var enrollmentRepository: EnrollmentRepository
    private lateinit var courseRepository: CourseRepository
    private lateinit var semesterRepository: SemesterRepository
    private lateinit var useCase: CreateEnrollmentsBatchUseCase

    private val activeSemester = Semester("sem-active", "2026-I", 1_000L, 5_000L, SemesterStatus.ACTIVE)
    private val closedSemester = Semester("sem-closed", "2025-II", 100L, 500L, SemesterStatus.CLOSED)
    private val activeCourse = Course("course-1", "CS-101", "Programación I", 4, "prof-1", "sem-active", "Lun 08:00")
    private val closedCourse = Course("course-closed", "CS-099", "Histórico", 3, "prof-1", "sem-closed", "Mar 10:00")

    @Before
    fun setUp() {
        enrollmentRepository = mockk(relaxed = true)
        courseRepository = mockk()
        semesterRepository = mockk()
        coEvery { courseRepository.getCourseById("course-1") } returns activeCourse
        coEvery { courseRepository.getCourseById("course-closed") } returns closedCourse
        coEvery { semesterRepository.getSemesterById("sem-active") } returns activeSemester
        coEvery { semesterRepository.getSemesterById("sem-closed") } returns closedSemester
        useCase = CreateEnrollmentsBatchUseCase(enrollmentRepository, courseRepository, semesterRepository)
    }

    @Test
    fun `rechaza matricula grupal si actorRole no es COORDINATOR`() = runTest {
        val result = useCase(
            studentIds = listOf("stu-1", "stu-2"),
            courseId = "course-1",
            actorRole = UserRole.ADMIN
        )

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { enrollmentRepository.createEnrollments(any()) }
    }

    @Test
    fun `rechaza matricula grupal si el semestre esta CLOSED`() = runTest {
        val result = useCase(
            studentIds = listOf("stu-1"),
            courseId = "course-closed",
            actorRole = UserRole.COORDINATOR
        )

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { enrollmentRepository.createEnrollments(any()) }
    }

    @Test
    fun `omite estudiantes ya activos y crea lote atomico para los nuevos`() = runTest {
        every { enrollmentRepository.getEnrollmentsByCourse("course-1") } returns flowOf(
            listOf(
                Enrollment("enr-1", "stu-1", "course-1", "sem-active", 1_100L, EnrollmentStatus.ACTIVE),
                Enrollment("enr-2", "stu-3", "course-1", "sem-active", 1_100L, EnrollmentStatus.WITHDRAWN)
            )
        )

        val result = useCase(
            studentIds = listOf("stu-1", "stu-2", "stu-2", "stu-3"),
            courseId = "course-1",
            actorRole = UserRole.COORDINATOR,
            nowMillis = 2_000L
        )

        assertTrue(result.isSuccess)
        assertEquals(2, result.getOrNull())
        coVerify(exactly = 1) {
            enrollmentRepository.createEnrollments(
                match { batch ->
                    batch.size == 2 &&
                        batch.map { it.studentId }.toSet() == setOf("stu-2", "stu-3") &&
                        batch.all {
                            it.courseId == "course-1" &&
                                it.semesterId == "sem-active" &&
                                it.status == EnrollmentStatus.ACTIVE &&
                                it.enrollmentDate == 2_000L
                        }
                }
            )
        }
    }

    @Test
    fun `falla si todos los estudiantes seleccionados ya tienen matricula activa`() = runTest {
        every { enrollmentRepository.getEnrollmentsByCourse("course-1") } returns flowOf(
            listOf(
                Enrollment("enr-1", "stu-1", "course-1", "sem-active", 1_100L, EnrollmentStatus.ACTIVE)
            )
        )

        val result = useCase(
            studentIds = listOf("stu-1"),
            courseId = "course-1",
            actorRole = UserRole.COORDINATOR
        )

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { enrollmentRepository.createEnrollments(any()) }
    }
}
