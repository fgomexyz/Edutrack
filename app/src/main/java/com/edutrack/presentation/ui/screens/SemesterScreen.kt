package com.edutrack.presentation.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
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
    onUpdateSemester: (Semester) -> Unit,
    onTransitionStatus: (Semester, SemesterStatus) -> Unit,
    onDeleteSemester: (String) -> Unit,
    onNavigateToJustifications: () -> Unit,
    onDismissOperationState: () -> Unit,
    showOpenDialogExternal: Boolean = false,
    onDismissExternalDialog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showOpenDialogInternal by remember { mutableStateOf(false) }
    var editingSemester by remember { mutableStateOf<Semester?>(null) }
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
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(semesterUiState.semesters, key = { it.id }) { semester ->
                    val progress = semesterUiState.progressBySemester[semester.id]
                        ?: SemesterProgressSummary(semesterId = semester.id)
                    SemesterProgressCard(
                        semester = semester,
                        progress = progress,
                        isSelectedGlobal = semesterUiState.currentSemester?.id == semester.id,
                        dateFormat = dateFormat,
                        onEditSemester = { editingSemester = semester },
                        onTransitionStatus = { newStatus -> onTransitionStatus(semester, newStatus) },
                        onDeleteSemester = { onDeleteSemester(semester.id) },
                        onNavigateToJustifications = onNavigateToJustifications
                    )
                }
            }
        }
    }

    if (showOpenDialog || editingSemester != null) {
        val targetToEdit = editingSemester
        OpenSemesterFromPreviousDialog(
            existingSemesters = semesterUiState.semesters,
            initialSemester = targetToEdit,
            onDismiss = {
                showOpenDialogInternal = false
                editingSemester = null
                onDismissExternalDialog()
            },
            onConfirm = { configuredSemester, sourceSemesterId ->
                if (targetToEdit == null) {
                    onOpenSemesterFromPrevious(configuredSemester, sourceSemesterId)
                    showOpenDialogInternal = false
                    onDismissExternalDialog()
                } else {
                    onUpdateSemester(configuredSemester)
                    editingSemester = null
                }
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
    onEditSemester: () -> Unit,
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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (semester.status != SemesterStatus.CLOSED) {
                        IconButton(onClick = onEditSemester) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar semestre",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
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
 * Diálogo modal para **"Aperturar Nuevo Semestre desde Anterior"** o **editar un semestre existente**.
 *
 * Permite ajustar nombre, fecha de inicio, duración en días, plazo adicional para cierre de actas
 * (`recordsCloseDate`), estado y, al crear un período nuevo, clonar la estructura de cursos de un período previo.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OpenSemesterFromPreviousDialog(
    existingSemesters: List<Semester>,
    initialSemester: Semester? = null,
    onDismiss: () -> Unit,
    onConfirm: (Semester, String?) -> Unit
) {
    val isEditing = initialSemester != null
    val dayMs = 24L * 60L * 60L * 1000L
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", LocalLocale.current.platformLocale)

    val initialDurationDays = initialSemester?.let {
        ((it.endDate - it.startDate) / dayMs).coerceAtLeast(1L)
    } ?: 120L
    val initialGraceDays = initialSemester?.let {
        ((it.effectiveRecordsCloseDate - it.endDate) / dayMs).coerceAtLeast(0L)
    } ?: 7L

    var name by remember(initialSemester) { mutableStateOf(initialSemester?.name ?: "2026-II") }
    var startDateMillis by remember(initialSemester) {
        mutableLongStateOf(initialSemester?.startDate ?: System.currentTimeMillis())
    }
    var durationDaysText by remember(initialSemester) { mutableStateOf(initialDurationDays.toString()) }
    var recordsGraceDaysText by remember(initialSemester) { mutableStateOf(initialGraceDays.toString()) }
    var selectedStatus by remember(initialSemester) {
        mutableStateOf(initialSemester?.status ?: SemesterStatus.PLANNING)
    }
    var showDatePicker by remember { mutableStateOf(false) }

    var cloneFromPrevious by remember(initialSemester, existingSemesters) {
        mutableStateOf(!isEditing && existingSemesters.isNotEmpty())
    }
    var selectedSourceSemester by remember(existingSemesters) {
        mutableStateOf(existingSemesters.firstOrNull())
    }
    var sourceDropdownExpanded by remember { mutableStateOf(false) }

    val parsedDurationDays = durationDaysText.toLongOrNull()?.takeIf { it > 0L }
    val parsedGraceDays = recordsGraceDaysText.toLongOrNull()?.takeIf { it >= 0L }
    val previewEndDate = parsedDurationDays?.let { startDateMillis + it * dayMs }
    val previewRecordsCloseDate = if (previewEndDate != null && parsedGraceDays != null) {
        previewEndDate + parsedGraceDays * dayMs
    } else {
        null
    }

    val availableStatuses = if (isEditing) {
        listOf(SemesterStatus.PLANNING, SemesterStatus.ACTIVE, SemesterStatus.CLOSING_RECORDS)
    } else {
        listOf(SemesterStatus.PLANNING, SemesterStatus.ACTIVE)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isEditing) "Editar Semestre Académico" else "Aperturar Semestre Académico")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del Semestre (Ej: 2026-II)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = dateFormat.format(Date(startDateMillis)),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Fecha de inicio") },
                        trailingIcon = {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Seleccionar fecha")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showDatePicker = true }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationDaysText,
                        onValueChange = { durationDaysText = it.filter(Char::isDigit) },
                        label = { Text("Duración (días)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = recordsGraceDaysText,
                        onValueChange = { recordsGraceDaysText = it.filter(Char::isDigit) },
                        label = { Text("Actas (+días)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (previewEndDate != null && previewRecordsCloseDate != null) {
                    Text(
                        text = "Fin: ${dateFormat.format(Date(previewEndDate))} · Cierre actas: ${dateFormat.format(Date(previewRecordsCloseDate))}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = "Ingresa una duración mayor a 0 días y días de actas válidos.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    text = if (isEditing) "Estado del semestre:" else "Estado inicial:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    availableStatuses.forEach { statusOption ->
                        val label = when (statusOption) {
                            SemesterStatus.PLANNING -> "Planificación"
                            SemesterStatus.ACTIVE -> "Activo"
                            SemesterStatus.CLOSING_RECORDS -> "Cierre de Actas"
                            SemesterStatus.CLOSED -> "Cerrado"
                        }
                        FilterChip(
                            selected = selectedStatus == statusOption,
                            onClick = { selectedStatus = statusOption },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                if (!isEditing && existingSemesters.isNotEmpty()) {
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
                    val endDate = previewEndDate ?: return@Button
                    val recordsCloseDate = previewRecordsCloseDate ?: return@Button
                    val configuredSemester = Semester(
                        id = initialSemester?.id ?: UUID.randomUUID().toString(),
                        name = name.trim(),
                        startDate = startDateMillis,
                        endDate = endDate,
                        status = selectedStatus,
                        recordsCloseDate = recordsCloseDate
                    )
                    val sourceId = if (!isEditing && cloneFromPrevious) selectedSourceSemester?.id else null
                    onConfirm(configuredSemester, sourceId)
                },
                enabled = name.isNotBlank() &&
                    previewEndDate != null &&
                    previewRecordsCloseDate != null &&
                    (isEditing || !cloneFromPrevious || selectedSourceSemester != null)
            ) {
                Text(if (isEditing) "Guardar" else "Aperturar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localMillisToUtcPickerMillis(startDateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { pickedUtcMillis ->
                            startDateMillis = utcPickerMillisToLocalStartOfDay(pickedUtcMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun localMillisToUtcPickerMillis(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH)
        )
    }
    return utcCal.timeInMillis
}

private fun utcPickerMillisToLocalStartOfDay(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val localCal = Calendar.getInstance().apply {
        clear()
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
    }
    return localCal.timeInMillis
}
