package com.edutrack.domain.model

data class StudentAttendanceReport(
    val studentId: String,
    val studentName: String = "",
    val studentCode: String = "",
    val courseId: String,
    val totalSessions: Int,
    val presentCount: Int,
    val lateCount: Int,
    val absentCount: Int,
    val justifiedCount: Int,
    val attendanceRate: Double,
    val isAtRisk: Boolean // Riesgo académico si attendanceRate < 70.0%
)

data class CourseAttendanceReport(
    val courseId: String,
    val courseCode: String,
    val courseName: String,
    val totalSessions: Int,
    val totalEnrolledStudents: Int,
    val averageAttendanceRate: Double,
    val studentsAtRiskCount: Int,
    val studentReports: List<StudentAttendanceReport>
)

data class AcademicReport(
    val semesterId: String,
    val generatedAt: Long,
    val totalCourses: Int,
    val totalSessions: Int,
    val globalAttendanceRate: Double,
    val totalStudentsAtRisk: Int,
    val courseReports: List<CourseAttendanceReport>,
    val semesterName: String = ""
)
