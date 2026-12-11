package com.edutrack.domain.usecase

import com.edutrack.domain.model.Attendance
import com.edutrack.domain.model.AttendanceStatus
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.repository.AttendanceRepository
import com.edutrack.domain.repository.EnrollmentRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.SessionRepository
import java.util.UUID
import javax.inject.Inject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Caso de uso encargado del registro de asistencia estudiantil mediante código QR dinámico.
 *
 * Valida las reglas de negocio institucionales, la vigencia del semestre asociado (bloqueando
 * escrituras en períodos [SemesterStatus.CLOSED]), la ventana temporal de la sesión, la matrícula
 * activa del estudiante, la unicidad del registro y la cercanía GPS opcional.
 */
class RegisterAttendanceUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val enrollmentRepository: EnrollmentRepository,
    private val attendanceRepository: AttendanceRepository,
    private val semesterRepository: SemesterRepository
) {
    /**
     * RF-08: Registro de asistencia validando estrictamente las reglas de negocio,
     * integridad histórica del semestre y comprobación opcional de coordenadas GPS.
     */
    suspend operator fun invoke(
        qrCode: String,
        studentId: String,
        studentLatitude: Double? = null,
        studentLongitude: Double? = null,
        currentTimestamp: Long = System.currentTimeMillis()
    ): Result<Attendance> {
        val trimmedQr = qrCode.trim()
        val trimmedStudentId = studentId.trim()

        if (trimmedQr.isBlank()) {
            return Result.failure(IllegalArgumentException("El código QR no puede estar vacío."))
        }
        if (trimmedStudentId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del estudiante no puede estar vacío."))
        }

        // Regla 1: Que el código QR sea válido y corresponda a una sesión real (consulta directa al servidor)
        val session = try {
            sessionRepository.getSessionByQrCode(trimmedQr)
        } catch (error: Exception) {
            return Result.failure(error)
        } ?: return Result.failure(
            IllegalStateException("Código QR inválido: no corresponde a ninguna sesión académica registrada.")
        )

        // Regla de integridad histórica: el semestre de la sesión no debe estar cerrado
        val semester = semesterRepository.getSemesterById(session.semesterId)
        if (semester?.status == SemesterStatus.CLOSED) {
            return Result.failure(
                IllegalStateException("No se pueden registrar asistencias en un semestre cerrado.")
            )
        }

        // Regla 2: Que la sesión exista y permanezca activa (dentro de la ventana temporal)
        if (!session.isActive) {
            return Result.failure(
                IllegalStateException("La sesión de clase ha sido finalizada o no se encuentra activa.")
            )
        }

        if (currentTimestamp < session.startTime) {
            return Result.failure(
                IllegalStateException("La sesión de clase aún no ha comenzado.")
            )
        }

        if (currentTimestamp > session.endTime) {
            // Se intenta cerrar la sesión si expiró, pero un estudiante no tiene permiso
            // en Firestore para escribir `sessions`, por lo que no debe tapar el mensaje real.
            runCatching { sessionRepository.updateSession(session.copy(isActive = false)) }
            return Result.failure(
                IllegalStateException("La ventana temporal para el registro de asistencia ha expirado.")
            )
        }

        // Regla 3: Que el estudiante esté formalmente matriculado en el curso
        val studentEnrollments = try {
            enrollmentRepository.getEnrollmentsByStudentOnce(trimmedStudentId)
        } catch (error: Exception) {
            return Result.failure(error)
        }
        val isEnrolled = studentEnrollments.any {
            it.courseId == session.courseId && it.status == EnrollmentStatus.ACTIVE
        }
        if (!isEnrolled) {
            return Result.failure(
                IllegalStateException("El estudiante no se encuentra formalmente matriculado en este curso.")
            )
        }

        // Regla 4: Que NO exista un registro previo de asistencia para ese estudiante en esa sesión
        val existingAttendance = try {
            attendanceRepository.getAttendanceByStudentAndSession(
                studentId = trimmedStudentId,
                sessionId = session.id
            )
        } catch (error: Exception) {
            return Result.failure(error)
        }
        if (existingAttendance != null) {
            return Result.failure(
                IllegalStateException("Ya existe un registro previo de asistencia para este estudiante en esta sesión.")
            )
        }

        // Validación opcional de coordenadas GPS si el aula tiene geolocalización configurada
        if (session.latitude != null && session.longitude != null && session.radiusMeters != null) {
            if (studentLatitude == null || studentLongitude == null) {
                return Result.failure(
                    IllegalStateException("Esta sesión requiere validación de ubicación GPS. Active la localización de su dispositivo.")
                )
            }
            val distanceMeters = calculateDistance(
                lat1 = session.latitude,
                lon1 = session.longitude,
                lat2 = studentLatitude,
                lon2 = studentLongitude
            )
            if (distanceMeters > session.radiusMeters) {
                return Result.failure(
                    IllegalStateException(
                        "Ubicación fuera del rango permitido del aula (distancia aproximada: ${distanceMeters.toInt()}m, radio permitido: ${session.radiusMeters}m)."
                    )
                )
            }
        }

        // Regla 5: Determinar estatus (PRESENT vs LATE) y registrar asistencia
        val lateThresholdMillis = 15 * 60 * 1000L // 15 minutos de tolerancia
        val attendanceStatus = if (currentTimestamp > session.startTime + lateThresholdMillis) {
            AttendanceStatus.LATE
        } else {
            AttendanceStatus.PRESENT
        }

        val attendance = Attendance(
            id = UUID.nameUUIDFromBytes(
                "${session.id}\u0000$trimmedStudentId".toByteArray(Charsets.UTF_8)
            ).toString(),
            sessionId = session.id,
            studentId = trimmedStudentId,
            timestamp = currentTimestamp,
            status = attendanceStatus
        )

        return try {
            attendanceRepository.registerAttendance(attendance)
            Result.success(attendance)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusMeters = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusMeters * c
    }
}
