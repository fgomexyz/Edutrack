package com.edutrack.presentation.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.edutrack.domain.model.Course
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.model.Session
import com.edutrack.domain.model.User
import com.edutrack.presentation.ui.components.GlobalSemesterSelector
import com.edutrack.presentation.ui.components.HistoricalModeBanner
import com.edutrack.presentation.ui.components.QrCodeView
import com.edutrack.presentation.viewmodel.AuthViewModel
import com.edutrack.presentation.viewmodel.CourseViewModel
import com.edutrack.presentation.viewmodel.SemesterViewModel
import com.edutrack.presentation.viewmodel.SessionViewModel
import kotlinx.coroutines.delay

/**
 * Pantalla principal del rol Docente.
 *
 * Permite cambiar el período consultado desde la barra superior, bloqueando la creación
 * de nuevas sesiones cuando el semestre seleccionado no está en estado [SemesterStatus.ACTIVE].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfessorScreen(
    currentUser: User,
    authViewModel: AuthViewModel,
    courseViewModel: CourseViewModel,
    sessionViewModel: SessionViewModel,
    semesterViewModel: SemesterViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val courseUiState by courseViewModel.uiState.collectAsState()
    val sessionUiState by sessionViewModel.uiState.collectAsState()
    val semesterUiState by semesterViewModel.uiState.collectAsState()

    var showNewSessionModal by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showProfileModal by remember { mutableStateOf(false) }

    val canOpenSessions = semesterUiState.currentSemester?.status == SemesterStatus.ACTIVE

    LaunchedEffect(currentUser.id) {
        courseViewModel.loadCoursesByProfessor(currentUser.id)
        sessionViewModel.loadSessionsByProfessor(currentUser.id)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Panel Docente", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(currentUser.name.ifBlank { currentUser.email }, fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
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
                        Icon(Icons.Default.Person, contentDescription = "Mi Perfil")
                    }
                }
            )
        },
        floatingActionButton = {
            if (canOpenSessions) {
                FloatingActionButton(
                    onClick = { showNewSessionModal = true },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, contentDescription = "Nueva Sesión")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Nueva Sesión", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HistoricalModeBanner(semester = semesterUiState.currentSemester)
            }

            // Banner de Sesión Activa
            item {
                sessionUiState.activeSession?.let { activeSession ->
                    ActiveSessionBanner(
                        session = activeSession,
                        onShowQr = { showQrDialog = true },
                        onShareToken = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, "Código de Asistencia EduTrack: ${activeSession.qrCode}")
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Compartir Token de Asistencia"))
                        },
                        onCloseSession = { sessionViewModel.closeSession(activeSession) }
                    )
                }
            }

            // Mensajes informativos
            item {
                AnimatedVisibility(visible = sessionUiState.userMessage != null) {
                    sessionUiState.userMessage?.let { msg ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                color = Color(0xFF2E7D32),
                                modifier = Modifier.padding(12.dp),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Mis Cursos Asignados",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (courseUiState.isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (courseUiState.courses.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = "No tienes cursos asignados en el semestre activo.",
                            modifier = Modifier.padding(24.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                items(courseUiState.courses) { course ->
                    CourseProfessorCard(
                        course = course,
                        canOpenSessions = canOpenSessions,
                        onStartSession = {
                            showNewSessionModal = true
                        }
                    )
                }
            }
        }
    }

    // Modal: Nueva Sesión de Clase
    if (showNewSessionModal) {
        NewSessionDialog(
            courses = courseUiState.courses,
            currentProfessorId = currentUser.id,
            onDismiss = { showNewSessionModal = false },
            onConfirm = { courseId, duration, semesterId, lat, lon, radius ->
                sessionViewModel.createSession(
                    courseId = courseId,
                    professorId = currentUser.id,
                    semesterId = semesterId,
                    durationMinutes = duration,
                    latitude = lat,
                    longitude = lon,
                    radiusMeters = radius
                )
                showNewSessionModal = false
                showQrDialog = true
            }
        )
    }

    // Modal: Código QR y Temporizador
    if (showQrDialog) {
        sessionUiState.activeSession?.let { activeSession ->
            QrCodeSessionDialog(
                session = activeSession,
                onDismiss = { showQrDialog = false }
            )
        }
    }

    // Modal: Mi Perfil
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

@Composable
fun ActiveSessionBanner(
    session: Session,
    onShowQr: () -> Unit,
    onShareToken: () -> Unit,
    onCloseSession: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    var remainingSeconds by remember(session.endTime) {
        mutableLongStateOf(maxOf(0L, (session.endTime - System.currentTimeMillis()) / 1000L))
    }

    LaunchedEffect(session.endTime) {
        while (remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds = maxOf(0L, (session.endTime - System.currentTimeMillis()) / 1000L)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(Color(0xFF2E7D32), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SESIÓN EN CURSO",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 12.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    val minutes = remainingSeconds / 60
                    val seconds = remainingSeconds % 60
                    Text(
                        text = String.format(locale, "%02d:%02d", minutes, seconds),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Token: ${session.qrCode.take(24)}...",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onShowQr,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.QrCode, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ver QR", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onShareToken,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                }

                Button(
                    onClick = onCloseSession,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun CourseProfessorCard(
    course: Course,
    canOpenSessions: Boolean = true,
    onStartSession: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = course.code,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp
                )
                Text(
                    text = "${course.credits} Créditos",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = course.name,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Horario: ${course.schedule}",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onStartSession,
                enabled = canOpenSessions,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (canOpenSessions) "Iniciar Sesión de Clase" else "Solo lectura (Período no activo)",
                    fontSize = 13.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewSessionDialog(
    courses: List<Course>,
    currentProfessorId: String,
    onDismiss: () -> Unit,
    onConfirm: (courseId: String, duration: Int, semesterId: String, lat: Double?, lon: Double?, radius: Int?) -> Unit
) {
    var selectedCourse by remember { mutableStateOf(courses.firstOrNull()) }
    var courseDropdownExpanded by remember { mutableStateOf(false) }
    var durationMinutesText by remember { mutableStateOf("60") }
    var enableGps by remember { mutableStateOf(false) }
    var latitudeText by remember { mutableStateOf("") }
    var longitudeText by remember { mutableStateOf("") }
    var radiusMetersText by remember { mutableStateOf("50") }
    var gpsError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva Sesión de Asistencia", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Seleccionar Curso:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))

                ExposedDropdownMenuBox(
                    expanded = courseDropdownExpanded,
                    onExpandedChange = { courseDropdownExpanded = !courseDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedCourse?.let { "${it.code} - ${it.name}" } ?: "Sin cursos",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = courseDropdownExpanded,
                        onDismissRequest = { courseDropdownExpanded = false }
                    ) {
                        courses.forEach { course ->
                            DropdownMenuItem(
                                text = { Text("${course.code} - ${course.name}") },
                                onClick = {
                                    selectedCourse = course
                                    courseDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = durationMinutesText,
                    onValueChange = { durationMinutesText = it },
                    label = { Text("Duración de la sesión (minutos)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Validación GPS del Aula", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Button(
                        onClick = { enableGps = !enableGps },
                        colors = if (enableGps) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors()
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (enableGps) "Activo" else "Inactivo", fontSize = 12.sp)
                    }
                }

                if (enableGps) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = latitudeText,
                        onValueChange = { latitudeText = it },
                        label = { Text("Latitud del Aula") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = longitudeText,
                        onValueChange = { longitudeText = it },
                        label = { Text("Longitud del Aula") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = radiusMetersText,
                        onValueChange = { radiusMetersText = it },
                        label = { Text("Radio permitido (metros)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    gpsError?.let { message ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = message, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val course = selectedCourse ?: return@Button
                    val duration = durationMinutesText.toIntOrNull() ?: 60

                    val lat = if (enableGps) latitudeText.toDoubleOrNull() else null
                    val lon = if (enableGps) longitudeText.toDoubleOrNull() else null
                    val radius = if (enableGps) radiusMetersText.toIntOrNull() else null

                    if (enableGps && (
                            lat == null || lon == null || radius == null ||
                                lat !in -90.0..90.0 || lon !in -180.0..180.0 || radius <= 0
                        )
                    ) {
                        gpsError = "Ingresa latitud (-90 a 90), longitud (-180 a 180) y un radio mayor a 0."
                        return@Button
                    }

                    gpsError = null
                    onConfirm(course.id, duration, course.semesterId, lat, lon, radius)
                },
                enabled = selectedCourse != null
            ) {
                Text("Iniciar Sesión")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun QrCodeSessionDialog(
    session: Session,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Código QR de Asistencia", fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Muestre este código en la pantalla para que los alumnos escaneen:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                QrCodeView(qrContent = session.qrCode, sizeDp = 220.dp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Código único de sesión:\n${session.qrCode}",
                    fontSize = 10.sp,
                    color = Color.Gray,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
fun ProfileDialog(
    user: User,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mi Perfil Docente", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Nombre: ${user.name}", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Email: ${user.email}", fontSize = 13.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Rol: ${user.role.name}", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
            }
        },
        confirmButton = {
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Cerrar Sesión")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Atrás")
            }
        }
    )
}
