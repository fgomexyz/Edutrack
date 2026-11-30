package com.edutrack.domain.usecase

import com.edutrack.domain.model.Course
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.SemesterRepository
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject

/**
 * Caso de uso para clonar la oferta académica base (cursos/asignaturas) desde un período
 * académico anterior ([sourceSemesterId]) hacia un nuevo período ([targetSemesterId]).
 *
 * Garantiza que únicamente se duplique la estructura de cursos con nuevos identificadores,
 * dejando sesiones de clase, matrículas y asistencias limpias para el nuevo semestre.
 * Protege la integridad histórica impidiendo clonar hacia un semestre en estado [SemesterStatus.CLOSED].
 */
class CloneSemesterOfferUseCase @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository
) {
    /**
     * Ejecuta la clonación de cursos desde [sourceSemesterId] hacia [targetSemesterId].
     *
     * @param sourceSemesterId Identificador del semestre histórico o anterior a tomar como plantilla.
     * @param targetSemesterId Identificador del nuevo semestre destino (debe estar en planificación o activo).
     * @return [Result] con la lista de [Course] creados en el semestre destino.
     */
    suspend operator fun invoke(
        sourceSemesterId: String,
        targetSemesterId: String
    ): Result<List<Course>> {
        if (sourceSemesterId.isBlank() || targetSemesterId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Los identificadores de semestre origen y destino son obligatorios.")
            )
        }
        if (sourceSemesterId == targetSemesterId) {
            return Result.failure(
                IllegalArgumentException("El semestre de origen y el semestre destino no pueden ser el mismo.")
            )
        }

        semesterRepository.getSemesterById(sourceSemesterId)
            ?: return Result.failure(IllegalStateException("El semestre de origen no existe."))

        val targetSemester = semesterRepository.getSemesterById(targetSemesterId)
            ?: return Result.failure(IllegalStateException("El semestre destino no existe."))

        if (targetSemester.status == SemesterStatus.CLOSED) {
            return Result.failure(
                IllegalStateException("No se puede clonar oferta académica hacia un semestre cerrado.")
            )
        }

        return try {
            val allCourses = courseRepository.getCourses().first()
            val sourceCourses = allCourses.filter { it.semesterId == sourceSemesterId }

            if (sourceCourses.isEmpty()) {
                return Result.failure(
                    IllegalStateException("El semestre de origen no tiene cursos registrados para clonar.")
                )
            }

            val existingTargetCodes = allCourses
                .filter { it.semesterId == targetSemesterId }
                .map { it.code.trim().uppercase() }
                .toSet()

            val clonedCourses = mutableListOf<Course>()
            for (course in sourceCourses) {
                if (course.code.trim().uppercase() in existingTargetCodes) {
                    continue
                }
                val newCourse = course.copy(
                    id = UUID.randomUUID().toString(),
                    semesterId = targetSemesterId
                )
                clonedCourses.add(newCourse)
            }

            // Un único lote atómico: o se clona la oferta completa o no se clona nada.
            if (clonedCourses.isNotEmpty()) {
                courseRepository.createCourses(clonedCourses)
            }

            Result.success(clonedCourses)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
