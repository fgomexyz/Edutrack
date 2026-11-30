package com.edutrack.presentation.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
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
import com.edutrack.domain.model.JustificationStatus
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.User
import com.edutrack.domain.model.UserRole
import com.edutrack.presentation.state.CourseUiState
import com.edutrack.presentation.ui.components.AdminErrorBanner
import com.edutrack.presentation.ui.components.ExportUtils
import com.edutrack.presentation.ui.components.GlobalSemesterSelector
import com.edutrack.presentation.ui.components.HistoricalModeBanner
import com.edutrack.presentation.viewmodel.AuthViewModel
import com.edutrack.presentation.viewmodel.CourseViewModel
import com.edutrack.presentation.viewmodel.JustificationViewModel
import com.edutrack.presentation.viewmodel.ReportViewModel
import com.edutrack.presentation.viewmodel.SemesterViewModel
import com.edutrack.presentation.viewmodel.UserViewModel
import java.text.SimpleDateFormat
import java.util.Date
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

    val courseUiState by courseViewModel.uiState.collectAsState()
    val semesterUiState by semesterViewModel.uiState.collectAsState()
    val justificationUiState by justificationViewModel.uiState.collectAsState()
    val reportUiState by reportViewModel.uiState.collectAsState()
    val userUiState by userViewModel.uiState.collectAsState()

    var showProfileModal by remember { mutableStateOf(false) }

    // Modales de creación
    var showCreateCourseDialog by remember { mutableStateOf(false) }
    var showOpenSemesterDialog by remember { mutableStateOf(false) }

    val isHistoricalReadOnly = semesterUiState.currentSemester?.isReadOnly == true

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Panel Administrador", fontWeight = FontWeight.Bold, fontSize = 18.sp)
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
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profesores") },
                    label = { Text("Profesores") }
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
                0 -> if (!isHistoricalReadOnly) {
                    FloatingActionButton(onClick = { showCreateCourseDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Crear Curso")
                    }
                }
                3 -> FloatingActionButton(onClick = { showOpenSemesterDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Aperturar Semestre")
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
                when (selectedBottomNavIndex) {
                    0 -> CoursesAdminSection(
                        courseUiState = courseUiState,
                        selectedSemesterName = semesterUiState.currentSemester?.name,
                        onToggleShowAll = { courseViewModel.setShowAllSemesters(it) },
                        onClearMessage = { courseViewModel.clearMessages() },
                        onRetry = { courseViewModel.loadCourses() },
                        onDeleteCourse = { courseViewModel.deleteCourse(it) }
                    )
                    1 -> ProfessorsAdminSection(
                        users = userUiState.users,
                        isLoading = userUiState.isLoading,
                        error = userUiState.error,
                        onRetry = { userViewModel.loadUsers() }
                    )
                    2 -> UsersAdminSection(
                        users = userUiState.users.ifEmpty { listOf(currentUser) },
                        isLoading = userUiState.isLoading,
                        error = userUiState.error,
                        onRetry = { userViewModel.loadUsers() }
                    )
                    3 -> SemesterScreen(
                        semesterUiState = semesterUiState,
                        onRetry = { semesterViewModel.loadSemesters() },
                        onOpenSemesterFromPrevious = { newSemester, sourceId ->
                            semesterViewModel.openSemesterFromPrevious(newSemester, sourceId)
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

    // Modal Crear Curso
    if (showCreateCourseDialog && !isHistoricalReadOnly) {
        val availableProfessors = userUiState.users.filter { it.role == UserRole.PROFESSOR }
        CreateCourseDialog(
            activeSemesterId = semesterUiState.currentSemester?.id ?: "",
            activeSemesterName = semesterUiState.currentSemester?.name ?: "Sin semestre",
            availableProfessors = availableProfessors,
            onDismiss = { showCreateCourseDialog = false },
            onConfirm = { course ->
                courseViewModel.createCourse(course)
                showCreateCourseDialog = false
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
                authViewModel.signOut()
                onSignOut()
            }
        )
    }
}

// -------------------------------------------------------------
// SECCIÓN 1: CURSOS
// -------------------------------------------------------------
@Composable
fun CoursesAdminSection(
    courseUiState: CourseUiState,
    selectedSemesterName: String?,
    onToggleShowAll: (Boolean) -> Unit,
    onClearMessage: () -> Unit,
    onRetry: () -> Unit,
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            }
                            if (!courseUiState.isHistoricalReadOnly) {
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
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsersAdminSection(
    users: List<User>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit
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

        if (error != null) {
            Spacer(modifier = Modifier.height(10.dp))
            AdminErrorBanner(error = error, onRetry = onRetry)
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Filtros por Rol
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                label = { Text("Admin", fontSize = 11.sp) }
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
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredUsers) { user ->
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
                            Text(
                                text = user.role.name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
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
    onDismiss: () -> Unit,
    onConfirm: (Course) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var creditsText by remember { mutableStateOf("4") }
    var schedule by remember { mutableStateOf("Lun-Mie 08:00 - 10:00") }
    var selectedProfessor by remember(availableProfessors) {
        mutableStateOf(availableProfessors.firstOrNull())
    }
    var professorDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar Nuevo Curso") },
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
                    val newCourse = Course(
                        id = UUID.randomUUID().toString(),
                        code = code.trim(),
                        name = name.trim(),
                        credits = credits,
                        professorId = selectedProfessor?.id.orEmpty(),
                        semesterId = activeSemesterId,
                        schedule = schedule.trim()
                    )
                    onConfirm(newCourse)
                },
                enabled = code.isNotBlank() &&
                    name.isNotBlank() &&
                    activeSemesterId.isNotBlank() &&
                    selectedProfessor != null
            ) {
                Text("Crear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
