package com.edutrack.data.repository

import com.edutrack.data.datasource.AttendanceDataSource
import com.edutrack.data.mapper.toDomain
import com.edutrack.data.mapper.toDto
import com.edutrack.domain.model.Attendance
import com.edutrack.domain.model.AttendanceStatus
import com.edutrack.domain.repository.AttendanceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AttendanceRepositoryImpl @Inject constructor(
    private val attendanceDataSource: AttendanceDataSource
) : AttendanceRepository {

    override fun getAttendanceByStudent(studentId: String): Flow<List<Attendance>> {
        return attendanceDataSource.getAttendanceByStudent(studentId).map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override fun getAttendanceBySession(sessionId: String): Flow<List<Attendance>> {
        return attendanceDataSource.getAttendanceBySession(sessionId).map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override suspend fun registerAttendance(attendance: Attendance) {
        attendanceDataSource.registerAttendance(attendance.toDto())
    }

    override suspend fun updateAttendanceStatus(attendanceId: String, status: AttendanceStatus) {
        attendanceDataSource.updateAttendanceStatus(attendanceId, status.name)
    }

    override suspend fun getAttendanceByStudentAndSession(studentId: String, sessionId: String): Attendance? {
        return attendanceDataSource.getAttendanceByStudentAndSession(studentId, sessionId)?.toDomain()
    }

    override fun getAllAttendance(): Flow<List<Attendance>> {
        return attendanceDataSource.getAllAttendance().map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override suspend fun deleteAttendance(attendanceId: String) {
        attendanceDataSource.deleteAttendance(attendanceId)
    }

    override suspend fun createAttendances(attendances: List<Attendance>) {
        attendanceDataSource.createAttendances(attendances.map { it.toDto() })
    }

    override suspend fun deleteAttendances(attendanceIds: List<String>) {
        attendanceDataSource.deleteAttendances(attendanceIds)
    }
}
