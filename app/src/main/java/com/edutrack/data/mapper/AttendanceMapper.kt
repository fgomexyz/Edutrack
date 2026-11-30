package com.edutrack.data.mapper

import com.edutrack.data.model.AttendanceDto
import com.edutrack.domain.model.Attendance
import com.edutrack.domain.model.AttendanceStatus

object AttendanceMapper {
    fun toDomain(dto: AttendanceDto): Attendance {
        val mappedStatus = try {
            AttendanceStatus.valueOf(dto.status?.trim()?.uppercase() ?: "")
        } catch (e: Exception) {
            AttendanceStatus.ABSENT
        }

        return Attendance(
            id = dto.id ?: "",
            sessionId = dto.sessionId ?: "",
            studentId = dto.studentId ?: "",
            timestamp = dto.timestamp ?: 0L,
            status = mappedStatus
        )
    }

    fun toDto(domain: Attendance): AttendanceDto {
        return AttendanceDto(
            id = domain.id,
            sessionId = domain.sessionId,
            studentId = domain.studentId,
            timestamp = domain.timestamp,
            status = domain.status.name
        )
    }
}

fun AttendanceDto.toDomain(): Attendance = AttendanceMapper.toDomain(this)
fun Attendance.toDto(): AttendanceDto = AttendanceMapper.toDto(this)
