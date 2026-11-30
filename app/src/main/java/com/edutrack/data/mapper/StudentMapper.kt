package com.edutrack.data.mapper

import com.edutrack.data.model.StudentDto
import com.edutrack.domain.model.Student

object StudentMapper {
    fun toDomain(dto: StudentDto): Student {
        return Student(
            id = dto.id ?: "",
            userId = dto.userId ?: "",
            studentCode = dto.studentCode ?: ""
        )
    }

    fun toDto(domain: Student): StudentDto {
        return StudentDto(
            id = domain.id,
            userId = domain.userId,
            studentCode = domain.studentCode
        )
    }
}

fun StudentDto.toDomain(): Student = StudentMapper.toDomain(this)
fun Student.toDto(): StudentDto = StudentMapper.toDto(this)
