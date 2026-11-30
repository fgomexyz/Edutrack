package com.edutrack.domain.usecase

import com.edutrack.domain.model.Course
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.ProfessorRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.UserRepository
import javax.inject.Inject

/**
 * Caso de uso encargado de actualizar la información de un curso existente.
 *
 * Protege la integridad histórica impidiendo modificaciones cuando el semestre actual
 * o el semestre destino del curso se encuentran en estado [SemesterStatus.CLOSED].
 */
class UpdateCourseUseCase @Inject constructor(
    private val courseRepository: CourseRepository,
    private val semesterRepository: SemesterRepository,
    private val professorRepository: ProfessorRepository,
    private val userRepository: UserRepository
) {
    /**
     * Valida la existencia del curso, profesor y semestre, bloquea ediciones en semestres cerrados
     * y persiste la actualización.
     *
     * @param course Entidad [Course] con los nuevos atributos.
     * @return [Result.success] si la actualización procede, o [Result.failure] ante incumplimiento.
     */
    suspend operator fun invoke(course: Course): Result<Unit> {
        if (course.id.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del curso no es válido."))
        }
        if (course.code.isBlank()) {
            return Result.failure(IllegalArgumentException("El código del curso no puede estar vacío."))
        }
        if (course.name.isBlank()) {
            return Result.failure(IllegalArgumentException("El nombre del curso no puede estar vacío."))
        }
        if (course.credits <= 0) {
            return Result.failure(IllegalArgumentException("Los créditos deben ser mayores a cero."))
        }
        if (course.professorId.isBlank()) {
            return Result.failure(IllegalArgumentException("Debe asignar un profesor al curso."))
        }
        if (course.semesterId.isBlank()) {
            return Result.failure(IllegalArgumentException("Debe asignar un semestre al curso."))
        }
        if (course.schedule.isBlank()) {
            return Result.failure(IllegalArgumentException("El horario del curso no puede estar vacío."))
        }

        val existing = courseRepository.getCourseById(course.id)
            ?: return Result.failure(IllegalStateException("El curso a actualizar no existe."))

        val existingSemester = semesterRepository.getSemesterById(existing.semesterId)
        if (existingSemester?.status == SemesterStatus.CLOSED) {
            return Result.failure(
                IllegalStateException("No se pueden modificar cursos de un semestre cerrado (solo lectura).")
            )
        }

        val targetSemester = semesterRepository.getSemesterById(course.semesterId)
            ?: return Result.failure(IllegalStateException("El semestre asignado no existe."))

        if (targetSemester.status == SemesterStatus.CLOSED) {
            return Result.failure(
                IllegalStateException("No se pueden mover o actualizar cursos en un semestre cerrado.")
            )
        }

        val isProfessorValid = professorRepository.getProfessorById(course.professorId) != null ||
            professorRepository.getProfessorByUserId(course.professorId) != null ||
            userRepository.getUserById(course.professorId)?.role == UserRole.PROFESSOR

        if (!isProfessorValid) {
            return Result.failure(IllegalStateException("El profesor asignado no existe."))
        }

        return try {
            courseRepository.updateCourse(course)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
