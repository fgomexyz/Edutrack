package com.edutrack.presentation.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edutrack.BuildConfig
import com.edutrack.domain.model.Course
import com.edutrack.domain.model.Enrollment
import com.edutrack.domain.model.EnrollmentStatus
import com.edutrack.domain.model.JustificationStatus
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserInvitation
import com.edutrack.domain.model.UserRole
import com.edutrack.presentation.state.CourseUiState
import com.edutrack.presentation.state.EnrollmentUiState
import com.edutrack.presentation.ui.components.AdminErrorBanner
import com.edutrack.presentation.ui.components.ExportUtils
import com.edutrack.presentation.ui.components.GlobalSemesterSelector
import com.edutrack.presentation.ui.components.HistoricalModeBanner
import com.edutrack.presentation.viewmodel.AuthViewModel
import com.edutrack.presentation.viewmodel.CourseViewModel
import com.edutrack.presentation.viewmodel.EnrollmentViewModel
import com.edutrack.presentation.viewmodel.JustificationViewModel
import com.edutrack.presentation.viewmodel.ReportViewModel
import com.edutrack.presentation.viewmodel.SemesterViewModel
import com.edutrack.presentation.viewmodel.UserViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Pantalla principal del rol Administrador / Coordinador Académico.
 *
 * Incluye un selector global de semestre en la barra superior que filtra reactivamente
 * cursos, reportes y progreso de cierre, activando el banner de modo consulta histórica
 * cuando el período seleccionado está [com.edutrack.domain.model.SemesterStatus.CLOSED].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    currentUser: User,
    authViewModel: AuthViewModel,
    courseViewModel: CourseViewModel,
    enrollmentViewModel: EnrollmentViewModel,
    semesterViewModel: SemesterViewModel,
    justificationViewModel: JustificationViewModel,
    reportViewModel: ReportViewModel,
    userViewModel: UserViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedBottomNavIndex by remember { mutableIntStateOf(4) } // Inicia en Dashboard
    var dashboardTab by remember { mutableIntStateOf(0) }
    var selectedCoursesTab by remember { mutableIntStateOf(0) }

    val courseUiState by courseViewModel.uiState.collectAsState()
    val enrollmentUiState by enrollmentViewModel.uiState.collectAsState()
    val semesterUiState by semesterViewModel.uiState.collectAsState()
    val justificationUiState by justificationViewModel.uiState.collectAsState()
    val reportUiState by reportViewModel.uiState.collectAsState()
    val userUiState by userViewModel.uiState.collectAsState()

    var showProfileModal by remember { mutableStateOf(false) }

    // Modales de creación y edición
    var showCreateCourseDialog by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<Course?>(null) }
    var showCreateEnrollmentDialog by remember { mutableStateOf(false) }
    var showBulkEnrollmentDialog by remember { mutableStateOf(false) }
    var editingEnrollment by remember { mutableStateOf<Enrollment?>(null) }
    var enrollmentCourseFilterId by remember { mutableStateOf<String?>(null) }
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<User?>(null) }
    var showOpenSemesterDialog by remember { mutableStateOf(false) }

    val isHistoricalReadOnly = semesterUiState.currentSemester?.isReadOnly == true
    val isCoordinator = currentUser.role == UserRole.COORDINATOR
    val canManageEnrollments = isCoordinator && !isHistoricalReadOnly

    LaunchedEffect(semesterUiState.currentSemester?.id) {
        enrollmentCourseFilterId = null
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (currentUser.role == UserRole.COORDINATOR) {
                                "Panel Coordinador"
                            } else {
                                "Panel Administrador"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = currentUser.name.ifBlank { currentUser.email },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    GlobalSemesterSelector(
                        semesters = semesterUiState.semesters,
                        selectedSemester = semesterUiState.currentSemester,
                        onSelectSemester = { semesterViewModel.selectSemester(it) },
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    IconButton(onClick = { showProfileModal = true }) {
                        Icon(Icons.Default.Person, contentDescription = "Perfil")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedBottomNavIndex == 0,
                    onClick = { selectedBottomNavIndex = 0 },
                    icon = { Icon(Icons.Default.School, contentDescription = "Cursos") },
                    label = { Text("Cursos") }
                )
                NavigationBarItem(
                    selected = selectedBottomNavIndex == 1,
                    onClick = { selectedBottomNavIndex = 1 },
                    icon = {
                        Icon(
                            if (isCoordinator) Icons.Default.AssignmentInd else Icons.Default.Person,
                            contentDescription = if (isCoordinator) "Matrículas" else "Profesores"
                        )
                    },
                    label = { Text(if (isCoordinator) "Matrículas" else "Profesores") }
                )
                NavigationBarItem(
                    selected = selectedBottomNavIndex == 2,
                    onClick = { selectedBottomNavIndex = 2 },
                    icon = { Icon(Icons.Default.Group, contentDescription = "Usuarios") },
                    label = { Text("Usuarios") }
                )
                NavigationBarItem(
                    selected = selectedBottomNavIndex == 3,
                    onClick = { selectedBottomNavIndex = 3 },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Semestres") },
                    label = { Text("Semestres") }
                )
                NavigationBarItem(
                    selected = selectedBottomNavIndex == 4,
                    onClick = { selectedBottomNavIndex = 4 },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                    label = { Text("Dashboard") }
                )
            }
        },
        floatingActionButton = {
            when (selectedBottomNavIndex) {
                0 -> if ((selectedCoursesTab == 0 && !isHistoricalReadOnly) || (selectedCoursesTab == 1 && canManageEnrollments)) {
                    FloatingActionButton(
                        onClick = {
                            if (selectedCoursesTab == 0) {
                                showCreateCourseDialog = true
                            } else {
                                enrollmentViewModel.clearMessages()
                                showCreateEnrollmentDialog = true
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = if (selectedCoursesTab == 0) {
                                "Crear Curso"
                            } else {
                                "Matricular estudiante"
                            }
                        )
                    }
                }
                1 -> if (canManageEnrollments) {
                    FloatingActionButton(
                        onClick = {
                            enrollmentViewModel.clearMessages()
                            showCreateEnrollmentDialog = true
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Matricular estudiante")
                    }
                }
                3 -> FloatingActionButton(onClick = { showOpenSemesterDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Aperturar Semestre")
                }
                2 -> FloatingActionButton(
                    onClick = {
                        userViewModel.clearMessages()
                        showCreateUserDialog = true
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Crear usuario")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            HistoricalModeBanner(semester = semesterUiState.currentSemester)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val renderEnrollmentsPanel: @Composable () -> Unit = {
                    EnrollmentsAdminSection(
                        enrollmentUiState = enrollmentUiState,
                        courses = courseUiState.courses,
                        students = userUiState.users.filter { it.role == UserRole.STUDENT },
                        usersById = userUiState.users.associateBy { it.id },
                        semesters = semesterUiState.semesters,
                        selectedCourseFilterId = enrollmentCourseFilterId,
                        isHistoricalReadOnly = isHistoricalReadOnly,
                        canManageEnrollments = canManageEnrollments,
                        onSelectCourseFilter = { enrollmentCourseFilterId = it },
                        onOpenCreateEnrollment = {
                            enrollmentViewModel.clearMessages()
                            showCreateEnrollmentDialog = true
                        },
                        onOpenBulkEnrollment = {
                            enrollmentViewModel.clearMessages()
                            showBulkEnrollmentDialog = true
                        },
                        onEditEnrollment = { enrollment ->
                            enrollmentViewModel.clearMessages()
                            editingEnrollment = enrollment
                        },
                        onRetry = { enrollmentViewModel.loadEnrollments() },
                        onUpdateEnrollmentStatus = { enrollment, nextStatus ->
                            enrollmentViewModel.updateEnrollment(
                                enrollment.copy(status = nextStatus),
                                currentUser.role
                            )
                        },
                        onDeleteEnrollment = {
                            enrollmentViewModel.deleteEnrollment(it, currentUser.role)
                        },
                        onClearMessage = { enrollmentViewModel.clearMessages() }
                    )
                }

                when (selectedBottomNavIndex) {
                    0 -> Column(modifier = Modifier.fillMaxSize()) {
                        PrimaryTabRow(selectedTabIndex = selectedCoursesTab) {
                            Tab(
                                selected = selectedCoursesTab == 0,
                                onClick = { selectedCoursesTab = 0 },
                                text = { Text("Cursos") }
                            )
                            Tab(
                                selected = selectedCoursesTab == 1,
                                onClick = { selectedCoursesTab = 1 },
                                text = { Text("Matrículas") }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            if (selectedCoursesTab == 0) {
                                CoursesAdminSection(
                                    courseUiState = courseUiState,
                                    selectedSemesterName = semesterUiState.currentSemester?.name,
                                    enrollmentCountByCourse = enrollmentUiState.enrollments
                                        .filter { it.status == EnrollmentStatus.ACTIVE }
                                        .groupingBy { it.courseId }
                                        .eachCount(),
                                    onOpenCourseEnrollments = if (isCoordinator) {
                                        { course ->
                                            enrollmentCourseFilterId = course.id
                                            selectedBottomNavIndex = 1
                                        }
                                    } else {
                                        null
                                    },
                                    onToggleShowAll = { courseViewModel.setShowAllSemesters(it) },
                                    onClearMessage = { courseViewModel.clearMessages() },
                                    onRetry = { courseViewModel.loadCourses() },
                                    onEditCourse = { editingCourse = it },
                                    onDeleteCourse = { courseViewModel.deleteCourse(it) }
                                )
                            } else {
                                renderEnrollmentsPanel()
                            }
                        }
                    }
                    1 -> if (isCoordinator) {
                        renderEnrollmentsPanel()
                    } else {
                        ProfessorsAdminSection(
                            users = userUiState.users,
                            isLoading = userUiState.isLoading,
                            error = userUiState.error,
                            onRetry = { userViewModel.loadUsers() }
                        )
                    }
                    2 -> UsersAdminSection(
                        users = userUiState.users.ifEmpty { listOf(currentUser) },
                        currentUser = currentUser,
                        isLoading = userUiState.isLoading,
                        isActionLoading = userUiState.isActionLoading,
                        userMessage = userUiState.userMessage,
                        error = userUiState.error,
                        onRetry = { userViewModel.loadUsers() },
                        onClearMessage = { userViewModel.clearMessages() },
                        onEditUser = {
                            userViewModel.clearMessages()
                            editingUser = it
                        },
                        onDeleteUser = { target ->
                            userViewModel.deleteUser(
                                userId = target.id,
                                currentUserId = currentUser.id,
                                targetRole = target.role,
                                actorRole = currentUser.role
                            )
                        }
                    )
                    3 -> SemesterScreen(
                        semesterUiState = semesterUiState,
                        onRetry = { semesterViewModel.loadSemesters() },
                        onOpenSemesterFromPrevious = { newSemester, sourceId ->
                            semesterViewModel.openSemesterFromPrevious(newSemester, sourceId)
                        },
                        onUpdateSemester = { semester ->
                            semesterViewModel.updateSemester(semester)
                        },
                        onTransitionStatus = { semester, newStatus ->
                            semesterViewModel.transitionSemesterStatus(semester, newStatus)
                        },
                        onDeleteSemester = { semesterViewModel.deleteSemester(it) },
                        onNavigateToJustifications = {
                            dashboardTab = 1
                            selectedBottomNavIndex = 4
                        },
                        onDismissOperationState = { semesterViewModel.resetOperationState() },
                        showOpenDialogExternal = showOpenSemesterDialog,
                        onDismissExternalDialog = { showOpenSemesterDialog = false }
                    )
                    4 -> DashboardAdminSection(
                        reportUiState = reportUiState,
                        justificationUiState = justificationUiState,
                        selectedTab = dashboardTab,
                        onSelectTab = { dashboardTab = it },
                        onRetryReport = { reportViewModel.loadCurrentSemesterReport() },
                        onRetryJustifications = { justificationViewModel.loadJustifications() },
                        onSeedTestBench = { reportViewModel.seedMetricsTestBench() },
                        onClearTestBench = { reportViewModel.clearMetricsTestBench() },
                        onClearReportMessages = { reportViewModel.clearMessages() },
                        onExportPdf = {
                            reportUiState.academicReport?.let { report ->
                                val semesterLabel = semesterUiState.currentSemester?.name.orEmpty()
                                val uri = ExportUtils.exportToPdf(context, report, semesterLabel)
                                uri?.let {
                                    ExportUtils.openSavedFile(context, it, "application/pdf")
                                }
                            }
                        },
                        onExportExcel = {
                            reportUiState.academicReport?.let { report ->
                                val semesterLabel = semesterUiState.currentSemester?.name.orEmpty()
                                val uri = ExportUtils.exportToExcel(context, report, semesterLabel)
                                uri?.let {
                                    ExportUtils.openSavedFile(
                                        context, it,
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                    )
                                }
                            }
                        },
                        onApproveJustification = { justificationId ->
                            justificationViewModel.reviewJustification(justificationId, JustificationStatus.APPROVED)
                            reportViewModel.loadCurrentSemesterReport()
                        },
                        onRejectJustification = { justificationId ->
                            justificationViewModel.reviewJustification(justificationId, JustificationStatus.REJECTED)
                            reportViewModel.loadCurrentSemesterReport()
                        }
                    )
                }
            }
        }
    }

    // Modal Crear o Editar Curso
    if ((showCreateCourseDialog || editingCourse != null) && !isHistoricalReadOnly) {
        val availableProfessors = userUiState.users.filter { it.role == UserRole.PROFESSOR }
        val courseToEdit = editingCourse
        val targetSemesterId = courseToEdit?.semesterId ?: semesterUiState.currentSemester?.id.orEmpty()
        val targetSemesterName = semesterUiState.semesters
            .firstOrNull { it.id == targetSemesterId }
            ?.name
            ?: semesterUiState.currentSemester?.name
            ?: "Sin semestre"
        CreateCourseDialog(
            activeSemesterId = targetSemesterId,
            activeSemesterName = targetSemesterName,
            availableProfessors = availableProfessors,
            initialCourse = courseToEdit,
            onDismiss = {
                showCreateCourseDialog = false
                editingCourse = null
            },
            onConfirm = { course ->
                if (courseToEdit == null) {
                    courseViewModel.createCourse(course)
                    showCreateCourseDialog = false
                } else {
                    courseViewModel.updateCourse(course)
                    editingCourse = null
                }
            }
        )
    }

    LaunchedEffect(enrollmentUiState.userMessage) {
        if (enrollmentUiState.userMessage != null) {
            showCreateEnrollmentDialog = false
            showBulkEnrollmentDialog = false
            editingEnrollment = null
        }
    }

    val writableEnrollmentCourses = courseUiState.courses.filter { course ->
        semesterUiState.semesters
            .firstOrNull { it.id == course.semesterId }
            ?.status != SemesterStatus.CLOSED
    }
    val enrollmentStudents = userUiState.users.filter { it.role == UserRole.STUDENT }

    if (showCreateEnrollmentDialog && canManageEnrollments) {
        CreateEnrollmentDialog(
            courses = writableEnrollmentCourses,
            students = enrollmentStudents,
            initialCourseId = enrollmentCourseFilterId,
            error = enrollmentUiState.error,
            isSubmitting = enrollmentUiState.isActionLoading,
            onDismiss = {
                showCreateEnrollmentDialog = false
                enrollmentViewModel.clearMessages()
            },
            onConfirm = { student, course ->
                enrollmentViewModel.enrollStudent(
                    enrollment = Enrollment(
                        id = UUID.randomUUID().toString(),
                        studentId = student.id,
                        courseId = course.id,
                        semesterId = course.semesterId,
                        enrollmentDate = System.currentTimeMillis(),
                        status = EnrollmentStatus.ACTIVE
                    ),
                    actorRole = currentUser.role
                )
            }
        )
    }

    if (showBulkEnrollmentDialog && canManageEnrollments) {
        BulkEnrollmentDialog(
            courses = writableEnrollmentCourses,
            students = enrollmentStudents,
            existingEnrollments = enrollmentUiState.enrollments,
            initialCourseId = enrollmentCourseFilterId,
            error = enrollmentUiState.error,
            isSubmitting = enrollmentUiState.isActionLoading,
            onDismiss = {
                showBulkEnrollmentDialog = false
                enrollmentViewModel.clearMessages()
            },
            onConfirm = { studentIds, course ->
                enrollmentViewModel.enrollStudentsBatch(
                    studentIds = studentIds,
                    courseId = course.id,
                    courseName = "${course.code} - ${course.name}",
                    actorRole = currentUser.role
                )
            }
        )
    }

    editingEnrollment?.let { targetEnrollment ->
        if (canManageEnrollments) {
            EditEnrollmentDialog(
                enrollment = targetEnrollment,
                student = userUiState.users.firstOrNull { it.id == targetEnrollment.studentId },
                courses = writableEnrollmentCourses,
                semesters = semesterUiState.semesters,
                error = enrollmentUiState.error,
                isSubmitting = enrollmentUiState.isActionLoading,
                onDismiss = {
                    editingEnrollment = null
                    enrollmentViewModel.clearMessages()
                },
                onConfirm = { updatedEnrollment ->
                    enrollmentViewModel.updateEnrollment(
                        enrollment = updatedEnrollment,
                        actorRole = currentUser.role
                    )
                }
            )
        }
    }

    if (showCreateUserDialog) {
        CreateManagedUserDialog(
            invitation = userUiState.createdInvitation,
            error = userUiState.error,
            isSubmitting = userUiState.isActionLoading,
            canCreateCoordinator = currentUser.role == UserRole.ADMIN,
            onDismiss = {
                showCreateUserDialog = false
                userViewModel.clearMessages()
            },
            onCreate = { name, email, role ->
                userViewModel.createManagedUser(email, name, role)
            },
            onCopyInvitation = { invitation ->
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                if (clipboard == null) {
                    Toast.makeText(context, "No se pudo acceder al portapapeles.", Toast.LENGTH_LONG).show()
                } else {
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText("Invitación EduTrack", invitation.passwordResetLink)
                    )
                    Toast.makeText(context, "Enlace copiado.", Toast.LENGTH_SHORT).show()
                }
            },
            onShareInvitation = { invitation ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(invitation.user.email))
                    putExtra(Intent.EXTRA_SUBJECT, "Activa tu cuenta de EduTrack")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Hola ${invitation.user.name}, usa este enlace para establecer la contraseña de tu cuenta de EduTrack:\n\n${invitation.passwordResetLink}"
                    )
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, "Compartir invitación")
                )
            }
        )
    }

    editingUser?.let { targetUser ->
        EditUserDialog(
            user = targetUser,
            canAssignAdmin = currentUser.role == UserRole.ADMIN,
            isSubmitting = userUiState.isActionLoading,
            onDismiss = { editingUser = null },
            onConfirm = { updated ->
                userViewModel.updateUser(
                    user = updated,
                    currentUserId = currentUser.id,
                    actorRole = currentUser.role
                )
                editingUser = null
            }
        )
    }

    // Modal Perfil
    if (showProfileModal) {
        ProfileDialog(
            user = currentUser,
            onDismiss = { showProfileModal = false },
            onSignOut = {
                showProfileModal = false
                onSignOut()
                authViewModel.signOut()
            }
        )
    }
}

