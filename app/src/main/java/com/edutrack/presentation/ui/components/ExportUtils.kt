package com.edutrack.presentation.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import com.edutrack.domain.model.AcademicReport
import com.edutrack.domain.model.CourseAttendanceReport
import com.edutrack.domain.model.StudentAttendanceReport
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Utilidades de exportación de reportes académicos para EduTrack.
 *
 * Guarda los archivos directamente en la carpeta **Descargas** del dispositivo
 * sin abrir ningún diálogo de compartir.
 *
 * - **PDF (Learning Analytics):** Genera un informe ejecutivo A4 estructurado en 4 bloques
 *   (Cabecera Ejecutiva, 4 KPI Cards, Bullet Chart comparativo con umbral del 70% y Tabla
 *   de Asignaturas con estados) más una sección de **Foco de Intervención Temprana** con
 *   paginación automática.
 * - **Excel (.xlsx):** Genera 3 hojas (`Resumen General`, `Cursos y Asistencia` y
 *   `Detalle Estudiantes`).
 */
object ExportUtils {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_LEFT = 32f
    private const val MARGIN_RIGHT = 563f
    private const val CONTENT_WIDTH = MARGIN_RIGHT - MARGIN_LEFT
    private const val PAGE_BOTTOM_LIMIT = 790f

    // Paleta institucional
    private val COLOR_PRIMARY = Color.rgb(21, 101, 192)       // #1565C0
    private val COLOR_INDIGO = Color.rgb(79, 70, 229)         // #4F46E5
    private val COLOR_DARK = Color.rgb(15, 23, 42)            // #0F172A
    private val COLOR_SLATE = Color.rgb(71, 85, 105)          // #475569
    private val COLOR_MUTED = Color.rgb(100, 116, 139)        // #64748B
    private val COLOR_BORDER = Color.rgb(226, 232, 240)       // #E2E8F0
    private val COLOR_SURFACE = Color.rgb(248, 250, 252)      // #F8FAFC
    private val COLOR_TRACK = Color.rgb(241, 245, 249)        // #F1F5F9

    private val COLOR_SUCCESS = Color.rgb(5, 150, 105)        // #059669
    private val COLOR_SUCCESS_BG = Color.rgb(220, 252, 231)   // #DCFCE7
    private val COLOR_SUCCESS_TXT = Color.rgb(22, 101, 52)    // #166534

    private val COLOR_WARN = Color.rgb(217, 119, 6)           // #D97706
    private val COLOR_WARN_BG = Color.rgb(254, 243, 199)      // #FEF3C7
    private val COLOR_WARN_TXT = Color.rgb(146, 64, 14)       // #92400E

    private val COLOR_DANGER = Color.rgb(220, 38, 38)         // #DC2626
    private val COLOR_DANGER_DARK = Color.rgb(185, 28, 28)    // #B91C1C
    private val COLOR_DANGER_BG = Color.rgb(254, 226, 226)    // #FEE2E2
    private val COLOR_DANGER_TXT = Color.rgb(153, 27, 27)     // #991B1B

    // ─────────────────────────────────────────────────────────────────────────
    // PDF (Learning Analytics)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Genera un PDF analítico con el reporte académico y lo guarda en Descargas.
     *
     * @param semesterName Nombre legible del semestre (ej. "Semestre 2026-II"). Si está vacío
     *                     se usa `report.semesterName` o `report.semesterId`.
     * @return URI del archivo guardado, o `null` si ocurrió un error.
     */
    fun exportToPdf(
        context: Context,
        report: AcademicReport,
        semesterName: String = ""
    ): Uri? {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "EduTrack_Reporte_$timestamp.pdf"
        val mimeType = "application/pdf"
        val resolvedSemesterName = semesterName.ifBlank {
            report.semesterName.ifBlank { report.semesterId }
        }

        return saveToDownloads(context, fileName, mimeType) { outputStream ->
            writePdfContent(outputStream, report, resolvedSemesterName)
        }
    }

    private fun writePdfContent(
        outputStream: OutputStream,
        report: AcademicReport,
        semesterLabel: String
    ) {
        val pdfDocument = PdfDocument()
        var pageNumber = 1
        var page = pdfDocument.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        )
        var canvas = page.canvas

        fun nextPage(): Float {
            drawFooter(canvas, pageNumber, semesterLabel)
            pdfDocument.finishPage(page)
            pageNumber++
            page = pdfDocument.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            canvas = page.canvas
            return drawContinuationHeader(canvas, semesterLabel)
        }

        fun ensureSpace(currentY: Float, requiredHeight: Float): Float {
            return if (currentY + requiredHeight > PAGE_BOTTOM_LIMIT) {
                nextPage()
            } else {
                currentY
            }
        }

        // Bloque A: Cabecera Ejecutiva Institucional
        var y = drawExecutiveHeader(canvas, report, semesterLabel)

        // Bloque B: 4 Tarjetas de KPIs
        y = drawKpiCards(canvas, report, y + 10f)

