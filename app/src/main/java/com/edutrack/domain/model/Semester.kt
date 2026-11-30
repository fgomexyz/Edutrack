package com.edutrack.domain.model

/**
 * Entidad de dominio que representa un período o semestre académico.
 *
 * @property id Identificador único del semestre.
 * @property name Nombre descriptivo del período (ej. `"2026-I"`).
 * @property startDate Marca de tiempo (ms) de inicio de clases.
 * @property endDate Marca de tiempo (ms) de finalización regular de clases.
 * @property status Estado actual dentro del ciclo de vida académico.
 * @property recordsCloseDate Fecha límite (ms) para carga y cierre de actas/justificaciones.
 * Si es `null`, se asume [endDate] como fecha de corte operativa.
 */
data class Semester(
    val id: String,
    val name: String,
    val startDate: Long,
    val endDate: Long,
    val status: SemesterStatus,
    val recordsCloseDate: Long? = null
) {
    /**
     * Fecha efectiva de cierre de actas: utiliza [recordsCloseDate] si fue definida o [endDate] en su defecto.
     */
    val effectiveRecordsCloseDate: Long
        get() = recordsCloseDate ?: endDate

    /**
     * Indica si el semestre se encuentra en modo histórico de solo lectura.
     */
    val isReadOnly: Boolean
        get() = status == SemesterStatus.CLOSED

    /**
     * Determina si la fecha actual superó la fecha límite de cierre de actas sin haber pasado a [SemesterStatus.CLOSED].
     */
    fun isRecordsOverdue(currentTimeMillis: Long = System.currentTimeMillis()): Boolean {
        return status != SemesterStatus.CLOSED && currentTimeMillis > effectiveRecordsCloseDate
    }
}
