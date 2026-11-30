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
 * Caso de uso encargado de registrar un nuevo curso en la oferta académica.
 *
 * Valida obligatoriedad de campos, existencia del profesor asignado (ya sea en la
 * colección `professors` por `id`/`userId` o como usuario con rol [UserRole.PROFESSOR])
 * y verifica que el semestre asociado exista y no se encuentre en estado [SemesterStatus.CLOSED].
 */
class CreateCourseUseCase @Inject constructor(
    private val courseRepository: CourseRepository,
    private val semesterRepository: SemesterRepository,
    private val professorRepository: ProfessorRepository,
    private val userRepository: UserRepository
) {
    /**
     * Valida y persiste el [course] en el catálogo académico.
     */
    suspend operator fun invoke(course: Course): Result<Unit> {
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

        val semester = semesterRepository.getSemesterById(course.semesterId)
            ?: return Result.failure(IllegalStateException("El semestre especificado no existe."))

        if (semester.status == SemesterStatus.CLOSED) {
            return Result.failure(IllegalStateException("No se pueden crear cursos en un semestre cerrado."))
        }

        val isProfessorValid = professorRepository.getProfessorById(course.professorId) != null ||
            professorRepository.getProfessorByUserId(course.professorId) != null ||
            userRepository.getUserById(course.professorId)?.role == UserRole.PROFESSOR

        if (!isProfessorValid) {
            return Result.failure(IllegalStateException("El profesor especificado no existe."))
        }

        return try {
            courseRepository.createCourse(course)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
