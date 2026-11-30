package com.edutrack.domain.usecase

import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.Session
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.repository.SessionRepository
import java.util.UUID
import javax.inject.Inject

/**
 * Caso de uso encargado de aperturar una nueva sesión de clase con código QR dinámico.
 *
 * Exige que el docente pertenezca al curso, que las coordenadas GPS (si existen) sean válidas
 * y que el semestre se encuentre estrictamente en estado [SemesterStatus.ACTIVE].
 */
class CreateSessionUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val courseRepository: CourseRepository,
    private val semesterRepository: SemesterRepository
) {
    /**
     * Genera el token QR dinámico, cierra sesiones activas previas del mismo curso y crea la nueva [Session].
     */
    suspend operator fun invoke(
        courseId: String,
        professorId: String,
        semesterId: String,
        durationMinutes: Int,
        startTime: Long = System.currentTimeMillis(),
        latitude: Double? = null,
        longitude: Double? = null,
        radiusMeters: Int? = 50
    ): Result<Session> {
        if (courseId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del curso no puede estar vacío."))
        }
        if (professorId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del profesor no puede estar vacío."))
        }
        if (semesterId.isBlank()) {
            return Result.failure(IllegalArgumentException("El identificador del semestre no puede estar vacío."))
        }
        if (durationMinutes <= 0) {
            return Result.failure(IllegalArgumentException("La duración de la sesión debe ser mayor a 0 minutos."))
        }

        // Validaciones de coordenadas GPS si fueron provistas
        if (latitude != null && (latitude < -90.0 || latitude > 90.0)) {
            return Result.failure(IllegalArgumentException("La latitud debe estar comprendida entre -90.0 y 90.0."))
        }
        if (longitude != null && (longitude < -180.0 || longitude > 180.0)) {
            return Result.failure(IllegalArgumentException("La longitud debe estar comprendida entre -180.0 y 180.0."))
        }
        if (radiusMeters != null && radiusMeters <= 0) {
            return Result.failure(IllegalArgumentException("El radio del aula debe ser mayor a 0 metros."))
        }

        val course = courseRepository.getCourseById(courseId)
            ?: return Result.failure(IllegalStateException("El curso especificado no existe."))

        if (course.professorId != professorId) {
            return Result.failure(IllegalStateException("El profesor no está autorizado para abrir sesiones en este curso."))
        }

        val semester = semesterRepository.getSemesterById(semesterId)
            ?: return Result.failure(IllegalStateException("El semestre especificado no existe."))

        if (semester.status == SemesterStatus.CLOSED) {
            return Result.failure(IllegalStateException("No se pueden abrir sesiones en un semestre cerrado."))
        }
        if (semester.status != SemesterStatus.ACTIVE) {
            return Result.failure(IllegalStateException("No se pueden abrir sesiones en un semestre no activo."))
        }

        // Si ya hay una sesión activa previa para este curso, la desactivamos antes de crear una nueva
        val activeSession = sessionRepository.getActiveSession(courseId)
        if (activeSession != null) {
            sessionRepository.updateSession(activeSession.copy(isActive = false))
        }

        val endTime = startTime + (durationMinutes * 60 * 1000L)
        val qrToken = "EDUTRACK-QR-${courseId}-${UUID.randomUUID()}-${startTime}"

        val session = Session(
            id = UUID.randomUUID().toString(),
            courseId = courseId,
            professorId = professorId,
            semesterId = semesterId,
            date = startTime,
            startTime = startTime,
            endTime = endTime,
            durationMinutes = durationMinutes,
            qrCode = qrToken,
            isActive = true,
            latitude = latitude,
            longitude = longitude,
            radiusMeters = radiusMeters ?: 50
        )

        return try {
            sessionRepository.createSession(session)
            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
