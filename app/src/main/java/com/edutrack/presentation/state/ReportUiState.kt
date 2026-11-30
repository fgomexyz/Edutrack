package com.edutrack.presentation.state

import com.edutrack.domain.model.AcademicReport
import com.edutrack.domain.model.CourseAttendanceReport
import com.edutrack.domain.model.Semester

/**
 * Estado observable para reportes de asistencia consolidados por semestre.
 */
data class ReportUiState(
    val academicReport: AcademicReport? = null,
    val selectedCourseReport: CourseAttendanceReport? = null,
    val selectedSemester: Semester? = null,
    val isHistoricalReadOnly: Boolean = false,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val isSeedingTestBench: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)
