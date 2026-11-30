package com.edutrack.data.mapper

import com.edutrack.data.model.SessionDto
import com.edutrack.domain.model.Session

object SessionMapper {
    fun toDomain(dto: SessionDto): Session {
        return Session(
            id = dto.id ?: "",
            courseId = dto.courseId ?: "",
            professorId = dto.professorId ?: "",
            semesterId = dto.semesterId ?: "",
            date = dto.date ?: 0L,
            startTime = dto.startTime ?: 0L,
            endTime = dto.endTime ?: 0L,
            durationMinutes = dto.durationMinutes ?: 0,
            qrCode = dto.qrCode ?: "",
            isActive = dto.isActive ?: false,
            latitude = dto.latitude,
            longitude = dto.longitude,
            radiusMeters = dto.radiusMeters ?: 50
        )
    }

    fun toDto(domain: Session): SessionDto {
        return SessionDto(
            id = domain.id,
            courseId = domain.courseId,
            professorId = domain.professorId,
            semesterId = domain.semesterId,
            date = domain.date,
            startTime = domain.startTime,
            endTime = domain.endTime,
            durationMinutes = domain.durationMinutes,
            qrCode = domain.qrCode,
            isActive = domain.isActive,
            latitude = domain.latitude,
            longitude = domain.longitude,
            radiusMeters = domain.radiusMeters
        )
    }
}

fun SessionDto.toDomain(): Session = SessionMapper.toDomain(this)
fun Session.toDto(): SessionDto = SessionMapper.toDto(this)
