package com.edutrack.domain.usecase

import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.SemesterRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Caso de uso encargado de eliminar una matrícula del sistema.
 *
 * Protege la integridad histórica bloqueando el borrado si la matrícula pertenece
 * a un semestre con estado [SemesterStatus.CLOSED].
 */
class DeleteEnrollmentUseCase @Inject constructor(
    private val enrollmentRepository: EnrollmentRepository,
    private val semesterRepository: SemesterRepository
) {
    /**
     * Valida que la matrícula no pertenezca a un semestre cerrado antes de eliminarla.
     */
    suspend operator fun invoke(
        enrollmentId: String,
        actorRole: UserRole = UserRole.COORDINATOR
    ): Result<Unit> {
        if (actorRole != UserRole.COORDINATOR) {
            return Result.failure(
                IllegalStateException("Solo el coordinador académico puede eliminar matrículas de estudiantes.")
            )
        }
        if (enrollmentId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador de la matrícula no es válido."))
        }

        val enrollment = enrollmentRepository.getEnrollments().first().find { it.id == enrollmentId }
        if (enrollment != null) {
            val semester = semesterRepository.getSemesterById(enrollment.semesterId)
            if (semester?.status == SemesterStatus.CLOSED) {
                return Result.failure(
                    IllegalStateException("No se pueden eliminar matrículas de un semestre cerrado.")
                )
            }
        }

        return try {
            enrollmentRepository.deleteEnrollment(enrollmentId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
