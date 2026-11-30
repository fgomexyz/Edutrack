package com.edutrack.presentation.state

import com.edutrack.domain.model.Semester

/**
 * Resumen operativo calculado para la barra de progreso de cierre de un período académico.
 *
 * @property semesterId Identificador del semestre evaluado.
 * @property totalCourses Cantidad de cursos asignados al semestre.
 * @property totalSessions Sesiones programadas o registradas en el semestre.
 * @property completedSessions Sesiones cerradas/completadas respecto al total.
 * @property totalAttendanceRecords Registros de asistencia capturados en las sesiones del semestre.
 * @property completionPercentage Porcentaje de avance de sesiones completadas (0..100).
 * @property daysRemainingToRecordsClose Días calendario restantes hasta `recordsCloseDate` (negativo si venció).
 * @property isRecordsOverdue `true` si ya expiró la fecha límite de cierre de actas sin pasar a `CLOSED`.
 * @property pendingJustificationsCount Cantidad de justificaciones en estado `PENDING` por revisar.
 */
data class SemesterProgressSummary(
    val semesterId: String,
    val totalCourses: Int = 0,
    val totalSessions: Int = 0,
    val completedSessions: Int = 0,
    val totalAttendanceRecords: Int = 0,
    val completionPercentage: Int = 0,
    val daysRemainingToRecordsClose: Long = 0L,
    val isRecordsOverdue: Boolean = false,
    val pendingJustificationsCount: Int = 0
)

/**
 * Estado observable para la gestión y consulta de semestres académicos.
 */
data class SemesterUiState(
    val semesters: List<Semester> = emptyList(),
    val currentSemester: Semester? = null,
    val activeSemester: Semester? = null,
    val progressBySemester: Map<String, SemesterProgressSummary> = emptyMap(),
    val operationState: UiState<String> = UiState.Idle,
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val error: String? = null,
    val userMessage: String? = null
)
