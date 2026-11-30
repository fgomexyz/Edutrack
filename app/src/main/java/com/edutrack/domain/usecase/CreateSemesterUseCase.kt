package com.edutrack.domain.usecase

import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.repository.SemesterRepository
import javax.inject.Inject

/**
 * Caso de uso encargado de registrar un nuevo período académico en el sistema.
 *
 * Reglas de negocio aplicadas:
 * 1. Integridad temporal: `startDate > 0`, `endDate > startDate`, y si se define `recordsCloseDate`,
 *    debe ser mayor o igual a `endDate`.
 * 2. Exclusividad de período vigente: solo puede existir un semestre con estado [SemesterStatus.ACTIVE]
 *    simultáneamente en la institución.
 */
class CreateSemesterUseCase @Inject constructor(
    private val semesterRepository: SemesterRepository
) {
    /**
     * Valida y persiste el [semester] en el repositorio institucional.
     *
     * @param semester Entidad de semestre académico a crear.
     * @return [Result.success] si fue registrado correctamente, o [Result.failure] con la excepción descriptiva.
     */
    suspend operator fun invoke(semester: Semester): Result<Unit> {
        if (semester.name.isBlank()) {
            return Result.failure(IllegalArgumentException("El nombre del semestre no puede estar vacío."))
        }
        if (semester.startDate <= 0) {
            return Result.failure(IllegalArgumentException("La fecha de inicio debe ser una marca de tiempo válida."))
        }
        if (semester.endDate <= semester.startDate) {
            return Result.failure(IllegalArgumentException("La fecha de fin debe ser posterior a la fecha de inicio."))
        }
        if (semester.recordsCloseDate != null && semester.recordsCloseDate < semester.endDate) {
            return Result.failure(
                IllegalArgumentException("La fecha de cierre de actas no puede ser anterior al fin del semestre.")
            )
        }

        // Regla: Solo puede existir un semestre activo a la vez
        if (semester.status == SemesterStatus.ACTIVE) {
            val currentActiveSemester = semesterRepository.getCurrentSemester()
            if (currentActiveSemester != null) {
                return Result.failure(
                    IllegalStateException(
                        "Ya existe un semestre académico activo ('${currentActiveSemester.name}'). Debe cerrarlo o pasarlo a cierre de actas antes de activar uno nuevo."
                    )
                )
            }
        }

        return try {
            semesterRepository.createSemester(semester)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
