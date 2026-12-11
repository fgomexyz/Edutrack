package com.edutrack.presentation.state

import com.edutrack.domain.model.Attendance
import com.edutrack.domain.model.Coordinates

data class AttendanceUiState(
    val attendanceList: List<Attendance> = emptyList(),
    val lastRegisteredAttendance: Attendance? = null,
    val isLoading: Boolean = false,
    val isRegistering: Boolean = false,
    val currentLocation: Coordinates? = null,
    val isLocating: Boolean = false,
    val locationError: String? = null,
    val error: String? = null,
    val successMessage: String? = null
)
