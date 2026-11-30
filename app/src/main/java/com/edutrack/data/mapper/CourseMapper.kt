package com.edutrack.data.mapper

import com.edutrack.data.model.CourseDto
import com.edutrack.domain.model.Course

object CourseMapper {
    fun toDomain(dto: CourseDto): Course {
        return Course(
            id = dto.id ?: "",
            code = dto.code ?: "",
            name = dto.name ?: "",
            credits = dto.credits ?: 0,
            professorId = dto.professorId ?: "",
            semesterId = dto.semesterId ?: "",
            schedule = dto.schedule ?: ""
        )
    }

    fun toDto(domain: Course): CourseDto {
        return CourseDto(
            id = domain.id,
            code = domain.code,
            name = domain.name,
            credits = domain.credits,
            professorId = domain.professorId,
            semesterId = domain.semesterId,
            schedule = domain.schedule
        )
    }
}

fun CourseDto.toDomain(): Course = CourseMapper.toDomain(this)
fun Course.toDto(): CourseDto = CourseMapper.toDto(this)
