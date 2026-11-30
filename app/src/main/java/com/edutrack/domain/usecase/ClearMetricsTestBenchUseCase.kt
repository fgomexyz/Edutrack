package com.edutrack.domain.usecase

import com.edutrack.domain.model.MetricsTestBenchBuilder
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
 * Caso de uso encargado de eliminar únicamente los registros generados por
 * [SeedMetricsTestBenchUseCase] (identificados por el prefijo `bench_`),
 * dejando intactos todos los datos reales ingresados por los usuarios.
 */
class ClearMetricsTestBenchUseCase @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val userRepository: UserRepository,
    private val professorRepository: ProfessorRepository,
    private val courseRepository: CourseRepository,
    private val enrollmentRepository: EnrollmentRepository,
    private val sessionRepository: SessionRepository,
    private val attendanceRepository: AttendanceRepository,
    private val justificationRepository: JustificationRepository
) {
    suspend operator fun invoke(): Result<Int> {
        return try {
            val prefix = MetricsTestBenchBuilder.BENCH_ID_PREFIX

            val justifications = justificationRepository.getJustifications().first()
                .filter { it.id.startsWith(prefix) }
            val attendances = attendanceRepository.getAllAttendance().first()
                .filter { it.id.startsWith(prefix) }
            val sessions = sessionRepository.getSessions().first()
                .filter { it.id.startsWith(prefix) }
            val enrollments = enrollmentRepository.getEnrollments().first()
                .filter { it.id.startsWith(prefix) }
            val courses = courseRepository.getCourses().first()
                .filter { it.id.startsWith(prefix) }
            val professors = professorRepository.getProfessors().first()
                .filter { it.id.startsWith(prefix) }
            val users = userRepository.getUsers().first()
                .filter { it.id.startsWith(prefix) }
            val semesters = semesterRepository.getSemesters().first()
                .filter { it.id.startsWith(prefix) }

            // Borrado por lotes: cada colección se elimina de forma atómica.
            justificationRepository.deleteJustifications(justifications.map { it.id })
            attendanceRepository.deleteAttendances(attendances.map { it.id })
            sessionRepository.deleteSessions(sessions.map { it.id })
            enrollmentRepository.deleteEnrollments(enrollments.map { it.id })
            courseRepository.deleteCourses(courses.map { it.id })
            professorRepository.deleteProfessors(professors.map { it.id })
            userRepository.deleteUsers(users.map { it.id })
            semesterRepository.deleteSemesters(semesters.map { it.id })

            Result.success(
                justifications.size + attendances.size + sessions.size + enrollments.size +
                    courses.size + professors.size + users.size + semesters.size
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
