package com.edutrack.presentation.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.presentation.state.SemesterProgressSummary
import com.edutrack.presentation.state.SemesterUiState
import com.edutrack.presentation.state.UiState
import com.edutrack.presentation.ui.components.AdminErrorBanner
import com.edutrack.presentation.ui.components.semesterStatusVisuals
import java.text.SimpleDateFormat
import java.util.Date
import java.util.UUID
import kotlin.math.abs

/**
 * Pantalla de gestión del ciclo de vida de los semestres académicos (`SemesterScreen`).
 *
 * Incluye:
 * - Tarjetas de estado con **barra de progreso de cierre** (sesiones completadas, asistencias,
 *   días restantes respecto a `recordsCloseDate` y contador de justificaciones pendientes).
 * - Controles para transicionar el ciclo de vida (`PLANNING`, `ACTIVE`, `CLOSING_RECORDS`, `CLOSED`).
 * - Flujo **"Aperturar Nuevo Semestre desde Anterior"** con clonación opcional de cursos,
 *   conectado a [SemesterUiState.operationState] ([UiState]).
 */
@Composable
fun SemesterScreen(
    semesterUiState: SemesterUiState,
    onRetry: () -> Unit,
    onOpenSemesterFromPrevious: (Semester, String?) -> Unit,
    onTransitionStatus: (Semester, SemesterStatus) -> Unit,
    onDeleteSemester: (String) -> Unit,
    onNavigateToJustifications: () -> Unit,
    onDismissOperationState: () -> Unit,
    showOpenDialogExternal: Boolean = false,
    onDismissExternalDialog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showOpenDialogInternal by remember { mutableStateOf(false) }
    val showOpenDialog = showOpenDialogInternal || showOpenDialogExternal

    val dateFormat = SimpleDateFormat("dd/MM/yyyy", LocalLocale.current.platformLocale)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Semestres Académicos", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    text = "Ciclo de vida, cierre de actas y apertura por clonación",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            Button(
                onClick = { showOpenDialogInternal = true },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Aperturar", fontSize = 12.sp)
            }
        }

        // Estado de operación (Loading / Success / Error) conectado a UiState
        AnimatedVisibility(visible = semesterUiState.operationState !is UiState.Idle) {
            when (val opState = semesterUiState.operationState) {
                is UiState.Loading -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Procesando operación académica...", fontSize = 13.sp)
                        }
                    }
                }
                is UiState.Success -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(opState.data, color = Color(0xFF2E7D32), fontSize = 13.sp)
                            }
                            TextButton(onClick = onDismissOperationState) {
                                Text("OK")
                            }
                        }
                    }
                }
                is UiState.Error -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    AdminErrorBanner(error = opState.message, onRetry = onDismissOperationState)
                }
                is UiState.Idle -> Unit
            }
        }

        if (semesterUiState.error != null && semesterUiState.operationState !is UiState.Error) {
            Spacer(modifier = Modifier.height(10.dp))
            AdminErrorBanner(error = semesterUiState.error, onRetry = onRetry)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (semesterUiState.isLoading && semesterUiState.semesters.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (semesterUiState.semesters.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No hay semestres registrados.", color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(semesterUiState.semesters, key = { it.id }) { semester ->
                    val progress = semesterUiState.progressBySemester[semester.id]
                        ?: SemesterProgressSummary(semesterId = semester.id)
                    SemesterProgressCard(
                        semester = semester,
                        progress = progress,
                        isSelectedGlobal = semesterUiState.currentSemester?.id == semester.id,
                        dateFormat = dateFormat,
                        onTransitionStatus = { newStatus -> onTransitionStatus(semester, newStatus) },
                        onDeleteSemester = { onDeleteSemester(semester.id) },
                        onNavigateToJustifications = onNavigateToJustifications
                    )
                }
            }
        }
    }

    if (showOpenDialog) {
        OpenSemesterFromPreviousDialog(
            existingSemesters = semesterUiState.semesters,
            onDismiss = {
                showOpenDialogInternal = false
                onDismissExternalDialog()
            },
            onConfirm = { newSemester, sourceSemesterId ->
                onOpenSemesterFromPrevious(newSemester, sourceSemesterId)
                showOpenDialogInternal = false
                onDismissExternalDialog()
            }
        )
    }
}

