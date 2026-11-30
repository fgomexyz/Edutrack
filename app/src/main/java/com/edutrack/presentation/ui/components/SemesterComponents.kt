package com.edutrack.presentation.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus

/**
 * Representación visual estandarizada de un [SemesterStatus].
 */
data class SemesterStatusStyle(
    val label: String,
    val contentColor: Color,
    val containerColor: Color
)

/**
 * Mapea cada estado del ciclo de vida del semestre a su etiqueta legible y paleta de colores.
 */
fun semesterStatusVisuals(status: SemesterStatus): SemesterStatusStyle {
    return when (status) {
        SemesterStatus.PLANNING -> SemesterStatusStyle(
            label = "Planificación",
            contentColor = Color(0xFF1565C0),
            containerColor = Color(0xFFE3F2FD)
        )
        SemesterStatus.ACTIVE -> SemesterStatusStyle(
            label = "Activo",
            contentColor = Color(0xFF2E7D32),
            containerColor = Color(0xFFE8F5E9)
        )
        SemesterStatus.CLOSING_RECORDS -> SemesterStatusStyle(
            label = "Cierre de Actas",
            contentColor = Color(0xFFEF6C00),
            containerColor = Color(0xFFFFF3E0)
        )
        SemesterStatus.CLOSED -> SemesterStatusStyle(
            label = "Cerrado (Histórico)",
            contentColor = Color(0xFFC62828),
            containerColor = Color(0xFFFFEBEE)
        )
    }
}

/**
 * Selector global de semestre académico para la barra superior (`TopAppBar`).
 *
 * Permite alternar entre períodos activos, en cierre o históricos cerrados,
 * propagando el cambio de forma reactiva a todos los ViewModels dependientes.
 */
@Composable
fun GlobalSemesterSelector(
    semesters: List<Semester>,
    selectedSemester: Semester?,
    onSelectSemester: (Semester) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            tonalElevation = 2.dp,
            modifier = Modifier.clickable(enabled = semesters.isNotEmpty()) { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (selectedSemester?.isReadOnly == true) Icons.Default.Lock else Icons.Default.CalendarMonth,
                    contentDescription = "Semestre seleccionado",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = selectedSemester?.name ?: "Sin semestre",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Cambiar semestre",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            semesters.forEach { semester ->
                val style = semesterStatusVisuals(semester.status)
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = semester.name,
                                fontWeight = if (semester.id == selectedSemester?.id) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = style.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = style.contentColor,
                                modifier = Modifier
                                    .background(style.containerColor, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectSemester(semester)
                    }
                )
            }
        }
    }
}

/**
 * Banner informativo que advierte al usuario cuando está consultando un período [SemesterStatus.CLOSED].
 */
@Composable
fun HistoricalModeBanner(
    semester: Semester?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = semester?.isReadOnly == true) {
        if (semester != null) {
            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = Color(0xFFE65100),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Modo consulta / histórico (${semester.name})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFFE65100)
                        )
                        Text(
                            text = "Este período está cerrado; las operaciones de escritura están bloqueadas para proteger la integridad académica.",
                            fontSize = 11.sp,
                            color = Color(0xFF6D4C41)
                        )
                    }
                }
            }
        }
    }
}
