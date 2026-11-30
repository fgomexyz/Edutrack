package com.edutrack.domain.repository

import com.edutrack.domain.model.Attendance
import com.edutrack.domain.model.AttendanceStatus
import kotlinx.coroutines.flow.Flow

interface AttendanceRepository {
    fun getAttendanceByStudent(studentId: String): Flow<List<Attendance>>
    fun getAttendanceBySession(sessionId: String): Flow<List<Attendance>>
    suspend fun registerAttendance(attendance: Attendance)
    suspend fun updateAttendanceStatus(attendanceId: String, status: AttendanceStatus)
    suspend fun getAttendanceByStudentAndSession(studentId: String, sessionId: String): Attendance?
    fun getAllAttendance(): Flow<List<Attendance>>
    suspend fun deleteAttendance(attendanceId: String)

    suspend fun createAttendances(attendances: List<Attendance>)

    suspend fun deleteAttendances(attendanceIds: List<String>)
}
