package com.edutrack.data.mapper

import com.edutrack.data.model.SemesterDto
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus

/**
 * Transformador bidireccional puro entre [SemesterDto] (capa Data) y [Semester] (capa Domain).
 */
object SemesterMapper {

    /**
     * Convierte un [SemesterDto] proveniente de Firestore en una entidad de dominio [Semester].
     *
     * Mapea el estado legado `"INACTIVE"` hacia [SemesterStatus.PLANNING] para mantener
     * compatibilidad retroactiva con documentos almacenados antes de la estandarización.
     */
    fun toDomain(dto: SemesterDto): Semester {
        val rawStatus = dto.status?.trim()?.uppercase().orEmpty()
        val mappedStatus = when (rawStatus) {
            "INACTIVE" -> SemesterStatus.PLANNING
            else -> try {
                SemesterStatus.valueOf(rawStatus)
            } catch (e: Exception) {
                SemesterStatus.PLANNING
            }
        }

        return Semester(
            id = dto.id ?: "",
            name = dto.name ?: "",
            startDate = dto.startDate ?: 0L,
            endDate = dto.endDate ?: 0L,
            status = mappedStatus,
            recordsCloseDate = dto.recordsCloseDate
        )
    }

    /**
     * Convierte una entidad de dominio [Semester] en [SemesterDto] para persistencia en Firestore.
     */
    fun toDto(domain: Semester): SemesterDto {
        return SemesterDto(
            id = domain.id,
            name = domain.name,
            startDate = domain.startDate,
            endDate = domain.endDate,
            recordsCloseDate = domain.recordsCloseDate,
            status = domain.status.name
        )
    }
}

fun SemesterDto.toDomain(): Semester = SemesterMapper.toDomain(this)
fun Semester.toDto(): SemesterDto = SemesterMapper.toDto(this)
