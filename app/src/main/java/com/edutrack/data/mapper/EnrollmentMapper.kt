package com.edutrack.data.mapper

import com.edutrack.data.model.EnrollmentDto
import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.EnrollmentStatus

object EnrollmentMapper {
    fun toDomain(dto: EnrollmentDto): Enrollment {
        val mappedStatus = try {
            EnrollmentStatus.valueOf(dto.status?.trim()?.uppercase() ?: "")
        } catch (e: Exception) {
            EnrollmentStatus.ACTIVE
        }

        return Enrollment(
            id = dto.id ?: "",
            studentId = dto.studentId ?: "",
            courseId = dto.courseId ?: "",
            semesterId = dto.semesterId ?: "",
            enrollmentDate = dto.enrollmentDate ?: 0L,
            status = mappedStatus
        )
    }

    fun toDto(domain: Enrollment): EnrollmentDto {
        return EnrollmentDto(
            id = domain.id,
            studentId = domain.studentId,
            courseId = domain.courseId,
            semesterId = domain.semesterId,
            enrollmentDate = domain.enrollmentDate,
            status = domain.status.name
        )
    }
}

fun EnrollmentDto.toDomain(): Enrollment = EnrollmentMapper.toDomain(this)
fun Enrollment.toDto(): EnrollmentDto = EnrollmentMapper.toDto(this)
