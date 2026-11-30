package com.edutrack.presentation.state

import com.edutrack.domain.model.Attendance

data class AttendanceUiState(
    val attendanceList: List<Attendance> = emptyList(),
    val lastRegisteredAttendance: Attendance? = null,
    val isLoading: Boolean = false,
    val isRegistering: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)
