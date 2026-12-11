package com.edutrack.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.edutrack.domain.model.UserRole
import com.edutrack.presentation.ui.screens.AdminScreen
import com.edutrack.presentation.ui.screens.LoginScreen
import com.edutrack.presentation.ui.screens.ProfessorScreen
import com.edutrack.presentation.ui.screens.StudentScreen
import com.edutrack.presentation.viewmodel.AttendanceViewModel
import com.edutrack.presentation.viewmodel.AuthViewModel
import com.edutrack.presentation.viewmodel.CourseViewModel
import com.edutrack.presentation.viewmodel.EnrollmentViewModel
import com.edutrack.presentation.viewmodel.JustificationViewModel
import com.edutrack.presentation.viewmodel.ReportViewModel
import com.edutrack.presentation.viewmodel.SemesterViewModel
import com.edutrack.presentation.viewmodel.SessionViewModel
import com.edutrack.presentation.viewmodel.UserViewModel

@Composable
fun EduTrackNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val authUiState by authViewModel.uiState.collectAsState()

    // Redirección reactiva ante cambios en la sesión institucional
    LaunchedEffect(authUiState.currentUser) {
        val user = authUiState.currentUser
        if (user != null) {
            val targetRoute = when (user.role) {
                UserRole.STUDENT -> Screen.StudentDashboard.route
                UserRole.PROFESSOR -> Screen.ProfessorDashboard.route
                UserRole.ADMIN, UserRole.COORDINATOR -> Screen.AdminDashboard.route
            }
            if (navController.currentDestination?.route != targetRoute) {
                navController.navigate(targetRoute) {
                    popUpTo(Screen.Login.route) { inclusive = true }
                    launchSingleTop = true
                }
            }
        } else {
            if (navController.currentDestination?.route != Screen.Login.route) {
                navController.navigate(Screen.Login.route) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Login.route,
        modifier = modifier
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                authViewModel = authViewModel,
                onNavigateToDashboard = { user ->
                    val targetRoute = when (user.role) {
                        UserRole.STUDENT -> Screen.StudentDashboard.route
                        UserRole.PROFESSOR -> Screen.ProfessorDashboard.route
                        UserRole.ADMIN, UserRole.COORDINATOR -> Screen.AdminDashboard.route
                    }
                    if (navController.currentDestination?.route != targetRoute) {
                        navController.navigate(targetRoute) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(Screen.ProfessorDashboard.route) {
            val user = authUiState.currentUser
            if (user != null) {
                val courseViewModel: CourseViewModel = hiltViewModel()
                val sessionViewModel: SessionViewModel = hiltViewModel()
                val semesterViewModel: SemesterViewModel = hiltViewModel()

                ProfessorScreen(
                    currentUser = user,
                    authViewModel = authViewModel,
                    courseViewModel = courseViewModel,
                    sessionViewModel = sessionViewModel,
                    semesterViewModel = semesterViewModel,
                    onSignOut = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }

        composable(Screen.StudentDashboard.route) {
            val user = authUiState.currentUser
            if (user != null) {
                val attendanceViewModel: AttendanceViewModel = hiltViewModel()
                val justificationViewModel: JustificationViewModel = hiltViewModel()

                StudentScreen(
                    currentUser = user,
                    authViewModel = authViewModel,
                    attendanceViewModel = attendanceViewModel,
                    justificationViewModel = justificationViewModel,
                    onSignOut = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }

        composable(Screen.AdminDashboard.route) {
            val user = authUiState.currentUser
            if (user != null) {
                val courseViewModel: CourseViewModel = hiltViewModel()
                val enrollmentViewModel: EnrollmentViewModel = hiltViewModel()
                val semesterViewModel: SemesterViewModel = hiltViewModel()
                val justificationViewModel: JustificationViewModel = hiltViewModel()
                val reportViewModel: ReportViewModel = hiltViewModel()
                val userViewModel: UserViewModel = hiltViewModel()

                AdminScreen(
                    currentUser = user,
                    authViewModel = authViewModel,
                    courseViewModel = courseViewModel,
                    enrollmentViewModel = enrollmentViewModel,
                    semesterViewModel = semesterViewModel,
                    justificationViewModel = justificationViewModel,
                    reportViewModel = reportViewModel,
                    userViewModel = userViewModel,
                    onSignOut = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