        // Bloque C: Gráfico Comparativo de Barras Horizontales con Umbral (Bullet Chart)
        val activeCourses = report.courseReports
            .filter { it.totalSessions > 0 }
            .sortedBy { it.averageAttendanceRate }
        val chartHeightEstimate = if (activeCourses.isEmpty()) 70f else 62f + activeCourses.size * 24f
        y = ensureSpace(y + 16f, chartHeightEstimate)
        y = drawBulletChart(canvas, activeCourses, y)

        // Bloque D: Tabla Estructurada con Indicadores de Estado
        val orderedCourses = activeCourses + report.courseReports.filter { it.totalSessions == 0 }
        y = ensureSpace(y + 18f, 70f)
        y = drawCoursesTableHeader(canvas, y)
        if (orderedCourses.isEmpty()) {
            y = drawEmptyTableRow(canvas, y, "No hay asignaturas registradas en este período.")
        } else {
            orderedCourses.forEachIndexed { index, course ->
                if (y + 22f > PAGE_BOTTOM_LIMIT) {
                    y = nextPage()
                    y = drawCoursesTableHeader(canvas, y)
                }
                y = drawCourseTableRow(canvas, course, index, y)
            }
        }

        // Bloque E (Alto Valor): Foco de Intervención Temprana
        val atRiskEntries = orderedCourses.flatMap { course ->
            course.studentReports
                .filter { it.isAtRisk }
                .map { student -> course.courseCode.uppercase(Locale.getDefault()) to student }
        }.sortedBy { it.second.attendanceRate }

        y = ensureSpace(y + 18f, 68f)
        y = drawInterventionSectionHeader(canvas, atRiskEntries.size, y)
        if (atRiskEntries.isEmpty()) {
            drawNoRiskBanner(canvas, y)
        } else {
            y = drawInterventionTableHeader(canvas, y)
            atRiskEntries.forEachIndexed { index, (courseCode, student) ->
                if (y + 20f > PAGE_BOTTOM_LIMIT) {
                    y = nextPage()
                    y = drawInterventionTableHeader(canvas, y)
                }
                y = drawInterventionRow(canvas, courseCode, student, index, y)
            }
        }

