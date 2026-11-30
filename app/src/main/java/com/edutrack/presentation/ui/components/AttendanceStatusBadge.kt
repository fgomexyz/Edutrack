package com.edutrack.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edutrack.domain.model.AttendanceStatus

@Composable
fun AttendanceStatusBadge(
    status: AttendanceStatus,
    modifier: Modifier = Modifier
) {
    val (backgroundColor, textColor, label) = when (status) {
        AttendanceStatus.PRESENT -> Triple(
            Color(0xFFE8F5E9),
            Color(0xFF2E7D32),
            "PRESENTE"
        )
        AttendanceStatus.LATE -> Triple(
            Color(0xFFFFF8E1),
            Color(0xFFF57F17),
            "TARDE"
        )
        AttendanceStatus.ABSENT -> Triple(
            Color(0xFFFFEBEE),
            Color(0xFFC62828),
            "FALTA"
        )
        AttendanceStatus.JUSTIFIED -> Triple(
            Color(0xFFE3F2FD),
            Color(0xFF1565C0),
            "JUSTIFICADO"
        )
    }

    Box(
        modifier = modifier
            .background(color = backgroundColor, shape = RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
