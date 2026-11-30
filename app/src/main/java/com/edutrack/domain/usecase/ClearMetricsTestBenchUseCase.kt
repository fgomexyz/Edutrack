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
            var deletedCount = 0

            justificationRepository.getJustifications().first()
                .filter { it.id.startsWith(prefix) }
                .forEach {
                    justificationRepository.deleteJustification(it.id)
                    deletedCount++
                }

            attendanceRepository.getAllAttendance().first()
                .filter { it.id.startsWith(prefix) }
                .forEach {
                    attendanceRepository.deleteAttendance(it.id)
                    deletedCount++
                }

            sessionRepository.getSessions().first()
                .filter { it.id.startsWith(prefix) }
                .forEach {
                    sessionRepository.deleteSession(it.id)
                    deletedCount++
                }

            enrollmentRepository.getEnrollments().first()
                .filter { it.id.startsWith(prefix) }
                .forEach {
                    enrollmentRepository.deleteEnrollment(it.id)
                    deletedCount++
                }

            courseRepository.getCourses().first()
                .filter { it.id.startsWith(prefix) }
                .forEach {
                    courseRepository.deleteCourse(it.id)
                    deletedCount++
                }

            professorRepository.getProfessors().first()
                .filter { it.id.startsWith(prefix) }
                .forEach {
                    professorRepository.deleteProfessor(it.id)
                    deletedCount++
                }

            userRepository.getUsers().first()
                .filter { it.id.startsWith(prefix) }
                .forEach {
                    userRepository.deleteUser(it.id)
                    deletedCount++
                }

            semesterRepository.getSemesters().first()
                .filter { it.id.startsWith(prefix) }
                .forEach {
                    semesterRepository.deleteSemester(it.id)
                    deletedCount++
                }

            Result.success(deletedCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