        drawFooter(canvas, pageNumber, semesterLabel)
        pdfDocument.finishPage(page)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }

    private fun drawExecutiveHeader(
        canvas: Canvas,
        report: AcademicReport,
        semesterLabel: String
    ): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Barra superior de acento institucional
        paint.color = COLOR_PRIMARY
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 6f, paint)

        // Logotipo minimalista "ET"
        val logoRect = RectF(MARGIN_LEFT, 20f, MARGIN_LEFT + 30f, 50f)
        paint.color = COLOR_PRIMARY
        canvas.drawRoundRect(logoRect, 6f, 6f, paint)

        paint.color = Color.WHITE
        paint.textSize = 13f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("ET", logoRect.centerX(), logoRect.centerY() + 4.5f, paint)

        // Marca y título a la izquierda
        paint.textAlign = Paint.Align.LEFT
        paint.color = COLOR_PRIMARY
        paint.textSize = 16f
        paint.isFakeBoldText = true
        canvas.drawText("EduTrack", MARGIN_LEFT + 38f, 34f, paint)

        paint.color = COLOR_DARK
        paint.textSize = 10.5f
        paint.isFakeBoldText = true
        canvas.drawText("Informe Analítico de Asistencia y Riesgo Académico", MARGIN_LEFT + 38f, 48f, paint)

        paint.color = COLOR_SLATE
        paint.textSize = 9.5f
        paint.isFakeBoldText = false
        canvas.drawText("Período académico: $semesterLabel", MARGIN_LEFT, 68f, paint)

        // Fecha/hora a la derecha
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        paint.textAlign = Paint.Align.RIGHT
        paint.color = COLOR_MUTED
        paint.textSize = 8.5f
        canvas.drawText("Emitido: ${dateFormat.format(Date(report.generatedAt))}", MARGIN_RIGHT, 30f, paint)

        // Insignia (Badge) de salud académica
        val (badgeText, badgeBg, badgeFg) = when {
            report.totalSessions == 0 -> Triple(
                "Sin actividad registrada",
                COLOR_TRACK,
                COLOR_SLATE
            )
            report.globalAttendanceRate < 70.0 || report.totalStudentsAtRisk >= 5 -> Triple(
                "Alerta Crítica: ${report.totalStudentsAtRisk} en riesgo",
                COLOR_DANGER_BG,
                COLOR_DANGER_TXT
            )
            report.totalStudentsAtRisk > 0 -> Triple(
                "Alerta Moderada: ${report.totalStudentsAtRisk} en riesgo",
                COLOR_WARN_BG,
                COLOR_WARN_TXT
            )
            else -> Triple(
                "Salud Óptima: 0 en riesgo",
                COLOR_SUCCESS_BG,
                COLOR_SUCCESS_TXT
            )
        }

        paint.textSize = 8.5f
        paint.isFakeBoldText = true
        val badgeTextWidth = paint.measureText(badgeText)
        val badgeRect = RectF(
            MARGIN_RIGHT - badgeTextWidth - 18f,
            39f,
            MARGIN_RIGHT,
            58f
        )
        paint.color = badgeBg
        canvas.drawRoundRect(badgeRect, 10f, 10f, paint)

        paint.color = badgeFg
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(badgeText, badgeRect.centerX(), badgeRect.centerY() + 3f, paint)

        // Divisor inferior de cabecera
        paint.color = COLOR_BORDER
        paint.strokeWidth = 1f
        canvas.drawLine(MARGIN_LEFT, 78f, MARGIN_RIGHT, 78f, paint)

        return 78f
    }

    private fun drawContinuationHeader(canvas: Canvas, semesterLabel: String): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = COLOR_PRIMARY
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 4f, paint)

        paint.color = COLOR_MUTED
        paint.textSize = 8.5f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("EduTrack • Informe Analítico ($semesterLabel) — Continuación", MARGIN_LEFT, 24f, paint)

        paint.color = COLOR_BORDER
        paint.strokeWidth = 0.8f
        canvas.drawLine(MARGIN_LEFT, 32f, MARGIN_RIGHT, 32f, paint)
        return 44f
    }

    private fun drawKpiCards(canvas: Canvas, report: AcademicReport, startY: Float): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val gap = 9f
        val cardWidth = (CONTENT_WIDTH - gap * 3f) / 4f
        val cardHeight = 68f

        val activeCourses = report.courseReports.filter { it.totalSessions > 0 }
        val inactiveCoursesCount = (report.totalCourses - activeCourses.size).coerceAtLeast(0)
        val avgSessions = if (activeCourses.isNotEmpty()) {
            formatDecimal1(report.totalSessions.toDouble() / activeCourses.size)
        } else {
            "0.0"
        }

        val riskCourses = report.courseReports
            .filter { it.studentsAtRiskCount > 0 }
            .sortedByDescending { it.studentsAtRiskCount }
        val riskContext = when {
            report.totalStudentsAtRisk == 0 -> "Sin casos bajo umbral"
            riskCourses.isEmpty() -> "Meta: ≥ 70.0%"
            else -> "En: ${riskCourses.take(2).joinToString(", ") { it.courseCode.uppercase(Locale.getDefault()) }}"
        }

        data class KpiCardData(
            val title: String,
            val value: String,
            val subtitle: String,
            val accentColor: Int
        )

        val cards = listOf(
            KpiCardData(
                title = "CURSOS ACTIVOS",
                value = "${activeCourses.size} / ${report.totalCourses}",
                subtitle = if (inactiveCoursesCount > 0) "$inactiveCoursesCount sin sesiones" else "100% con actividad",
                accentColor = COLOR_PRIMARY
            ),
            KpiCardData(
                title = "SESIONES IMPARTIDAS",
                value = "${report.totalSessions}",
                subtitle = "Prom: $avgSessions ses./activo",
                accentColor = COLOR_INDIGO
            ),
            KpiCardData(
                title = "ASISTENCIA REAL",
                value = "${formatDecimal1(report.globalAttendanceRate)}%",
                subtitle = "Meta inst.: ≥ 70.0%",
                accentColor = if (report.globalAttendanceRate >= 70.0) COLOR_SUCCESS else COLOR_DANGER
            ),
            KpiCardData(
                title = "EN RIESGO (< 70%)",
                value = "${report.totalStudentsAtRisk}",
                subtitle = riskContext,
                accentColor = if (report.totalStudentsAtRisk > 0) COLOR_DANGER else COLOR_SUCCESS
            )
        )

        cards.forEachIndexed { idx, card ->
            val left = MARGIN_LEFT + idx * (cardWidth + gap)
            val right = left + cardWidth
            val rect = RectF(left, startY, right, startY + cardHeight)

            // Fondo y borde de tarjeta
            paint.style = Paint.Style.FILL
            paint.color = COLOR_SURFACE
            canvas.drawRoundRect(rect, 6f, 6f, paint)

            paint.style = Paint.Style.STROKE
            paint.color = COLOR_BORDER
            paint.strokeWidth = 0.8f
            canvas.drawRoundRect(rect, 6f, 6f, paint)

            // Franja de acento superior
            paint.style = Paint.Style.FILL
            paint.color = card.accentColor
            canvas.drawRoundRect(RectF(left, startY, right, startY + 3.5f), 2f, 2f, paint)

            // Título
            paint.textAlign = Paint.Align.LEFT
            paint.color = COLOR_MUTED
            paint.textSize = 7f
            paint.isFakeBoldText = true
            canvas.drawText(card.title, left + 8f, startY + 16f, paint)

            // Valor principal
            paint.color = COLOR_DARK
            paint.textSize = 17f
            paint.isFakeBoldText = true
            canvas.drawText(card.value, left + 8f, startY + 40f, paint)

            // Subtítulo comparativo
            paint.color = COLOR_SLATE
            paint.textSize = 7.3f
            paint.isFakeBoldText = false
            val truncatedSub = truncateText(card.subtitle, paint, cardWidth - 16f)
            canvas.drawText(truncatedSub, left + 8f, startY + 56f, paint)
        }

        return startY + cardHeight
    }

    private fun drawBulletChart(
        canvas: Canvas,
        activeCourses: List<CourseAttendanceReport>,
        startY: Float
    ): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var y = startY

        // Título de sección
        paint.textAlign = Paint.Align.LEFT
        paint.color = COLOR_DARK
        paint.textSize = 11f
        paint.isFakeBoldText = true
        canvas.drawText("Comparativa de Asistencia por Curso Activo", MARGIN_LEFT, y, paint)

        // Subtítulo
        paint.color = COLOR_MUTED
        paint.textSize = 8f
        paint.isFakeBoldText = false
        canvas.drawText("Ordenado de menor a mayor asistencia (prioridad de intervención)", MARGIN_LEFT, y + 12f, paint)

        // Leyenda rápida a la derecha
        drawChartLegend(canvas, y + 4f)
        y += 26f

        if (activeCourses.isEmpty()) {
            val emptyBox = RectF(MARGIN_LEFT, y, MARGIN_RIGHT, y + 32f)
            paint.color = COLOR_SURFACE
            canvas.drawRoundRect(emptyBox, 6f, 6f, paint)
            paint.color = COLOR_MUTED
            paint.textSize = 8.5f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(
                "No existen cursos con sesiones impartidas en el período seleccionado.",
                emptyBox.centerX(),
                emptyBox.centerY() + 3f,
                paint
            )
            return y + 38f
        }

        val barLeft = MARGIN_LEFT + 178f
        val barRight = MARGIN_RIGHT - 44f
        val barTotalWidth = barRight - barLeft
        val rowStep = 23f
        val barHeight = 13f
        val chartTop = y
        val chartBottom = y + activeCourses.size * rowStep

        // Líneas guía verticales tenues (0%, 50%, 100%)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.6f
        paint.color = COLOR_BORDER
        listOf(0f, 0.5f, 1.0f).forEach { pct ->
            val gx = barLeft + pct * barTotalWidth
            canvas.drawLine(gx, chartTop - 2f, gx, chartBottom, paint)
        }

        // Barras por curso
        paint.style = Paint.Style.FILL
        activeCourses.forEachIndexed { idx, course ->
            val rowY = chartTop + idx * rowStep
            val codeUpper = course.courseCode.uppercase(Locale.getDefault())
            val label = "$codeUpper (${normalizeCourseName(course.courseName)})"

            paint.textAlign = Paint.Align.LEFT
            paint.color = COLOR_DARK
            paint.textSize = 8f
            paint.isFakeBoldText = idx == 0 && course.averageAttendanceRate < 70.0
            canvas.drawText(truncateText(label, paint, 170f), MARGIN_LEFT, rowY + 10f, paint)

            // Pista gris
            val trackRect = RectF(barLeft, rowY, barRight, rowY + barHeight)
            paint.color = COLOR_TRACK
            canvas.drawRoundRect(trackRect, 3f, 3f, paint)

            // Barra de valor
            val pct = (course.averageAttendanceRate.toFloat() / 100f).coerceIn(0f, 1f)
            val fillWidth = (pct * barTotalWidth).coerceAtLeast(3f)
            paint.color = when {
                course.averageAttendanceRate < 70.0 -> COLOR_DANGER
                course.averageAttendanceRate < 80.0 -> COLOR_WARN
                else -> COLOR_SUCCESS
            }
            canvas.drawRoundRect(RectF(barLeft, rowY, barLeft + fillWidth, rowY + barHeight), 3f, 3f, paint)

            // Porcentaje a la derecha
            paint.textAlign = Paint.Align.RIGHT
            paint.color = when {
                course.averageAttendanceRate < 70.0 -> COLOR_DANGER_DARK
                course.averageAttendanceRate < 80.0 -> COLOR_WARN_TXT
                else -> COLOR_SUCCESS_TXT
            }
            paint.textSize = 8.5f
            paint.isFakeBoldText = true
            canvas.drawText("${formatDecimal1(course.averageAttendanceRate)}%", MARGIN_RIGHT, rowY + 10f, paint)
        }

        // Línea vertical punteada en 70%
        val thresholdX = barLeft + (0.70f * barTotalWidth)
        paint.style = Paint.Style.STROKE
        paint.color = COLOR_DANGER_DARK
        paint.strokeWidth = 1.3f
        paint.pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
        canvas.drawLine(thresholdX, chartTop - 4f, thresholdX, chartBottom + 4f, paint)
        paint.pathEffect = null

        // Eje X y etiqueta del umbral
        paint.style = Paint.Style.FILL
        paint.textSize = 7f
        paint.isFakeBoldText = false
        paint.color = COLOR_MUTED
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("0%", barLeft, chartBottom + 11f, paint)
        canvas.drawText("50%", barLeft + 0.5f * barTotalWidth, chartBottom + 11f, paint)
        canvas.drawText("100%", barRight, chartBottom + 11f, paint)

        paint.color = COLOR_DANGER_DARK
        paint.isFakeBoldText = true
        canvas.drawText("▲ Umbral Mínimo (70%)", thresholdX, chartBottom + 12f, paint)

        return chartBottom + 18f
    }

    private fun drawChartLegend(canvas: Canvas, y: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.textSize = 7f
        paint.isFakeBoldText = false
        paint.textAlign = Paint.Align.LEFT

        val items = listOf(
            Triple(COLOR_DANGER, "<70% Crítico", 378f),
            Triple(COLOR_WARN, "70-79% Atención", 436f),
            Triple(COLOR_SUCCESS, "≥80% Óptimo", 506f)
        )
        items.forEach { (color, text, x) ->
            paint.color = color
            canvas.drawRoundRect(RectF(x, y - 6f, x + 7f, y + 1f), 1.5f, 1.5f, paint)
            paint.color = COLOR_SLATE
            canvas.drawText(text, x + 10f, y, paint)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Bloque D: Tabla Estructurada de Cursos
    // ─────────────────────────────────────────────────────────────────────────

    private fun drawCoursesTableHeader(canvas: Canvas, startY: Float): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.textAlign = Paint.Align.LEFT
        paint.color = COLOR_DARK
        paint.textSize = 11f
        paint.isFakeBoldText = true
        canvas.drawText("Detalle Académico por Asignatura", MARGIN_LEFT, startY, paint)

        val headerTop = startY + 8f
        val headerBottom = headerTop + 20f
        paint.color = COLOR_DARK
        canvas.drawRoundRect(RectF(MARGIN_LEFT, headerTop, MARGIN_RIGHT, headerBottom), 4f, 4f, paint)

        paint.color = Color.WHITE
        paint.textSize = 8f
        paint.isFakeBoldText = true
        val textY = headerTop + 13f

        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("Código", MARGIN_LEFT + 6f, textY, paint)
        canvas.drawText("Asignatura", MARGIN_LEFT + 72f, textY, paint)

        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Sesiones", MARGIN_LEFT + 272f, textY, paint)
        canvas.drawText("Asistencia", MARGIN_LEFT + 336f, textY, paint)
        canvas.drawText("Riesgo", MARGIN_LEFT + 388f, textY, paint)

        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("Estado", MARGIN_LEFT + 402f, textY, paint)

        return headerBottom
    }

    private fun drawCourseTableRow(
        canvas: Canvas,
        course: CourseAttendanceReport,
        index: Int,
        rowTop: Float
    ): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rowHeight = 22f
        val rowBottom = rowTop + rowHeight

        // Fondo alternado
        paint.color = if (index % 2 == 0) Color.WHITE else COLOR_SURFACE
        canvas.drawRect(MARGIN_LEFT, rowTop, MARGIN_RIGHT, rowBottom, paint)

        // Borde inferior sutil
        paint.color = COLOR_BORDER
        paint.strokeWidth = 0.6f
        canvas.drawLine(MARGIN_LEFT, rowBottom, MARGIN_RIGHT, rowBottom, paint)

        val textY = rowTop + 14.5f
        paint.textSize = 8f

        // Código en mayúsculas
        paint.textAlign = Paint.Align.LEFT
        paint.color = COLOR_DARK
        paint.isFakeBoldText = true
        val codeText = truncateText(course.courseCode.uppercase(Locale.getDefault()), paint, 62f)
        canvas.drawText(codeText, MARGIN_LEFT + 6f, textY, paint)

        // Nombre normalizado
        paint.isFakeBoldText = false
        paint.color = COLOR_SLATE
        val nameText = truncateText(normalizeCourseName(course.courseName), paint, 154f)
        canvas.drawText(nameText, MARGIN_LEFT + 72f, textY, paint)

        // Sesiones (alineado derecha)
        paint.textAlign = Paint.Align.RIGHT
        paint.color = COLOR_DARK
        canvas.drawText("${course.totalSessions}", MARGIN_LEFT + 272f, textY, paint)

        // Asistencia (alineado derecha)
        val attendanceText = if (course.totalSessions == 0) "—" else "${formatDecimal1(course.averageAttendanceRate)} %"
        paint.isFakeBoldText = course.totalSessions > 0 && course.averageAttendanceRate < 70.0
        paint.color = when {
            course.totalSessions == 0 -> COLOR_MUTED
            course.averageAttendanceRate < 70.0 -> COLOR_DANGER_DARK
            else -> COLOR_DARK
        }
        canvas.drawText(attendanceText, MARGIN_LEFT + 336f, textY, paint)

        // En riesgo (alineado derecha)
        paint.isFakeBoldText = course.studentsAtRiskCount > 0
        paint.color = if (course.studentsAtRiskCount > 0) COLOR_DANGER_DARK else COLOR_SLATE
        canvas.drawText("${course.studentsAtRiskCount}", MARGIN_LEFT + 388f, textY, paint)

        // Pill de Estado
        val (statusText, statusBg, statusFg) = when {
            course.totalSessions == 0 -> Triple("Sin iniciar (Excluido)", COLOR_TRACK, COLOR_SLATE)
            course.averageAttendanceRate < 70.0 -> Triple("Crítico (Bajo umbral)", COLOR_DANGER_BG, COLOR_DANGER_TXT)
            course.studentsAtRiskCount > 0 -> Triple(
                "Atención (${course.studentsAtRiskCount} ${if (course.studentsAtRiskCount == 1) "caso" else "casos"})",
                COLOR_WARN_BG,
                COLOR_WARN_TXT
            )
            course.averageAttendanceRate < 80.0 -> Triple("Atención (Cerca umbral)", COLOR_WARN_BG, COLOR_WARN_TXT)
            else -> Triple("Óptimo", COLOR_SUCCESS_BG, COLOR_SUCCESS_TXT)
        }

        val pillRect = RectF(MARGIN_LEFT + 400f, rowTop + 4f, MARGIN_RIGHT - 4f, rowBottom - 4f)
        paint.color = statusBg
        canvas.drawRoundRect(pillRect, 4f, 4f, paint)

        paint.textAlign = Paint.Align.CENTER
        paint.color = statusFg
        paint.textSize = 7.2f
        paint.isFakeBoldText = true
        canvas.drawText(
            truncateText(statusText, paint, pillRect.width() - 6f),
            pillRect.centerX(),
            pillRect.centerY() + 2.5f,
            paint
        )

        return rowBottom
    }

    private fun drawEmptyTableRow(canvas: Canvas, rowTop: Float, message: String): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rowBottom = rowTop + 26f
        paint.color = COLOR_SURFACE
        canvas.drawRect(MARGIN_LEFT, rowTop, MARGIN_RIGHT, rowBottom, paint)
        paint.color = COLOR_MUTED
        paint.textSize = 8.5f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(message, (MARGIN_LEFT + MARGIN_RIGHT) / 2f, rowTop + 16f, paint)
        return rowBottom
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Bloque E: Foco de Intervención Temprana
    // ─────────────────────────────────────────────────────────────────────────

    private fun drawInterventionSectionHeader(canvas: Canvas, riskCount: Int, startY: Float): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.textAlign = Paint.Align.LEFT
        paint.color = COLOR_DARK
        paint.textSize = 11f
        paint.isFakeBoldText = true
        canvas.drawText("Foco de Intervención Temprana (< 70% Asistencia)", MARGIN_LEFT, startY, paint)

        paint.color = COLOR_MUTED
        paint.textSize = 8f
        paint.isFakeBoldText = false
        val desc = if (riskCount > 0) {
            "Estudiantes priorizados para seguimiento inmediato ($riskCount caso(s) detectado(s))"
        } else {
            "Seguimiento individual de estudiantes por debajo del umbral institucional"
        }
        canvas.drawText(desc, MARGIN_LEFT, startY + 12f, paint)
        return startY + 20f
    }

    private fun drawNoRiskBanner(canvas: Canvas, startY: Float): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(MARGIN_LEFT, startY, MARGIN_RIGHT, startY + 28f)
        paint.color = COLOR_SUCCESS_BG
        canvas.drawRoundRect(rect, 6f, 6f, paint)
        paint.color = COLOR_SUCCESS_TXT
        paint.textSize = 8.5f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(
            "✓ Sin estudiantes en riesgo académico (<70%) en el período actual.",
            rect.centerX(),
            rect.centerY() + 3f,
            paint
        )
        return startY + 32f
    }

    private fun drawInterventionTableHeader(canvas: Canvas, startY: Float): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val headerBottom = startY + 18f
        paint.color = COLOR_DANGER_DARK
        canvas.drawRoundRect(RectF(MARGIN_LEFT, startY, MARGIN_RIGHT, headerBottom), 4f, 4f, paint)

        paint.color = Color.WHITE
        paint.textSize = 7.8f
        paint.isFakeBoldText = true
        val textY = startY + 12f

        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("Estudiante", MARGIN_LEFT + 6f, textY, paint)
        canvas.drawText("ID / Código", MARGIN_LEFT + 190f, textY, paint)
        canvas.drawText("Curso", MARGIN_LEFT + 275f, textY, paint)

        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Asist. / Sesiones", MARGIN_LEFT + 435f, textY, paint)
        canvas.drawText("Tasa Actual", MARGIN_RIGHT - 8f, textY, paint)

        return headerBottom
    }

    private fun drawInterventionRow(
        canvas: Canvas,
        courseCode: String,
        student: StudentAttendanceReport,
        index: Int,
        rowTop: Float
    ): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rowHeight = 19f
        val rowBottom = rowTop + rowHeight

        paint.color = if (index % 2 == 0) Color.WHITE else COLOR_SURFACE
        canvas.drawRect(MARGIN_LEFT, rowTop, MARGIN_RIGHT, rowBottom, paint)

        paint.color = COLOR_BORDER
        paint.strokeWidth = 0.5f
        canvas.drawLine(MARGIN_LEFT, rowBottom, MARGIN_RIGHT, rowBottom, paint)

        val textY = rowTop + 13f
        paint.textSize = 8f

        paint.textAlign = Paint.Align.LEFT
        paint.color = COLOR_DARK
        paint.isFakeBoldText = true
        val studentLabel = student.studentName.ifBlank { "Estudiante (${student.studentId})" }
        canvas.drawText(truncateText(studentLabel, paint, 178f), MARGIN_LEFT + 6f, textY, paint)

        paint.isFakeBoldText = false
        paint.color = COLOR_SLATE
        val codeLabel = student.studentCode.ifBlank { student.studentId.take(10) }
        canvas.drawText(truncateText(codeLabel, paint, 80f), MARGIN_LEFT + 190f, textY, paint)
        canvas.drawText(truncateText(courseCode, paint, 80f), MARGIN_LEFT + 275f, textY, paint)

        val validCount = student.presentCount + student.lateCount + student.justifiedCount
        paint.textAlign = Paint.Align.RIGHT
        paint.color = COLOR_DARK
        canvas.drawText("$validCount / ${student.totalSessions} (Faltas: ${student.absentCount})", MARGIN_LEFT + 435f, textY, paint)

        paint.color = COLOR_DANGER_DARK
        paint.isFakeBoldText = true
        canvas.drawText("${formatDecimal1(student.attendanceRate)} %", MARGIN_RIGHT - 8f, textY, paint)

        return rowBottom
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int, semesterLabel: String) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = COLOR_BORDER
        paint.strokeWidth = 0.8f
        canvas.drawLine(MARGIN_LEFT, 812f, MARGIN_RIGHT, 812f, paint)

        paint.color = COLOR_MUTED
        paint.textSize = 7.5f
        paint.isFakeBoldText = false
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("EduTrack Learning Analytics • $semesterLabel", MARGIN_LEFT, 825f, paint)

        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Página $pageNumber", MARGIN_RIGHT, 825f, paint)
    }

    private fun normalizeCourseName(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Sin nombre"
        // Si todo viene en minúsculas o todo en mayúsculas, normaliza a Title Case respetando palabras cortas
        val isAllLower = trimmed == trimmed.lowercase(Locale.getDefault())
        val isAllUpper = trimmed == trimmed.uppercase(Locale.getDefault()) && trimmed.length > 4
        if (!isAllLower && !isAllUpper) return trimmed

        val connectors = setOf("de", "del", "la", "las", "el", "los", "y", "e", "en", "para", "con")
        return trimmed.lowercase(Locale.getDefault())
            .split(Regex("\\s+"))
            .mapIndexed { idx, word ->
                if (idx > 0 && word in connectors) word
                else word.replaceFirstChar { it.titlecase(Locale.getDefault()) }
            }
            .joinToString(" ")
    }

    private fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
            end--
        }
        return text.substring(0, end) + ellipsis
    }

    private fun formatDecimal1(value: Double): String {
        return String.format(Locale.US, "%.1f", value)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // EXCEL
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Genera un archivo Excel `.xlsx` con el reporte académico y lo guarda en Descargas.
     *
     * @return URI del archivo guardado.
     */
    fun exportToExcel(
        context: Context,
        report: AcademicReport,
        semesterName: String = ""
    ): Uri? {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "EduTrack_Datos_$timestamp.xlsx"
        val mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        val resolvedSemesterName = semesterName.ifBlank {
            report.semesterName.ifBlank { report.semesterId }
        }

        return saveToDownloads(context, fileName, mimeType) { outputStream ->
            writeExcelContent(outputStream, report, resolvedSemesterName)
        }
    }

    private fun writeExcelContent(
        outputStream: OutputStream,
        report: AcademicReport,
        semesterLabel: String
    ) {
        val workbook = XSSFWorkbook()

        // Hoja 1: Resumen General
        val summarySheet = workbook.createSheet("Resumen General")
        summarySheet.createRow(0).also {
            it.createCell(0).setCellValue("Métrica")
            it.createCell(1).setCellValue("Valor")
        }
        summarySheet.createRow(1).also {
            it.createCell(0).setCellValue("Período Académico")
            it.createCell(1).setCellValue(semesterLabel)
        }
        summarySheet.createRow(2).also {
            it.createCell(0).setCellValue("Total Cursos")
            it.createCell(1).setCellValue(report.totalCourses.toDouble())
        }
        summarySheet.createRow(3).also {
            it.createCell(0).setCellValue("Cursos Activos (con sesiones > 0)")
            it.createCell(1).setCellValue(report.courseReports.count { it.totalSessions > 0 }.toDouble())
        }
        summarySheet.createRow(4).also {
            it.createCell(0).setCellValue("Total Sesiones")
            it.createCell(1).setCellValue(report.totalSessions.toDouble())
        }
        summarySheet.createRow(5).also {
            it.createCell(0).setCellValue("Tasa de Asistencia Global (%)")
            it.createCell(1).setCellValue(report.globalAttendanceRate)
        }
        summarySheet.createRow(6).also {
            it.createCell(0).setCellValue("Total Estudiantes en Riesgo (<70%)")
            it.createCell(1).setCellValue(report.totalStudentsAtRisk.toDouble())
        }

        // Hoja 2: Cursos
        val coursesSheet = workbook.createSheet("Cursos y Asistencia")
        coursesSheet.createRow(0).also {
            it.createCell(0).setCellValue("Código")
            it.createCell(1).setCellValue("Nombre del Curso")
            it.createCell(2).setCellValue("Total Sesiones")
            it.createCell(3).setCellValue("Matriculados")
            it.createCell(4).setCellValue("Promedio Asistencia (%)")
            it.createCell(5).setCellValue("Alumnos en Riesgo")
        }
        report.courseReports.forEachIndexed { idx, c ->
            coursesSheet.createRow(idx + 1).also {
                it.createCell(0).setCellValue(c.courseCode.uppercase(Locale.getDefault()))
                it.createCell(1).setCellValue(normalizeCourseName(c.courseName))
                it.createCell(2).setCellValue(c.totalSessions.toDouble())
                it.createCell(3).setCellValue(c.totalEnrolledStudents.toDouble())
                it.createCell(4).setCellValue(c.averageAttendanceRate)
                it.createCell(5).setCellValue(c.studentsAtRiskCount.toDouble())
            }
        }

        // Hoja 3: Detalle por estudiante
        val studentsSheet = workbook.createSheet("Detalle Estudiantes")
        studentsSheet.createRow(0).also {
            it.createCell(0).setCellValue("Curso")
            it.createCell(1).setCellValue("Código")
            it.createCell(2).setCellValue("Estudiante")
            it.createCell(3).setCellValue("Total Sesiones")
            it.createCell(4).setCellValue("Presentes")
            it.createCell(5).setCellValue("Tardanzas")
            it.createCell(6).setCellValue("Ausentes")
            it.createCell(7).setCellValue("Justificadas")
            it.createCell(8).setCellValue("% Asistencia")
            it.createCell(9).setCellValue("En Riesgo")
        }
        var rowIdx = 1
        for (c in report.courseReports) {
            for (s in c.studentReports) {
                studentsSheet.createRow(rowIdx++).also {
                    it.createCell(0).setCellValue(normalizeCourseName(c.courseName))
                    it.createCell(1).setCellValue(c.courseCode.uppercase(Locale.getDefault()))
                    it.createCell(2).setCellValue(s.studentName)
                    it.createCell(3).setCellValue(s.totalSessions.toDouble())
                    it.createCell(4).setCellValue(s.presentCount.toDouble())
                    it.createCell(5).setCellValue(s.lateCount.toDouble())
                    it.createCell(6).setCellValue(s.absentCount.toDouble())
                    it.createCell(7).setCellValue(s.justifiedCount.toDouble())
                    it.createCell(8).setCellValue(s.attendanceRate)
                    it.createCell(9).setCellValue(if (s.isAtRisk) "Sí" else "No")
                }
            }
        }

        workbook.write(outputStream)
        workbook.close()
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Núcleo de guardado:
    // - API ≥29: MediaStore.Downloads (URI de contenido, sin permisos).
    // - API 26-28: directorio Downloads específico de la app + FileProvider.
    //   Evita WRITE_EXTERNAL_STORAGE y FileUriExposedException (file://).
    // ─────────────────────────────────────────────────────────────────────────

    private fun saveToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        writer: (OutputStream) -> Unit
    ): Uri? {
        return try {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveViaMediaStore(context, fileName, mimeType, writer)
            } else {
                saveViaFileProvider(context, fileName, writer)
            }
            Toast.makeText(context, "Guardado en Descargas: $fileName", Toast.LENGTH_LONG).show()
            uri
        } catch (e: Exception) {
            Toast.makeText(context, "Error al guardar: ${e.message}", Toast.LENGTH_LONG).show()
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveViaMediaStore(
        context: Context,
        fileName: String,
        mimeType: String,
        writer: (OutputStream) -> Unit
    ): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("MediaStore no pudo crear el archivo.")

        try {
            resolver.openOutputStream(uri)?.use(writer)
                ?: throw IllegalStateException("No se pudo abrir el archivo para escritura.")
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }

        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return uri
    }

    private fun saveViaFileProvider(
        context: Context,
        fileName: String,
        writer: (OutputStream) -> Unit
    ): Uri {
        val downloadsDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            "EduTrack"
        ).apply { mkdirs() }
        val file = File(downloadsDir, fileName)

        FileOutputStream(file).use(writer)

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Abre el archivo ya guardado con la aplicación del sistema correspondiente.
     */
    fun openSavedFile(context: Context, uri: Uri, mimeType: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "No hay aplicación para abrir este archivo.", Toast.LENGTH_SHORT).show()
        }
    }
}
