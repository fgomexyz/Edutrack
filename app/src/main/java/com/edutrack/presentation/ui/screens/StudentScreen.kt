package com.edutrack.presentation.ui.screens

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.core.app.ActivityCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edutrack.domain.model.Attendance
import com.edutrack.domain.model.AttendanceStatus
import com.edutrack.domain.model.User
import com.edutrack.presentation.ui.components.AttendanceStatusBadge
import com.edutrack.presentation.ui.components.QrCodeScanner
import com.edutrack.presentation.viewmodel.AttendanceViewModel
import com.edutrack.presentation.viewmodel.AuthViewModel
import com.edutrack.presentation.viewmodel.JustificationViewModel
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentScreen(
    currentUser: User,
    authViewModel: AuthViewModel,
    attendanceViewModel: AttendanceViewModel,
    justificationViewModel: JustificationViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalLocale.current.platformLocale
    val context = LocalContext.current
    val attendanceUiState by attendanceViewModel.uiState.collectAsState()
    val justificationUiState by justificationViewModel.uiState.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var isScannerOpen by remember { mutableStateOf(false) }
    var pendingQr by remember { mutableStateOf<String?>(null) }

    val requestLocationPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val qr = pendingQr
        pendingQr = null
        if (qr != null) {
            if (granted) {
                attendanceViewModel.registerAttendanceWithLocation(qr, currentUser.id)
            } else {
                attendanceViewModel.reportLocationPermissionDenied()
            }
        }
    }

    var selectedAttendanceForJustify by remember { mutableStateOf<Attendance?>(null) }
    var justificationReason by remember { mutableStateOf("") }
    var showProfileModal by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser.id) {
        attendanceViewModel.loadAttendanceByStudent(currentUser.id)
        justificationViewModel.loadJustificationsByStudent(currentUser.id)
    }

    if (isScannerOpen) {
        QrCodeScanner(
            onQrScanned = { scannedQr ->
                isScannerOpen = false
                pendingQr = scannedQr
                val activity = context as? Activity
                if (activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    )
                ) {
                    attendanceViewModel.reportLocationPermissionDenied()
                }
                requestLocationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            },
            onClose = { isScannerOpen = false }
        )
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Mi Asistencia", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(currentUser.name, fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    IconButton(onClick = { showProfileModal = true }) {
                        Icon(Icons.Default.Person, contentDescription = "Perfil")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { isScannerOpen = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = "Escanear QR")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Escanear QR", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Historial") },
                    icon = { Icon(Icons.Default.History, contentDescription = null) }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("Estadísticas") },
                    icon = { Icon(Icons.Default.Assessment, contentDescription = null) }
                )
            }

            // Notificaciones de error o éxito
            AnimatedVisibility(visible = attendanceUiState.error != null) {
                attendanceUiState.error?.let { err ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                            fontSize = 13.sp
                        )
                    }
                }
            }

            AnimatedVisibility(visible = attendanceUiState.successMessage != null) {
                attendanceUiState.successMessage?.let { msg ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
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

            AnimatedVisibility(visible = justificationUiState.successMessage != null) {
                justificationUiState.successMessage?.let { msg ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    ) {
                        Text(
                            text = msg,
                            color = Color(0xFF1565C0),
                            modifier = Modifier.padding(12.dp),
                            fontSize = 13.sp
                        )
                    }
                }
            }

            if (selectedTabIndex == 0) {
                // Pestaña Historial
                if (attendanceUiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (attendanceUiState.attendanceList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No se encontraron registros de asistencia previos.", color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(attendanceUiState.attendanceList) { attendance ->
                            val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", locale)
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
                                            text = "Sesión: ${attendance.sessionId.take(12)}...",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                        AttendanceStatusBadge(status = attendance.status)
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = "Fecha: ${dateFormat.format(Date(attendance.timestamp))}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (attendance.status == AttendanceStatus.ABSENT || attendance.status == AttendanceStatus.LATE) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = {
                                                selectedAttendanceForJustify = attendance
                                                justificationReason = ""
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Justificar Inasistencia / Tardanza", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Pestaña Estadísticas
                val total = attendanceUiState.attendanceList.size
                val presents = attendanceUiState.attendanceList.count { it.status == AttendanceStatus.PRESENT }
                val lates = attendanceUiState.attendanceList.count { it.status == AttendanceStatus.LATE }
                val absents = attendanceUiState.attendanceList.count { it.status == AttendanceStatus.ABSENT }
                val justified = attendanceUiState.attendanceList.count { it.status == AttendanceStatus.JUSTIFIED }

                val validAttendances = presents + lates + justified
                val percentage = if (total > 0) (validAttendances.toDouble() / total.toDouble()) * 100.0 else 100.0
                val isAtRisk = total > 0 && percentage < 70.0

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (isAtRisk) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "ALERTA DE RIESGO ACADÉMICO",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Su asistencia actual es del ${String.format(locale, "%.1f", percentage)}% (inferior al 70%). Debe regularizar su situación.",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Porcentaje de Asistencia General",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${String.format(locale, "%.1f", percentage)}%",
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isAtRisk) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "$validAttendances de $total sesiones asistidas",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatCard(title = "Presente", count = presents, color = Color(0xFF2E7D32), modifier = Modifier.weight(1f))
                            StatCard(title = "Tarde", count = lates, color = Color(0xFFF57F17), modifier = Modifier.weight(1f))
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatCard(title = "Faltas", count = absents, color = Color(0xFFC62828), modifier = Modifier.weight(1f))
                            StatCard(title = "Justificadas", count = justified, color = Color(0xFF1565C0), modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    // Modal Justificación
    selectedAttendanceForJustify?.let { attendance ->
        AlertDialog(
            onDismissRequest = { selectedAttendanceForJustify = null },
            title = { Text("Enviar Justificación de Inasistencia") },
            text = {
                Column {
                    Text("Explica el motivo de tu falta o tardanza con detalle:", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = justificationReason,
                        onValueChange = { justificationReason = it },
                        label = { Text("Motivo / Justificación") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        justificationViewModel.submitJustification(
                            attendanceId = attendance.id,
                            studentId = currentUser.id,
                            sessionId = attendance.sessionId,
                            reason = justificationReason
                        )
                        selectedAttendanceForJustify = null
                    },
                    enabled = justificationReason.isNotBlank()
                ) {
                    Text("Enviar")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedAttendanceForJustify = null }) {
                    Text("Cancelar")
                }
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

@Composable
fun StatCard(
    title: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, fontSize = 12.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "$count", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}
