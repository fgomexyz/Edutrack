package com.edutrack.domain.usecase

import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.UserRole
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.SemesterRepository
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject

/**
 * Caso de uso encargado de matricular múltiples estudiantes en un curso de forma atómica.
 *
 * Restringido exclusivamente al rol [UserRole.COORDINATOR], bloquea semestres en estado
 * [SemesterStatus.CLOSED] y omite estudiantes que ya posean una matrícula [EnrollmentStatus.ACTIVE]
 * en el curso y semestre destino.
 */
class CreateEnrollmentsBatchUseCase @Inject constructor(
    private val enrollmentRepository: EnrollmentRepository,
    private val courseRepository: CourseRepository,
    private val semesterRepository: SemesterRepository
) {
    suspend operator fun invoke(
        studentIds: List<String>,
        courseId: String,
        actorRole: UserRole = UserRole.COORDINATOR,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Int> {
        if (actorRole != UserRole.COORDINATOR) {
            return Result.failure(
                IllegalStateException("Solo el coordinador académico puede matricular estudiantes en los cursos.")
            )
        }
        val cleanStudentIds = studentIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanStudentIds.isEmpty()) {
            return Result.failure(IllegalArgumentException("Selecciona al menos un estudiante para matricular."))
        }
        if (courseId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del curso no puede estar vacío."))
        }

        val course = courseRepository.getCourseById(courseId)
            ?: return Result.failure(IllegalStateException("El curso seleccionado no existe."))

        val semester = semesterRepository.getSemesterById(course.semesterId)
            ?: return Result.failure(IllegalStateException("El semestre asociado al curso no existe."))

        if (semester.status == SemesterStatus.CLOSED) {
            return Result.failure(IllegalStateException("No se pueden registrar matrículas en un semestre cerrado."))
        }

        val existingActiveStudentIds = enrollmentRepository.getEnrollmentsByCourse(course.id)
            .first()
            .filter { it.semesterId == course.semesterId && it.status == EnrollmentStatus.ACTIVE }
            .map { it.studentId }
            .toSet()

        val newEnrollments = cleanStudentIds
            .filterNot { it in existingActiveStudentIds }
            .map { studentId ->
                Enrollment(
                    id = UUID.randomUUID().toString(),
                    studentId = studentId,
                    courseId = course.id,
                    semesterId = course.semesterId,
                    enrollmentDate = nowMillis,
                    status = EnrollmentStatus.ACTIVE
                )
            }

        if (newEnrollments.isEmpty()) {
            return Result.failure(
                IllegalStateException("Todos los estudiantes seleccionados ya tienen matrícula activa en '${course.name}'.")
            )
        }

        return try {
            enrollmentRepository.createEnrollments(newEnrollments)
            Result.success(newEnrollments.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
