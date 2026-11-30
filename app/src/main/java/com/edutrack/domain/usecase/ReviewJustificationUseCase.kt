package com.edutrack.domain.usecase

import com.edutrack.domain.model.AttendanceStatus
import com.edutrack.domain.model.JustificationStatus
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.repository.AttendanceRepository
import com.edutrack.domain.repository.JustificationRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.SessionRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Caso de uso para aprobar o rechazar una solicitud de justificación académica.
 *
 * Permite revisión durante [SemesterStatus.ACTIVE] y [SemesterStatus.CLOSING_RECORDS],
 * bloqueando modificaciones si el semestre de la sesión ya pasó a estado [SemesterStatus.CLOSED].
 */
class ReviewJustificationUseCase @Inject constructor(
    private val justificationRepository: JustificationRepository,
    private val attendanceRepository: AttendanceRepository,
    private val sessionRepository: SessionRepository,
    private val semesterRepository: SemesterRepository
) {
    /**
     * Revisa la justificación [justificationId] asignando [newStatus] ([JustificationStatus.APPROVED] o [JustificationStatus.REJECTED]).
     */
    suspend operator fun invoke(
        justificationId: String,
        newStatus: JustificationStatus
    ): Result<Unit> {
        if (justificationId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador de la justificación no es válido."))
        }

        if (newStatus == JustificationStatus.PENDING) {
            return Result.failure(
                IllegalArgumentException("El nuevo estado de la revisión debe ser APROBADO o RECHAZADO.")
            )
        }

        val allJustifications = justificationRepository.getJustifications().first()
        val justification = allJustifications.find { it.id == justificationId }
            ?: return Result.failure(IllegalStateException("La justificación especificada no existe."))

        if (justification.status != JustificationStatus.PENDING) {
            return Result.failure(
                IllegalStateException("Solo se pueden revisar solicitudes en estado PENDIENTE.")
            )
        }

        val session = sessionRepository.getSessions().first().find { it.id == justification.sessionId }
        if (session != null) {
            val semester = semesterRepository.getSemesterById(session.semesterId)
            if (semester?.status == SemesterStatus.CLOSED) {
                return Result.failure(
                    IllegalStateException("No se pueden revisar justificaciones de un semestre cerrado.")
                )
            }
        }

        return try {
            justificationRepository.updateJustificationStatus(justificationId, newStatus)

            // Si fue aprobada, se actualiza el registro de asistencia a JUSTIFICADO
            if (newStatus == JustificationStatus.APPROVED) {
                attendanceRepository.updateAttendanceStatus(
                    attendanceId = justification.attendanceId,
                    status = AttendanceStatus.JUSTIFIED
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
