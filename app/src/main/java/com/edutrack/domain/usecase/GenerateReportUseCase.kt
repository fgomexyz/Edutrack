package com.edutrack.domain.usecase

import com.edutrack.domain.model.AcademicReport
import com.edutrack.domain.model.AttendanceStatus
import com.edutrack.domain.model.CourseAttendanceReport
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.StudentAttendanceReport
import com.edutrack.domain.repository.AttendanceRepository
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.SessionRepository
import com.edutrack.domain.repository.UserRepository
import kotlinx.coroutines.flow.first
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

class GenerateReportUseCase @Inject constructor(
    private val attendanceRepository: AttendanceRepository,
    private val sessionRepository: SessionRepository,
    private val courseRepository: CourseRepository,
    private val enrollmentRepository: EnrollmentRepository,
    private val userRepository: UserRepository
) {
    /**
     * Genera el reporte consolidado de un semestre académico completo,
     * cruzando cursos, sesiones, matrículas y asistencias.
     */
    suspend operator fun invoke(semesterId: String): Result<AcademicReport> {
        if (semesterId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del semestre no puede estar vacío."))
        }

        return try {
            val allCourses = courseRepository.getCourses().first()
            val semesterCourses = allCourses.filter { it.semesterId == semesterId }

            val courseReports = mutableListOf<CourseAttendanceReport>()
            var totalSessionsCount = 0

            for (course in semesterCourses) {
                val reportResult = generateCourseReport(course.id, course.code, course.name)
                courseReports.add(reportResult)
                totalSessionsCount += reportResult.totalSessions
            }

            val totalCourses = courseReports.size
            // Regla matemática: solo los cursos con sesiones realizadas (totalSessions > 0)
            // participan en el cálculo del promedio global para no inflar la tasa con cursos sin iniciar.
            val activeCourseReports = courseReports.filter { it.totalSessions > 0 }
            val globalAttendanceRate = if (activeCourseReports.isNotEmpty()) {
                val sumRates = activeCourseReports.sumOf { it.averageAttendanceRate }
                roundDecimal(sumRates / activeCourseReports.size)
            } else {
                0.0
            }

            val totalStudentsAtRisk = courseReports.sumOf { it.studentsAtRiskCount }

            val academicReport = AcademicReport(
                semesterId = semesterId,
                generatedAt = System.currentTimeMillis(),
                totalCourses = totalCourses,
                totalSessions = totalSessionsCount,
                globalAttendanceRate = globalAttendanceRate,
                totalStudentsAtRisk = totalStudentsAtRisk,
                courseReports = courseReports
            )

            Result.success(academicReport)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Genera el reporte individual de un curso específico.
     */
    suspend fun forCourse(courseId: String): Result<CourseAttendanceReport> {
        if (courseId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del curso no puede estar vacío."))
        }

        return try {
            val course = courseRepository.getCourseById(courseId)
                ?: return Result.failure(IllegalStateException("El curso no existe."))

            val report = generateCourseReport(course.id, course.code, course.name)
            Result.success(report)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun generateCourseReport(
        courseId: String,
        courseCode: String,
        courseName: String
    ): CourseAttendanceReport {
        val courseSessions = sessionRepository.getSessionsByCourse(courseId).first()
        val totalSessions = courseSessions.size

        // Se consideran matrículas activas y completadas (excluyendo retirados WITHDRAWN)
        // para preservar la fidelidad de reportes tanto en semestres vigentes como históricos.
        val courseEnrollments = enrollmentRepository.getEnrollmentsByCourse(courseId).first()
            .filter {
                it.status == EnrollmentStatus.ACTIVE || it.status == EnrollmentStatus.COMPLETED
            }

        val studentReports = mutableListOf<StudentAttendanceReport>()

        for (enrollment in courseEnrollments) {
            val studentId = enrollment.studentId
            val user = userRepository.getUserById(studentId)
            val studentName = user?.name ?: "Estudiante ($studentId)"
            val studentCode = studentId.take(8)

            var presentCount = 0
            var lateCount = 0
            var absentCount = 0
            var justifiedCount = 0

            for (session in courseSessions) {
                val attendance = attendanceRepository.getAttendanceByStudentAndSession(studentId, session.id)
                when (attendance?.status) {
                    AttendanceStatus.PRESENT -> presentCount++
                    AttendanceStatus.LATE -> lateCount++
                    AttendanceStatus.JUSTIFIED -> justifiedCount++
                    AttendanceStatus.ABSENT -> absentCount++
                    null -> absentCount++ // Si la sesión ocurrió y no hay registro, se considera falta
                }
            }

            // Asistencias válidas: Presencial + Tardanza + Justificada
            val validAttendances = presentCount + lateCount + justifiedCount
            val attendanceRate = if (totalSessions > 0) {
                roundDecimal((validAttendances.toDouble() / totalSessions.toDouble()) * 100.0)
            } else {
                100.0
            }

            // Riesgo académico: porcentaje de asistencia menor a 70%
            val isAtRisk = totalSessions > 0 && attendanceRate < 70.0

            studentReports.add(
                StudentAttendanceReport(
                    studentId = studentId,
                    studentName = studentName,
                    studentCode = studentCode,
                    courseId = courseId,
                    totalSessions = totalSessions,
                    presentCount = presentCount,
                    lateCount = lateCount,
                    absentCount = absentCount,
                    justifiedCount = justifiedCount,
                    attendanceRate = attendanceRate,
                    isAtRisk = isAtRisk
                )
            )
        }

        val averageAttendanceRate = if (studentReports.isNotEmpty()) {
            val sumRates = studentReports.sumOf { it.attendanceRate }
            roundDecimal(sumRates / studentReports.size)
        } else {
            100.0
        }

        val studentsAtRiskCount = studentReports.count { it.isAtRisk }

        return CourseAttendanceReport(
            courseId = courseId,
            courseCode = courseCode,
            courseName = courseName,
            totalSessions = totalSessions,
            totalEnrolledStudents = courseEnrollments.size,
            averageAttendanceRate = averageAttendanceRate,
            studentsAtRiskCount = studentsAtRiskCount,
            studentReports = studentReports
        )
    }

    private fun roundDecimal(value: Double): Double {
        return try {
            BigDecimal(value).setScale(2, RoundingMode.HALF_UP).toDouble()
        } catch (e: Exception) {
            value
        }
    }
}
