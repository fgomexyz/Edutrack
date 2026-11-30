package com.edutrack.data.mapper

import com.edutrack.data.model.JustificationDto
import com.edutrack.domain.model.Justification
import com.edutrack.domain.model.JustificationStatus

object JustificationMapper {
    fun toDomain(dto: JustificationDto): Justification {
        val mappedStatus = try {
            JustificationStatus.valueOf(dto.status?.trim()?.uppercase() ?: "")
        } catch (e: Exception) {
            JustificationStatus.PENDING
        }

        return Justification(
            id = dto.id ?: "",
            attendanceId = dto.attendanceId ?: "",
            studentId = dto.studentId ?: "",
            sessionId = dto.sessionId ?: "",
            reason = dto.reason ?: "",
            date = dto.date ?: 0L,
            status = mappedStatus
        )
    }

    fun toDto(domain: Justification): JustificationDto {
        return JustificationDto(
            id = domain.id,
            attendanceId = domain.attendanceId,
            studentId = domain.studentId,
            sessionId = domain.sessionId,
            reason = domain.reason,
            date = domain.date,
            status = domain.status.name
        )
    }
}

fun JustificationDto.toDomain(): Justification = JustificationMapper.toDomain(this)
fun Justification.toDto(): JustificationDto = JustificationMapper.toDto(this)
