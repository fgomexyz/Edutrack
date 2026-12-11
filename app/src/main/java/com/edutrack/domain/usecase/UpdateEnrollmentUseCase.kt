package com.edutrack.domain.usecase

import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.SemesterRepository
import javax.inject.Inject

/**
 * Caso de uso encargado de actualizar el estado de una matrícula académica.
 *
 * Bloquea mutaciones cuando el semestre asociado se encuentra en estado [SemesterStatus.CLOSED].
 */
class UpdateEnrollmentUseCase @Inject constructor(
    private val enrollmentRepository: EnrollmentRepository,
    private val courseRepository: CourseRepository,
    private val semesterRepository: SemesterRepository
) {
    /**
     * Valida las entidades referenciadas y verifica que el semestre no esté cerrado antes de actualizar.
     */
    suspend operator fun invoke(
        enrollment: Enrollment,
        actorRole: UserRole = UserRole.COORDINATOR
    ): Result<Unit> {
        if (actorRole != UserRole.COORDINATOR) {
            return Result.failure(
                IllegalStateException("Solo el coordinador académico puede modificar matrículas de estudiantes.")
            )
        }
        if (enrollment.id.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador de la matrícula no es válido."))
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

        courseRepository.getCourseById(enrollment.courseId)
            ?: return Result.failure(IllegalStateException("El curso asignado no existe."))

        val semester = semesterRepository.getSemesterById(enrollment.semesterId)
            ?: return Result.failure(IllegalStateException("El semestre asignado no existe."))

        if (semester.status == SemesterStatus.CLOSED) {
            return Result.failure(
                IllegalStateException("No se pueden modificar matrículas en un semestre cerrado.")
            )
        }

        return try {
            enrollmentRepository.updateEnrollment(enrollment)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
