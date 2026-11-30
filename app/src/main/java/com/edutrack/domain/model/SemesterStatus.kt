package com.edutrack.domain.model

/**
 * Estados oficiales del ciclo de vida de un período académico en EduTrack.
 *
 * - [PLANNING]: Período en configuración inicial (oferta académica y matrículas en preparación).
 * - [ACTIVE]: Único período vigente habilitado para dictado de clases y captura de asistencia QR.
 * - [CLOSING_RECORDS]: Período en cierre de actas; permite revisar justificaciones pendientes hasta `recordsCloseDate`.
 * - [CLOSED]: Período histórico de solo lectura; bloquea toda mutación de escritura.
 */
enum class SemesterStatus {
    PLANNING,
    ACTIVE,
    CLOSING_RECORDS,
    CLOSED
}
