package com.edutrack.domain.usecase

import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.SessionRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Caso de uso encargado de eliminar un curso del catálogo académico.
 *
 * Impide el borrado si el semestre asociado está [SemesterStatus.CLOSED] (solo lectura),
 * o si el curso posee matrículas o sesiones registradas.
 */
class DeleteCourseUseCase @Inject constructor(
    private val courseRepository: CourseRepository,
    private val enrollmentRepository: EnrollmentRepository,
    private val sessionRepository: SessionRepository,
    private val semesterRepository: SemesterRepository
) {
    /**
     * Valida reglas de integridad referencial e histórica antes de eliminar [courseId].
     */
    suspend operator fun invoke(courseId: String): Result<Unit> {
        if (courseId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del curso no es válido."))
        }

        val course = courseRepository.getCourseById(courseId)
            ?: return Result.failure(IllegalStateException("El curso no existe."))

        val semester = semesterRepository.getSemesterById(course.semesterId)
        if (semester?.status == SemesterStatus.CLOSED) {
            return Result.failure(
                IllegalStateException("No se pueden eliminar cursos pertenecientes a un semestre cerrado.")
            )
        }

        // Validar que no existan matrículas registradas
        val enrollments = enrollmentRepository.getEnrollmentsByCourse(courseId).first()
        if (enrollments.isNotEmpty()) {
            return Result.failure(IllegalStateException("No se puede eliminar el curso porque tiene ${enrollments.size} matrícula(s) asociada(s)."))
        }

        // Validar que no existan sesiones registradas
        val sessions = sessionRepository.getSessionsByCourse(courseId).first()
        if (sessions.isNotEmpty()) {
            return Result.failure(IllegalStateException("No se puede eliminar el curso porque tiene ${sessions.size} sesión(es) registrada(s)."))
        }

        return try {
            courseRepository.deleteCourse(courseId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