// -------------------------------------------------------------
// SECCIÓN 1: CURSOS
// -------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoursesAdminSection(
    courseUiState: CourseUiState,
    selectedSemesterName: String?,
    enrollmentCountByCourse: Map<String, Int> = emptyMap(),
    onOpenCourseEnrollments: ((Course) -> Unit)? = null,
    onToggleShowAll: (Boolean) -> Unit,
    onClearMessage: () -> Unit,
    onRetry: () -> Unit,
    onEditCourse: (Course) -> Unit,
    onDeleteCourse: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredCourses = courseUiState.courses.filter {
        it.name.contains(searchQuery, ignoreCase = true) || it.code.contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Buscar cursos por nombre o código") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = !courseUiState.showAllSemesters,
                onClick = { onToggleShowAll(false) },
                label = {
                    Text(
                        text = "Semestre ${selectedSemesterName ?: "actual"}",
                        fontSize = 11.sp
                    )
                }
            )
            FilterChip(
                selected = courseUiState.showAllSemesters,
                onClick = { onToggleShowAll(true) },
                label = {
                    Text(
                        text = "Todos los cursos (${courseUiState.allCoursesCount})",
                        fontSize = 11.sp
                    )
                }
            )
        }

        courseUiState.userMessage?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, color = Color(0xFF2E7D32), fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = onClearMessage) { Text("OK") }
                }
            }
        }

        if (courseUiState.error != null) {
            Spacer(modifier = Modifier.height(10.dp))
            AdminErrorBanner(error = courseUiState.error, onRetry = onRetry)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (courseUiState.isLoading && courseUiState.courses.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (filteredCourses.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No hay cursos registrados en este semestre.", color = Color.Gray)
                    if (!courseUiState.showAllSemesters && courseUiState.allCoursesCount > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { onToggleShowAll(true) }) {
                            Text("Ver todos los cursos (${courseUiState.allCoursesCount})")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(filteredCourses) { course ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(course.code, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                                Text(course.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text("Créditos: ${course.credits} | Horario: ${course.schedule.ifBlank { "Sin asignar" }}", fontSize = 12.sp, color = Color.Gray)
                                if (courseUiState.showAllSemesters) {
                                    Text(
                                        text = "Semestre: ${course.semesterId.ifBlank { "Sin asignar" }}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (onOpenCourseEnrollments != null) {
                                    val enrolledCount = enrollmentCountByCourse[course.id] ?: 0
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = { onOpenCourseEnrollments(course) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 32.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.AssignmentInd,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Matrículas ($enrolledCount)", fontSize = 12.sp)
                                    }
                                }
                            }
                            if (!courseUiState.isHistoricalReadOnly) {
                                Row {
                                    IconButton(onClick = { onEditCourse(course) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onDeleteCourse(course.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EnrollmentsAdminSection(
    enrollmentUiState: EnrollmentUiState,
    courses: List<Course>,
    students: List<User>,
    usersById: Map<String, User>,
    semesters: List<Semester>,
    selectedCourseFilterId: String?,
    isHistoricalReadOnly: Boolean,
    canManageEnrollments: Boolean,
    onSelectCourseFilter: (String?) -> Unit,
    onOpenCreateEnrollment: () -> Unit,
    onOpenBulkEnrollment: () -> Unit,
    onEditEnrollment: (Enrollment) -> Unit,
    onRetry: () -> Unit,
    onUpdateEnrollmentStatus: (Enrollment, EnrollmentStatus) -> Unit,
    onDeleteEnrollment: (String) -> Unit,
    onClearMessage: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf<EnrollmentStatus?>(null) }
    var courseFilterExpanded by remember { mutableStateOf(false) }
    var enrollmentPendingDelete by remember { mutableStateOf<Enrollment?>(null) }

    val coursesById = remember(courses) { courses.associateBy { it.id } }
    val semestersById = remember(semesters) { semesters.associateBy { it.id } }
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    val activeCount = enrollmentUiState.enrollments.count { it.status == EnrollmentStatus.ACTIVE }
    val withdrawnCount = enrollmentUiState.enrollments.count { it.status == EnrollmentStatus.WITHDRAWN }
    val completedCount = enrollmentUiState.enrollments.count { it.status == EnrollmentStatus.COMPLETED }

    val filteredEnrollments = enrollmentUiState.enrollments.filter { enrollment ->
        val matchesCourse = selectedCourseFilterId == null || enrollment.courseId == selectedCourseFilterId
        val matchesStatus = selectedStatusFilter == null || enrollment.status == selectedStatusFilter
        val student = usersById[enrollment.studentId]
        val course = coursesById[enrollment.courseId]
        val query = searchQuery.trim()
        val matchesQuery = query.isEmpty() ||
            student?.name?.contains(query, ignoreCase = true) == true ||
            student?.email?.contains(query, ignoreCase = true) == true ||
            course?.name?.contains(query, ignoreCase = true) == true ||
            course?.code?.contains(query, ignoreCase = true) == true
        matchesCourse && matchesStatus && matchesQuery
    }

    val statusScrollState = rememberScrollState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 84.dp)
    ) {
        item(key = "header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = when {
                        isHistoricalReadOnly -> "Matrículas del semestre (solo lectura)"
                        !canManageEnrollments -> "Matrículas del semestre (solo consulta)"
                        else -> "Panel de Matrículas"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Text(
                    text = if (canManageEnrollments) {
                        "Desliza para explorar estudiantes o filtra por nombre y curso"
                    } else {
                        "La gestión de matrículas corresponde a Coordinación"
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (canManageEnrollments) {
            item(key = "actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenCreateEnrollment,
                        enabled = !enrollmentUiState.isActionLoading && courses.isNotEmpty() && students.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Matricular", fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenBulkEnrollment,
                        enabled = !enrollmentUiState.isActionLoading && courses.isNotEmpty() && students.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Grupal", fontSize = 13.sp)
                    }
                }
            }
        }

        item(key = "kpis") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EnrollmentKpiCard(
                    label = "Activas",
                    count = activeCount,
                    accentColor = Color(0xFF2E7D32),
                    containerColor = Color(0xFFE8F5E9),
                    modifier = Modifier.weight(1f)
                )
                EnrollmentKpiCard(
                    label = "Retiradas",
                    count = withdrawnCount,
                    accentColor = Color(0xFFC62828),
                    containerColor = Color(0xFFFFEBEE),
                    modifier = Modifier.weight(1f)
                )
                EnrollmentKpiCard(
                    label = "Completadas",
                    count = completedCount,
                    accentColor = Color(0xFF1565C0),
                    containerColor = Color(0xFFE3F2FD),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "controls") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Buscar estudiante o curso") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                ExposedDropdownMenuBox(
                    expanded = courseFilterExpanded,
                    onExpandedChange = { courseFilterExpanded = !courseFilterExpanded }
                ) {
                    val selectedCourse = selectedCourseFilterId?.let { coursesById[it] }
                    OutlinedTextField(
                        value = selectedCourse?.let { "${it.code} - ${it.name}" } ?: "Todos los cursos",
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = { Text("Filtrar por curso") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseFilterExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = courseFilterExpanded,
                        onDismissRequest = { courseFilterExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Todos los cursos") },
                            onClick = {
                                onSelectCourseFilter(null)
                                courseFilterExpanded = false
                            }
                        )
                        courses.forEach { course ->
                            DropdownMenuItem(
                                text = { Text("${course.code} - ${course.name}") },
                                onClick = {
                                    onSelectCourseFilter(course.id)
                                    courseFilterExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(statusScrollState),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedStatusFilter == null,
                        onClick = { selectedStatusFilter = null },
                        label = { Text("Todas (${enrollmentUiState.enrollments.size})", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = selectedStatusFilter == EnrollmentStatus.ACTIVE,
                        onClick = { selectedStatusFilter = EnrollmentStatus.ACTIVE },
                        label = { Text("Activas ($activeCount)", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = selectedStatusFilter == EnrollmentStatus.WITHDRAWN,
                        onClick = { selectedStatusFilter = EnrollmentStatus.WITHDRAWN },
                        label = { Text("Retiradas ($withdrawnCount)", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = selectedStatusFilter == EnrollmentStatus.COMPLETED,
                        onClick = { selectedStatusFilter = EnrollmentStatus.COMPLETED },
                        label = { Text("Completadas ($completedCount)", fontSize = 11.sp) }
                    )
                }

                Text(
                    text = "Mostrando ${filteredEnrollments.size} de ${enrollmentUiState.enrollments.size} matrículas",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        enrollmentUiState.userMessage?.let { message ->
            item(key = "user_message") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = message,
                            color = Color(0xFF2E7D32),
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearMessage) { Text("OK") }
                    }
                }
            }
        }

        enrollmentUiState.error?.let { error ->
            item(key = "error_banner") {
                AdminErrorBanner(error = error, onRetry = onRetry)
            }
        }

        if (enrollmentUiState.isLoading && enrollmentUiState.enrollments.isEmpty()) {
            item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (filteredEnrollments.isEmpty()) {
            item(key = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            enrollmentUiState.enrollments.isNotEmpty() ->
                                "No hay matrículas que coincidan con los filtros actuales."
                            canManageEnrollments ->
                                "Todavía no hay estudiantes matriculados en este semestre. Usa Matricular o Grupal para empezar."
                            else ->
                                "Todavía no hay estudiantes matriculados en este semestre. Solo Coordinación puede registrar matrículas."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredEnrollments, key = { it.id }) { enrollment ->
                val student = usersById[enrollment.studentId]
                val course = coursesById[enrollment.courseId]
                val semesterName = semestersById[enrollment.semesterId]?.name ?: enrollment.semesterId
                val (statusLabel, statusBg, statusFg) = when (enrollment.status) {
                    EnrollmentStatus.ACTIVE -> Triple("Activa", Color(0xFFE8F5E9), Color(0xFF2E7D32))
                    EnrollmentStatus.WITHDRAWN -> Triple("Retirada", Color(0xFFFFEBEE), Color(0xFFC62828))
                    EnrollmentStatus.COMPLETED -> Triple("Completada", Color(0xFFE3F2FD), Color(0xFF1565C0))
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    student?.name?.ifBlank { student.email }
                                        ?: "Estudiante ${enrollment.studentId.take(10)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                student?.email?.takeIf { it.isNotBlank() }?.let { email ->
                                    Text(
                                        text = email,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .background(statusBg, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = statusLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusFg
                                )
                            }
                        }

                        Text(
                            text = course?.let { "${it.code} - ${it.name}" }
                                ?: "Curso ${enrollment.courseId}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Semestre: $semesterName · Registro: ${dateFormatter.format(Date(enrollment.enrollmentDate))}",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )

                        if (canManageEnrollments) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { onEditEnrollment(enrollment) },
                                    enabled = !enrollmentUiState.isActionLoading
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Editar", fontSize = 12.sp)
                                }
                                val toggleTarget = if (enrollment.status == EnrollmentStatus.ACTIVE) {
                                    EnrollmentStatus.WITHDRAWN
                                } else {
                                    EnrollmentStatus.ACTIVE
                                }
                                TextButton(
                                    onClick = { onUpdateEnrollmentStatus(enrollment, toggleTarget) },
                                    enabled = !enrollmentUiState.isActionLoading
                                ) {
                                    Text(
                                        text = if (toggleTarget == EnrollmentStatus.WITHDRAWN) "Retirar" else "Reactivar",
                                        fontSize = 12.sp
                                    )
                                }
                                IconButton(
                                    onClick = { enrollmentPendingDelete = enrollment },
                                    enabled = !enrollmentUiState.isActionLoading
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Eliminar matrícula",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    enrollmentPendingDelete?.let { pending ->
        val studentLabel = usersById[pending.studentId]?.name?.ifBlank {
            usersById[pending.studentId]?.email
        } ?: "este estudiante"
        val courseLabel = coursesById[pending.courseId]?.let { "${it.code} - ${it.name}" }
            ?: "este curso"

        AlertDialog(
            onDismissRequest = { enrollmentPendingDelete = null },
            title = { Text("Eliminar matrícula", fontWeight = FontWeight.Bold) },
            text = {
                Text("¿Seguro que deseas eliminar la matrícula de $studentLabel en $courseLabel?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEnrollment(pending.id)
                        enrollmentPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { enrollmentPendingDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun EnrollmentKpiCard(
    label: String,
    count: Int,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = accentColor
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = accentColor
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateEnrollmentDialog(
    courses: List<Course>,
    students: List<User>,
    initialCourseId: String? = null,
    error: String?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (student: User, course: Course) -> Unit
) {
    var selectedCourse by remember(courses, initialCourseId) {
        mutableStateOf(courses.firstOrNull { it.id == initialCourseId } ?: courses.firstOrNull())
    }
    var selectedStudent by remember(students) { mutableStateOf(students.firstOrNull()) }
    var courseMenuExpanded by remember { mutableStateOf(false) }
    var studentMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Matricular estudiante", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = studentMenuExpanded,
                    onExpandedChange = { studentMenuExpanded = !studentMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedStudent?.let {
                            it.name.ifBlank { it.email }
                        } ?: "No hay estudiantes disponibles",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Estudiante") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = studentMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = students.isNotEmpty())
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = studentMenuExpanded,
                        onDismissRequest = { studentMenuExpanded = false }
                    ) {
                        students.forEach { student ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(student.name.ifBlank { student.email })
                                        if (student.name.isNotBlank()) {
                                            Text(student.email, fontSize = 11.sp, color = Color.Gray)
                                        }
                                    }
                                },
                                onClick = {
                                    selectedStudent = student
                                    studentMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = courseMenuExpanded,
                    onExpandedChange = { courseMenuExpanded = !courseMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCourse?.let { "${it.code} - ${it.name}" }
                            ?: "No hay cursos disponibles",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Curso") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = courses.isNotEmpty())
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = courseMenuExpanded,
                        onDismissRequest = { courseMenuExpanded = false }
                    ) {
                        courses.forEach { course ->
                            DropdownMenuItem(
                                text = { Text("${course.code} - ${course.name}") },
                                onClick = {
                                    selectedCourse = course
                                    courseMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Text(
                    "La matrícula se asociará al semestre del curso seleccionado.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val student = selectedStudent ?: return@Button
                    val course = selectedCourse ?: return@Button
                    onConfirm(student, course)
                },
                enabled = selectedStudent != null && selectedCourse != null && !isSubmitting
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isSubmitting) "Matriculando..." else "Matricular")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BulkEnrollmentDialog(
    courses: List<Course>,
    students: List<User>,
    existingEnrollments: List<Enrollment>,
    initialCourseId: String? = null,
    error: String?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (studentIds: List<String>, course: Course) -> Unit
) {
    var selectedCourse by remember(courses, initialCourseId) {
        mutableStateOf(courses.firstOrNull { it.id == initialCourseId } ?: courses.firstOrNull())
    }
    var courseMenuExpanded by remember { mutableStateOf(false) }
    var searchStudentQuery by remember { mutableStateOf("") }
    var selectedStudentIds by remember(selectedCourse?.id) { mutableStateOf(emptySet<String>()) }

    val alreadyActiveStudentIds = remember(existingEnrollments, selectedCourse?.id) {
        val targetCourseId = selectedCourse?.id
        if (targetCourseId == null) {
            emptySet()
        } else {
            existingEnrollments
                .filter { it.courseId == targetCourseId && it.status == EnrollmentStatus.ACTIVE }
                .map { it.studentId }
                .toSet()
        }
    }

    val filteredStudents = remember(students, searchStudentQuery) {
        val query = searchStudentQuery.trim()
        if (query.isEmpty()) {
            students
        } else {
            students.filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.email.contains(query, ignoreCase = true)
            }
        }
    }

    val availableFilteredIds = remember(filteredStudents, alreadyActiveStudentIds) {
        filteredStudents.map { it.id }.filter { it !in alreadyActiveStudentIds }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Matrícula grupal", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = courseMenuExpanded,
                    onExpandedChange = { courseMenuExpanded = !courseMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCourse?.let { "${it.code} - ${it.name}" }
                            ?: "No hay cursos disponibles",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Curso destino") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = courses.isNotEmpty())
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = courseMenuExpanded,
                        onDismissRequest = { courseMenuExpanded = false }
                    ) {
                        courses.forEach { course ->
                            DropdownMenuItem(
                                text = { Text("${course.code} - ${course.name}") },
                                onClick = {
                                    selectedCourse = course
                                    courseMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = searchStudentQuery,
                    onValueChange = { searchStudentQuery = it },
                    label = { Text("Filtrar estudiantes") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Seleccionados: ${selectedStudentIds.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row {
                        TextButton(
                            onClick = { selectedStudentIds = selectedStudentIds + availableFilteredIds },
                            enabled = availableFilteredIds.isNotEmpty() && !isSubmitting
                        ) {
                            Text("Todos", fontSize = 12.sp)
                        }
                        TextButton(
                            onClick = { selectedStudentIds = emptySet() },
                            enabled = selectedStudentIds.isNotEmpty() && !isSubmitting
                        ) {
                            Text("Limpiar", fontSize = 12.sp)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredStudents, key = { it.id }) { student ->
                        val isAlreadyActive = student.id in alreadyActiveStudentIds
                        val isChecked = isAlreadyActive || student.id in selectedStudentIds

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isAlreadyActive && !isSubmitting) {
                                    selectedStudentIds = if (student.id in selectedStudentIds) {
                                        selectedStudentIds - student.id
                                    } else {
                                        selectedStudentIds + student.id
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (!isAlreadyActive && !isSubmitting) {
                                        selectedStudentIds = if (checked) {
                                            selectedStudentIds + student.id
                                        } else {
                                            selectedStudentIds - student.id
                                        }
                                    }
                                },
                                enabled = !isAlreadyActive && !isSubmitting
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = student.name.ifBlank { student.email },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (isAlreadyActive) {
                                        "Ya matriculado activamente"
                                    } else {
                                        student.email
                                    },
                                    fontSize = 11.sp,
                                    color = if (isAlreadyActive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val course = selectedCourse ?: return@Button
                    onConfirm(selectedStudentIds.toList(), course)
                },
                enabled = selectedCourse != null && selectedStudentIds.isNotEmpty() && !isSubmitting
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isSubmitting) "Matriculando..." else "Matricular (${selectedStudentIds.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditEnrollmentDialog(
    enrollment: Enrollment,
    student: User?,
    courses: List<Course>,
    semesters: List<Semester>,
    error: String?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Enrollment) -> Unit
) {
    var selectedCourse by remember(enrollment.id, courses) {
        mutableStateOf(courses.firstOrNull { it.id == enrollment.courseId } ?: courses.firstOrNull())
    }
    var selectedStatus by remember(enrollment.id) { mutableStateOf(enrollment.status) }
    var courseMenuExpanded by remember { mutableStateOf(false) }

    val selectedSemesterName = selectedCourse?.let { course ->
        semesters.firstOrNull { it.id == course.semesterId }?.name ?: course.semesterId
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Editar matrícula", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = student?.name?.ifBlank { student.email }
                            ?: "Estudiante ${enrollment.studentId.take(10)}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    student?.email?.takeIf { it.isNotBlank() }?.let { email ->
                        Text(
                            text = email,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = courseMenuExpanded,
                    onExpandedChange = { courseMenuExpanded = !courseMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCourse?.let { "${it.code} - ${it.name}" }
                            ?: "Sin cursos editables",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Curso") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = courses.isNotEmpty())
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = courseMenuExpanded,
                        onDismissRequest = { courseMenuExpanded = false }
                    ) {
                        courses.forEach { course ->
                            DropdownMenuItem(
                                text = { Text("${course.code} - ${course.name}") },
                                onClick = {
                                    selectedCourse = course
                                    courseMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Estado de la matrícula", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedStatus == EnrollmentStatus.ACTIVE,
                            onClick = { selectedStatus = EnrollmentStatus.ACTIVE },
                            label = { Text("Activa") }
                        )
                        FilterChip(
                            selected = selectedStatus == EnrollmentStatus.WITHDRAWN,
                            onClick = { selectedStatus = EnrollmentStatus.WITHDRAWN },
                            label = { Text("Retirada") }
                        )
                        FilterChip(
                            selected = selectedStatus == EnrollmentStatus.COMPLETED,
                            onClick = { selectedStatus = EnrollmentStatus.COMPLETED },
                            label = { Text("Completada") }
                        )
                    }
                }

                if (selectedSemesterName != null) {
                    Text(
                        text = "Semestre asociado: $selectedSemesterName",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val course = selectedCourse ?: return@Button
                    onConfirm(
                        enrollment.copy(
                            courseId = course.id,
                            semesterId = course.semesterId,
                            status = selectedStatus
                        )
                    )
                },
                enabled = selectedCourse != null && !isSubmitting
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isSubmitting) "Guardando..." else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateManagedUserDialog(
    invitation: UserInvitation?,
    error: String?,
    isSubmitting: Boolean,
    canCreateCoordinator: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, email: String, role: UserRole) -> Unit,
    onCopyInvitation: (UserInvitation) -> Unit,
    onShareInvitation: (UserInvitation) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var role by remember(canCreateCoordinator) { mutableStateOf(UserRole.STUDENT) }
    var roleMenuExpanded by remember { mutableStateOf(false) }
    val availableRoles = if (canCreateCoordinator) {
        listOf(UserRole.STUDENT, UserRole.PROFESSOR, UserRole.COORDINATOR)
    } else {
        listOf(UserRole.STUDENT, UserRole.PROFESSOR)
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                if (invitation == null) "Crear usuario" else "Usuario creado",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (invitation == null) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nombre completo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Correo electrónico") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ExposedDropdownMenuBox(
                        expanded = roleMenuExpanded,
                        onExpandedChange = { roleMenuExpanded = !roleMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = role.localizedLabel(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Rol") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleMenuExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(
                                    ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                    enabled = true
                                )
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = roleMenuExpanded,
                            onDismissRequest = { roleMenuExpanded = false }
                        ) {
                            availableRoles.forEach { availableRole ->
                                DropdownMenuItem(
                                    text = { Text(availableRole.localizedLabel()) },
                                    onClick = {
                                        role = availableRole
                                        roleMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Text(
                        "La cuenta se creará sin contraseña. Al finalizar, comparte el enlace para que la persona establezca una.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (error != null) {
                        Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                } else {
                    Text(
                        "Comparte este enlace con ${invitation.user.email} para que establezca su contraseña.",
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = invitation.passwordResetLink,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Enlace de activación") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onCopyInvitation(invitation) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Copiar enlace")
                        }
                        Button(
                            onClick = { onShareInvitation(invitation) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Compartir")
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (invitation == null) {
                Button(
                    onClick = { onCreate(name, email, role) },
                    enabled = name.isNotBlank() && email.isNotBlank() && !isSubmitting
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (isSubmitting) "Creando..." else "Crear")
                }
            } else {
                Button(onClick = onDismiss) { Text("Listo") }
            }
        },
        dismissButton = {
            if (invitation == null) {
                TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                    Text("Cancelar")
                }
            }
        }
    )
}

private fun UserRole.localizedLabel(): String = when (this) {
    UserRole.STUDENT -> "Estudiante"
    UserRole.PROFESSOR -> "Docente"
    UserRole.COORDINATOR -> "Coordinador"
    UserRole.ADMIN -> "Administrador"
}

// -------------------------------------------------------------
// SECCIÓN 2: PROFESORES
// -------------------------------------------------------------
@Composable
fun ProfessorsAdminSection(
    users: List<User>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit
) {
    val professors = users.filter { it.role == UserRole.PROFESSOR }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Cuerpo Docente Institucional", fontWeight = FontWeight.Bold, fontSize = 18.sp)

        if (error != null) {
            Spacer(modifier = Modifier.height(10.dp))
            AdminErrorBanner(error = error, onRetry = onRetry)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading && users.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (professors.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No hay profesores registrados en el sistema.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(professors) { prof ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(prof.name.ifBlank { prof.email }, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(prof.email, fontSize = 13.sp, color = Color.Gray)
                                Text("Rol: ${prof.role.name}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// SECCIÓN 3: USUARIOS (CON BUSCADOR Y FILTROS)
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UsersAdminSection(
    users: List<User>,
    currentUser: User,
    isLoading: Boolean,
    isActionLoading: Boolean,
    userMessage: String?,
    error: String?,
    onRetry: () -> Unit,
    onClearMessage: () -> Unit,
    onEditUser: (User) -> Unit,
    onDeleteUser: (User) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedRoleFilter by remember { mutableStateOf<UserRole?>(null) }

    val filteredUsers = users.filter { user ->
        val matchesQuery = user.name.contains(searchQuery, ignoreCase = true) || user.email.contains(searchQuery, ignoreCase = true)
        val matchesRole = selectedRoleFilter == null || user.role == selectedRoleFilter
        matchesQuery && matchesRole
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Buscar usuario por nombre o email") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        userMessage?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, color = Color(0xFF2E7D32), fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = onClearMessage) { Text("OK") }
                }
            }
        }

        if (error != null) {
            Spacer(modifier = Modifier.height(10.dp))
            AdminErrorBanner(error = error, onRetry = onRetry)
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Filtros por Rol
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = selectedRoleFilter == null,
                onClick = { selectedRoleFilter = null },
                label = { Text("Todos", fontSize = 11.sp) }
            )
            FilterChip(
                selected = selectedRoleFilter == UserRole.STUDENT,
                onClick = { selectedRoleFilter = UserRole.STUDENT },
                label = { Text("Estudiantes", fontSize = 11.sp) }
            )
            FilterChip(
                selected = selectedRoleFilter == UserRole.PROFESSOR,
                onClick = { selectedRoleFilter = UserRole.PROFESSOR },
                label = { Text("Profesores", fontSize = 11.sp) }
            )
            FilterChip(
                selected = selectedRoleFilter == UserRole.ADMIN,
                onClick = { selectedRoleFilter = UserRole.ADMIN },
                label = { Text("Administradores", fontSize = 11.sp) }
            )
            FilterChip(
                selected = selectedRoleFilter == UserRole.COORDINATOR,
                onClick = { selectedRoleFilter = UserRole.COORDINATOR },
                label = { Text("Coordinadores", fontSize = 11.sp) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading && users.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (filteredUsers.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No se encontraron usuarios.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(filteredUsers) { user ->
                    val canManageTarget = user.id != currentUser.id &&
                        (currentUser.role == UserRole.ADMIN || user.role != UserRole.ADMIN)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.name.ifBlank { user.email }, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(user.email, fontSize = 12.sp, color = Color.Gray)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = user.role.localizedLabel(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                                if (canManageTarget) {
                                    IconButton(
                                        onClick = { onEditUser(user) },
                                        enabled = !isActionLoading
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Editar usuario",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteUser(user) },
                                        enabled = !isActionLoading
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Eliminar usuario",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// SECCIÓN 5: DASHBOARD (REPORTES Y STATS / JUSTIFICACIONES)
// -------------------------------------------------------------
@Composable
fun DashboardAdminSection(
    reportUiState: com.edutrack.presentation.state.ReportUiState,
    justificationUiState: com.edutrack.presentation.state.JustificationUiState,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onRetryReport: () -> Unit,
    onRetryJustifications: () -> Unit,
    onSeedTestBench: () -> Unit,
    onClearTestBench: () -> Unit,
    onClearReportMessages: () -> Unit,
    onExportPdf: () -> Unit,
    onExportExcel: () -> Unit,
    onApproveJustification: (String) -> Unit,
    onRejectJustification: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { onSelectTab(0) }, text = { Text("Reportes y Stats") })
            Tab(selected = selectedTab == 1, onClick = { onSelectTab(1) }, text = { Text("Justificaciones") })
        }

        if (selectedTab == 0) {
            if (reportUiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                // Subpestaña 1: Reportes y Métricas Globales
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    reportUiState.error?.let { err ->
                        item {
                            AdminErrorBanner(error = err, onRetry = onRetryReport)
                        }
                    }

                    reportUiState.successMessage?.let { msg ->
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = msg,
                                        color = Color(0xFF1B5E20),
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onClearReportMessages) {
                                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color(0xFF1B5E20))
                                    }
                                }
                            }
                        }
                    }

                    // El banco de pruebas solo existe en builds debug; en producción las
                    // reglas de Firestore también bloquean cualquier escritura bench_.
                    if (BuildConfig.DEBUG) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Banco de Pruebas de Métricas y Estadísticas",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "Genera 3 cursos (BENCH-101/202/303), 12 sesiones, asistencias mixtas, alumnos en riesgo (<70%), 2 justificaciones pendientes y un período histórico cerrado sin alterar tus registros reales.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = onSeedTestBench,
                                            enabled = !reportUiState.isSeedingTestBench,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            if (reportUiState.isSeedingTestBench) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text("Cargar Banco", fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = onClearTestBench,
                                            enabled = !reportUiState.isSeedingTestBench,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Limpiar Demo", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Botones de Exportación y Recarga
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onExportPdf,
                                enabled = reportUiState.academicReport != null,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Exportar PDF", fontSize = 12.sp)
                            }

                            Button(
                                onClick = onExportExcel,
                                enabled = reportUiState.academicReport != null,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Exportar Excel", fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = onRetryReport,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Recalcular reporte", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Métricas globales
                    item {
                        val report = reportUiState.academicReport
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text("Resumen Académico Global", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("Cursos:", fontSize = 12.sp, color = Color.Gray)
                                        Text("${report?.totalCourses ?: 0}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column {
                                        Text("Sesiones:", fontSize = 12.sp, color = Color.Gray)
                                        Text("${report?.totalSessions ?: 0}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column {
                                        Text("Asistencia Media:", fontSize = 12.sp, color = Color.Gray)
                                        Text("${report?.globalAttendanceRate ?: 0.0}%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Column {
                                        Text("En Riesgo:", fontSize = 12.sp, color = Color.Gray)
                                        Text("${report?.totalStudentsAtRisk ?: 0}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Detalle de Asistencia por Asignatura", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    val courseReports = reportUiState.academicReport?.courseReports ?: emptyList()
                    items(courseReports) { cReport ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${cReport.courseCode} - ${cReport.courseName}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("${cReport.averageAttendanceRate}%", fontWeight = FontWeight.ExtraBold, color = if (cReport.averageAttendanceRate >= 70.0) Color(0xFF2E7D32) else Color(0xFFC62828))
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Alumnos matriculados: ${cReport.totalEnrolledStudents} | Sesiones: ${cReport.totalSessions} | Alumnos en riesgo: ${cReport.studentsAtRiskCount}", fontSize = 11.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        } else {
            // Subpestaña 2: Justificaciones Pendientes
            val justifications = justificationUiState.justifications
            val pendingList = justifications.filter { it.status == JustificationStatus.PENDING }

            Column(modifier = Modifier.fillMaxSize()) {
                justificationUiState.error?.let { err ->
                    AdminErrorBanner(
                        error = err,
                        onRetry = onRetryJustifications,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                if (justificationUiState.isLoading && justifications.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (pendingList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No hay solicitudes de justificación pendientes de revisión.", color = Color.Gray)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(pendingList) { j ->
                            val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", LocalLocale.current.platformLocale)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Solicitud de Estudiante: ${j.studentId.take(10)}...", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Fecha: ${dateFormat.format(Date(j.date))}", fontSize = 11.sp, color = Color.Gray)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Motivo: ${j.reason}", fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(12.dp))

                                    if (!reportUiState.isHistoricalReadOnly) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            OutlinedButton(
                                                onClick = { onRejectJustification(j.id) },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Rechazar", fontSize = 12.sp)
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Button(
                                                onClick = { onApproveJustification(j.id) },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Aprobar", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// DIÁLOGOS DE CREACIÓN DE RECURSOS
// -------------------------------------------------------------
/**
 * Diálogo modal para registrar un nuevo curso en el semestre seleccionado,
 * permitiendo escoger un docente válido de la institución.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCourseDialog(
    activeSemesterId: String,
    activeSemesterName: String,
    availableProfessors: List<User>,
    initialCourse: Course? = null,
    onDismiss: () -> Unit,
    onConfirm: (Course) -> Unit
) {
    var code by remember(initialCourse) { mutableStateOf(initialCourse?.code ?: "") }
    var name by remember(initialCourse) { mutableStateOf(initialCourse?.name ?: "") }
    var creditsText by remember(initialCourse) { mutableStateOf((initialCourse?.credits ?: 4).toString()) }
    var schedule by remember(initialCourse) { mutableStateOf(initialCourse?.schedule ?: "Lun-Mie 08:00 - 10:00") }
    var selectedProfessor by remember(availableProfessors, initialCourse) {
        mutableStateOf(
            availableProfessors.firstOrNull { it.id == initialCourse?.professorId }
                ?: availableProfessors.firstOrNull()
        )
    }
    var professorDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialCourse == null) "Registrar Nuevo Curso" else "Editar Curso") },
        text = {
            Column {
                Text(
                    text = "Semestre destino: $activeSemesterName",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Código de Curso (Ej: CS-101)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del Curso") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = creditsText, onValueChange = { creditsText = it }, label = { Text("Créditos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Horario de Clases") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))

                if (availableProfessors.isEmpty()) {
                    Text(
                        text = "No hay docentes con rol PROFESSOR registrados en la base de datos.",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = professorDropdownExpanded,
                        onExpandedChange = { professorDropdownExpanded = !professorDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedProfessor?.let { it.name.ifBlank { it.email } } ?: "Seleccionar profesor",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Profesor asignado") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = professorDropdownExpanded)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                        )
                        ExposedDropdownMenu(
                            expanded = professorDropdownExpanded,
                            onDismissRequest = { professorDropdownExpanded = false }
                        ) {
                            availableProfessors.forEach { prof ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(prof.name.ifBlank { prof.email }, fontWeight = FontWeight.SemiBold)
                                            Text(prof.email, fontSize = 11.sp, color = Color.Gray)
                                        }
                                    },
                                    onClick = {
                                        selectedProfessor = prof
                                        professorDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val credits = creditsText.toIntOrNull() ?: 4
                    val course = Course(
                        id = initialCourse?.id ?: UUID.randomUUID().toString(),
                        code = code.trim(),
                        name = name.trim(),
                        credits = credits,
                        professorId = selectedProfessor?.id.orEmpty(),
                        semesterId = initialCourse?.semesterId ?: activeSemesterId,
                        schedule = schedule.trim()
                    )
                    onConfirm(course)
                },
                enabled = code.isNotBlank() &&
                    name.isNotBlank() &&
                    activeSemesterId.isNotBlank() &&
                    selectedProfessor != null
            ) {
                Text(if (initialCourse == null) "Crear" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditUserDialog(
    user: User,
    canAssignAdmin: Boolean,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (User) -> Unit
) {
    var name by remember(user) { mutableStateOf(user.name) }
    var role by remember(user) { mutableStateOf(user.role) }
    var roleMenuExpanded by remember { mutableStateOf(false) }
    val availableRoles = if (canAssignAdmin) {
        listOf(UserRole.STUDENT, UserRole.PROFESSOR, UserRole.COORDINATOR, UserRole.ADMIN)
    } else {
        listOf(UserRole.STUDENT, UserRole.PROFESSOR, UserRole.COORDINATOR)
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Editar usuario", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(user.email, fontSize = 12.sp, color = Color.Gray)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre completo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = roleMenuExpanded,
                    onExpandedChange = { roleMenuExpanded = !roleMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = role.localizedLabel(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Rol") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = roleMenuExpanded,
                        onDismissRequest = { roleMenuExpanded = false }
                    ) {
                        availableRoles.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.localizedLabel()) },
                                onClick = {
                                    role = option
                                    roleMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(user.copy(name = name.trim(), role = role)) },
                enabled = name.isNotBlank() && !isSubmitting
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancelar")
            }
        }
    )
}
