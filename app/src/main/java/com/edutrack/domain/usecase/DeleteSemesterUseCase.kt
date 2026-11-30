package com.edutrack.domain.usecase

import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.SemesterRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Caso de uso encargado de eliminar un semestre académico que no esté en curso ni tenga cursos asociados.
 */
class DeleteSemesterUseCase @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository
) {
    /**
     * Valida que el semestre exista, no esté [SemesterStatus.ACTIVE] y carezca de cursos dependientes.
     */
    suspend operator fun invoke(semesterId: String): Result<Unit> {
        if (semesterId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del semestre no es válido."))
        }

        val semester = semesterRepository.getSemesterById(semesterId)
            ?: return Result.failure(IllegalStateException("El semestre no existe."))

        // Regla: Impedir borrar semestres activos
        if (semester.status == SemesterStatus.ACTIVE) {
            return Result.failure(IllegalStateException("No se puede eliminar un semestre con estado ACTIVO."))
        }

        // Regla: Impedir borrar semestres con dependencias (cursos asociados)
        val allCourses = courseRepository.getCourses().first()
        val associatedCourses = allCourses.filter { it.semesterId == semesterId }
        if (associatedCourses.isNotEmpty()) {
            return Result.failure(
                IllegalStateException("No se puede eliminar el semestre porque tiene ${associatedCourses.size} curso(s) asociado(s).")
            )
        }

        return try {
            semesterRepository.deleteSemester(semesterId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
