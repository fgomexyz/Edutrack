package com.edutrack.domain.usecase

import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.repository.SemesterRepository
import javax.inject.Inject

/**
 * Caso de uso encargado de actualizar los metadatos o el estado del ciclo de vida de un semestre existente.
 *
 * Reglas de negocio aplicadas:
 * 1. El semestre debe existir previamente en el repositorio.
 * 2. Consistencia de fechas (`endDate > startDate` y `recordsCloseDate >= endDate` cuando se provee).
 * 3. Exclusividad: al promover un semestre a [SemesterStatus.ACTIVE], no puede existir otro semestre activo distinto.
 */
class UpdateSemesterUseCase @Inject constructor(
    private val semesterRepository: SemesterRepository
) {
    /**
     * Valida las reglas de negocio y actualiza el [semester].
     *
     * @param semester Semestre con los datos actualizados.
     * @return [Result.success] si la actualización fue exitosa, o [Result.failure] en caso de violación de regla.
     */
    suspend operator fun invoke(semester: Semester): Result<Unit> {
        if (semester.id.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del semestre no es válido."))
        }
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

        semesterRepository.getSemesterById(semester.id)
            ?: return Result.failure(IllegalStateException("El semestre a actualizar no existe."))

        // Si se actualiza a ACTIVO, validar que no exista otro semestre activo con id diferente
        if (semester.status == SemesterStatus.ACTIVE) {
            val currentActive = semesterRepository.getCurrentSemester()
            if (currentActive != null && currentActive.id != semester.id) {
                return Result.failure(
                    IllegalStateException("Ya existe otro semestre académico activo ('${currentActive.name}').")
                )
            }
        }

        return try {
            semesterRepository.updateSemester(semester)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
