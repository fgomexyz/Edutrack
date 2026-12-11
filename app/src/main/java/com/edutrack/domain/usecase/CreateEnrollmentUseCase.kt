package com.edutrack.domain.usecase

import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.SemesterRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Caso de uso encargado de matricular a un estudiante en un curso y semestre determinados.
 *
 * Previene duplicidad de matrículas activas y bloquea registros cuando el semestre
 * asociado se encuentra en estado [SemesterStatus.CLOSED].
 */
class CreateEnrollmentUseCase @Inject constructor(
    private val enrollmentRepository: EnrollmentRepository,
    private val courseRepository: CourseRepository,
    private val semesterRepository: SemesterRepository
) {
    /**
     * Valida la elegibilidad de la matrícula y la persiste en el repositorio.
     */
    suspend operator fun invoke(
        enrollment: Enrollment,
        actorRole: UserRole = UserRole.COORDINATOR
    ): Result<Unit> {
        if (actorRole != UserRole.COORDINATOR) {
            return Result.failure(
                IllegalStateException("Solo el coordinador académico puede matricular estudiantes en los cursos.")
            )
        }
        if (enrollment.studentId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del estudiante no puede estar vacío."))
        }
        if (enrollment.courseId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del curso no puede estar vacío."))
        }
        if (enrollment.semesterId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del semestre no puede estar vacío."))
        }

        val course = courseRepository.getCourseById(enrollment.courseId)
            ?: return Result.failure(IllegalStateException("El curso asignado a la matrícula no existe."))

        val semester = semesterRepository.getSemesterById(enrollment.semesterId)
            ?: return Result.failure(IllegalStateException("El semestre asignado a la matrícula no existe."))

        if (semester.status == SemesterStatus.CLOSED) {
            return Result.failure(IllegalStateException("No se pueden registrar matrículas en un semestre cerrado."))
        }

        // Regla: Evitar matrículas duplicadas para el mismo estudiante, curso y semestre
        val studentEnrollments = enrollmentRepository.getEnrollmentsByStudent(enrollment.studentId).first()
        val isAlreadyEnrolled = studentEnrollments.any {
            it.courseId == enrollment.courseId &&
            it.semesterId == enrollment.semesterId &&
            it.status == EnrollmentStatus.ACTIVE
        }

        if (isAlreadyEnrolled) {
            return Result.failure(
                IllegalStateException("El estudiante ya se encuentra matriculado activamente en el curso '${course.name}'.")
            )
        }

        return try {
            enrollmentRepository.createEnrollment(enrollment)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