/**
 * Tarjeta operativa por semestre con barra de progreso de cierre, cuenta regresiva a `recordsCloseDate`,
 * contador de justificaciones pendientes y botones de transición de estado.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SemesterProgressCard(
    semester: Semester,
    progress: SemesterProgressSummary,
    isSelectedGlobal: Boolean,
    dateFormat: SimpleDateFormat,
    onTransitionStatus: (SemesterStatus) -> Unit,
    onDeleteSemester: () -> Unit,
    onNavigateToJustifications: () -> Unit
) {
    val style = semesterStatusVisuals(semester.status)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelectedGlobal) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(semester.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = style.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = style.contentColor,
                            modifier = Modifier
                                .background(style.containerColor, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Vigencia: ${dateFormat.format(Date(semester.startDate))} - ${dateFormat.format(Date(semester.endDate))}",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = "Cierre de actas: ${dateFormat.format(Date(semester.effectiveRecordsCloseDate))}",
                        fontSize = 12.sp,
                        color = if (progress.isRecordsOverdue) MaterialTheme.colorScheme.error else Color.Gray,
                        fontWeight = if (progress.isRecordsOverdue) FontWeight.SemiBold else FontWeight.Normal
                    )
                }

                IconButton(
                    onClick = onDeleteSemester,
                    enabled = semester.status != SemesterStatus.ACTIVE
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar semestre",
                        tint = if (semester.status != SemesterStatus.ACTIVE) {
                            MaterialTheme.colorScheme.error
                        } else {
                            Color.LightGray
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Barra de Progreso de Cierre de Semestre
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Avance de sesiones/registros (${progress.completedSessions}/${progress.totalSessions})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${progress.completionPercentage}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress.completionPercentage / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Métricas de cierre: cursos/asistencias, días restantes y justificaciones pendientes
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Días restantes respecto a recordsCloseDate
                val deadlineBg = if (progress.isRecordsOverdue) Color(0xFFFFEBEE) else Color(0xFFE3F2FD)
                val deadlineFg = if (progress.isRecordsOverdue) Color(0xFFC62828) else Color(0xFF1565C0)
                val deadlineText = when {
                    semester.status == SemesterStatus.CLOSED -> "Actas cerradas"
                    progress.isRecordsOverdue -> "Extemporáneo (${abs(progress.daysRemainingToRecordsClose)}d atraso)"
                    else -> "Quedan ${progress.daysRemainingToRecordsClose} día(s) para actas"
                }
                Row(
                    modifier = Modifier
                        .background(deadlineBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (progress.isRecordsOverdue) Icons.Default.Warning else Icons.Default.Schedule,
                        contentDescription = null,
                        tint = deadlineFg,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(deadlineText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = deadlineFg)
                }

                // Contador de justificaciones pendientes
                val hasPending = progress.pendingJustificationsCount > 0
                Row(
                    modifier = Modifier
                        .background(
                            if (hasPending) Color(0xFFFFF3E0) else Color(0xFFF5F5F5),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.PendingActions,
                        contentDescription = null,
                        tint = if (hasPending) Color(0xFFEF6C00) else Color.Gray,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${progress.pendingJustificationsCount} justificación(es) pendiente(s)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (hasPending) Color(0xFFEF6C00) else Color.Gray
                    )
                }

                Text(
                    text = "${progress.totalCourses} curso(s) · ${progress.totalAttendanceRecords} asistencia(s)",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }

            if (progress.pendingJustificationsCount > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = onNavigateToJustifications) {
                    Text("Revisar justificaciones pendientes")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Controles de transición de ciclo de vida
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (semester.status) {
                    SemesterStatus.PLANNING -> {
                        Button(onClick = { onTransitionStatus(SemesterStatus.ACTIVE) }) {
                            Text("Activar Semestre", fontSize = 11.sp)
                        }
                    }
                    SemesterStatus.ACTIVE -> {
                        OutlinedButton(onClick = { onTransitionStatus(SemesterStatus.CLOSING_RECORDS) }) {
                            Text("Pasar a Cierre de Actas", fontSize = 11.sp)
                        }
                    }
                    SemesterStatus.CLOSING_RECORDS -> {
                        Button(onClick = { onTransitionStatus(SemesterStatus.CLOSED) }) {
                            Text("Cerrar Semestre (Solo Lectura)", fontSize = 11.sp)
                        }
                    }
                    SemesterStatus.CLOSED -> Unit
                }
            }
        }
    }
}

/**
 * Diálogo modal para **"Aperturar Nuevo Semestre desde Anterior"**.
 *
 * Permite configurar nombre, duración en días, plazo adicional para cierre de actas (`recordsCloseDate`),
 * estado inicial (`PLANNING` o `ACTIVE`) y la opción de clonar la estructura de cursos de un período previo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenSemesterFromPreviousDialog(
    existingSemesters: List<Semester>,
    onDismiss: () -> Unit,
    onConfirm: (Semester, String?) -> Unit
) {
    var name by remember { mutableStateOf("2026-II") }
    var durationDaysText by remember { mutableStateOf("120") }
    var recordsGraceDaysText by remember { mutableStateOf("7") }
    var initialStatus by remember { mutableStateOf(SemesterStatus.PLANNING) }
    var cloneFromPrevious by remember { mutableStateOf(existingSemesters.isNotEmpty()) }
    var selectedSourceSemester by remember(existingSemesters) {
        mutableStateOf(existingSemesters.firstOrNull())
    }
    var sourceDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aperturar Semestre Académico") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del Semestre (Ej: 2026-II)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationDaysText,
                        onValueChange = { durationDaysText = it },
                        label = { Text("Duración (días)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = recordsGraceDaysText,
                        onValueChange = { recordsGraceDaysText = it },
                        label = { Text("Actas (+días)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Estado inicial:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = initialStatus == SemesterStatus.PLANNING,
                        onClick = { initialStatus = SemesterStatus.PLANNING },
                        label = { Text("Planificación", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = initialStatus == SemesterStatus.ACTIVE,
                        onClick = { initialStatus = SemesterStatus.ACTIVE },
                        label = { Text("Activo", fontSize = 11.sp) }
                    )
                }

                if (existingSemesters.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Clonar estructura de cursos del período anterior",
                                fontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = cloneFromPrevious,
                            onCheckedChange = { cloneFromPrevious = it }
                        )
                    }

                    if (cloneFromPrevious) {
                        ExposedDropdownMenuBox(
                            expanded = sourceDropdownExpanded,
                            onExpandedChange = { sourceDropdownExpanded = !sourceDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedSourceSemester?.name ?: "Seleccionar período",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Semestre origen a clonar") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceDropdownExpanded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                            )
                            ExposedDropdownMenu(
                                expanded = sourceDropdownExpanded,
                                onDismissRequest = { sourceDropdownExpanded = false }
                            ) {
                                existingSemesters.forEach { sem ->
                                    DropdownMenuItem(
                                        text = { Text("${sem.name} (${semesterStatusVisuals(sem.status).label})") },
                                        onClick = {
                                            selectedSourceSemester = sem
                                            sourceDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    val durationDays = (durationDaysText.toLongOrNull() ?: 120L).coerceAtLeast(1L)
                    val graceDays = (recordsGraceDaysText.toLongOrNull() ?: 7L).coerceAtLeast(0L)
                    val dayMs = 24L * 60L * 60L * 1000L
                    val endDate = now + (durationDays * dayMs)
                    val recordsCloseDate = endDate + (graceDays * dayMs)

                    val newSemester = Semester(
                        id = UUID.randomUUID().toString(),
                        name = name.trim(),
                        startDate = now,
                        endDate = endDate,
                        status = initialStatus,
                        recordsCloseDate = recordsCloseDate
                    )
                    val sourceId = if (cloneFromPrevious) selectedSourceSemester?.id else null
                    onConfirm(newSemester, sourceId)
                },
                enabled = name.isNotBlank() && (!cloneFromPrevious || selectedSourceSemester != null)
            ) {
                Text("Aperturar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
