package com.edutrack.data.mapper

import com.edutrack.data.model.ProfessorDto
import com.edutrack.domain.model.Professor

object ProfessorMapper {
    fun toDomain(dto: ProfessorDto): Professor {
        return Professor(
            id = dto.id ?: "",
            userId = dto.userId ?: "",
            employeeCode = dto.employeeCode ?: ""
        )
    }

    fun toDto(domain: Professor): ProfessorDto {
        return ProfessorDto(
            id = domain.id,
            userId = domain.userId,
            employeeCode = domain.employeeCode
        )
    }
}

fun ProfessorDto.toDomain(): Professor = ProfessorMapper.toDomain(this)
fun Professor.toDto(): ProfessorDto = ProfessorMapper.toDto(this)
