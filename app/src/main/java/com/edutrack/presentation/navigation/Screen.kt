package com.edutrack.presentation.navigation

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object ProfessorDashboard : Screen("professor_dashboard")
    data object StudentDashboard : Screen("student_dashboard")
    data object AdminDashboard : Screen("admin_dashboard")
}
