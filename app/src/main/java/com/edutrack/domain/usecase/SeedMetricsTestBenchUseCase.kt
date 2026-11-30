package com.edutrack.domain.usecase

import com.edutrack.domain.model.MetricsTestBenchBuilder
import com.edutrack.domain.model.SeedTestBenchSummary
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.repository.AttendanceRepository
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.JustificationRepository
import com.edutrack.domain.repository.ProfessorRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.SessionRepository
import com.edutrack.domain.repository.UserRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Caso de uso encargado de poblar Firestore con el **Banco de Pruebas de Métricas**
 * ([MetricsTestBenchBuilder]) para validar en vivo reportes consolidados, estadísticas,
 * detección de alumnos en riesgo (< 70%), progreso de cierre de semestre y exportación PDF/Excel.
 *
 * Respeta la invariante de único semestre [SemesterStatus.ACTIVE]: si ya existe un período
 * activo o editable seleccionado, vincula los cursos de prueba a dicho período; solo crea el
 * semestre activo de respaldo si el sistema no posee ninguno. Todos los registros usan IDs con
 * prefijo `bench_` para garantizar idempotencia.
 */
class SeedMetricsTestBenchUseCase @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val userRepository: UserRepository,
    private val professorRepository: ProfessorRepository,
    private val courseRepository: CourseRepository,
    private val enrollmentRepository: EnrollmentRepository,
    private val sessionRepository: SessionRepository,
    private val attendanceRepository: AttendanceRepository,
    private val justificationRepository: JustificationRepository
) {
    suspend operator fun invoke(preferredSemesterId: String? = null): Result<SeedTestBenchSummary> {
        return try {
            val semesters = semesterRepository.getSemesters().first()
            val candidate = preferredSemesterId
                ?.takeIf { it.isNotBlank() }
                ?.let { id -> semesters.firstOrNull { it.id == id && it.status != SemesterStatus.CLOSED } }
                ?: semesters.firstOrNull { it.status == SemesterStatus.ACTIVE }
                ?: semesters.firstOrNull { it.status != SemesterStatus.CLOSED }

            val seedPreview = MetricsTestBenchBuilder.build()
            val targetSemester: Semester = if (candidate != null) {
                candidate
            } else {
                semesterRepository.createSemester(seedPreview.activeFallbackSemester)
                seedPreview.activeFallbackSemester
            }

            val data = MetricsTestBenchBuilder.build(targetSemesterId = targetSemester.id)

            // Semestre histórico cerrado para probar modo solo lectura y comparativas
            semesterRepository.createSemester(data.closedHistoricalSemester)

            // Usuarios y perfiles docentes de prueba
            data.users.forEach { userRepository.createUser(it) }
            data.professors.forEach { professorRepository.createProfessor(it) }

            // Cursos, matrículas, sesiones, asistencias y justificaciones
            data.courses.forEach { courseRepository.createCourse(it) }
            data.enrollments.forEach { enrollmentRepository.createEnrollment(it) }
            data.sessions.forEach { sessionRepository.createSession(it) }
            data.attendances.forEach { attendanceRepository.registerAttendance(it) }
            data.justifications.forEach { justificationRepository.createJustification(it) }

            val targetCourses = data.courses.filter { it.semesterId == targetSemester.id }
            val targetSessions = data.sessions.filter { it.semesterId == targetSemester.id }

            Result.success(
                SeedTestBenchSummary(
                    targetSemesterId = targetSemester.id,
                    targetSemesterName = targetSemester.name,
                    coursesCount = targetCourses.size,
                    sessionsCount = targetSessions.size,
                    attendancesCount = data.attendances.size,
                    pendingJustificationsCount = data.justifications.count {
                        it.status == com.edutrack.domain.model.JustificationStatus.PENDING
                    },
                    expectedGlobalAttendanceRate = 77.78,
                    expectedStudentsAtRisk = 3
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
