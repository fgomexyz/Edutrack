package com.edutrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.edutrack.domain.repository.CourseRepository
import com.edutrack.domain.repository.SemesterRepository
import com.edutrack.domain.usecase.ClearMetricsTestBenchUseCase
import com.edutrack.domain.usecase.GenerateReportUseCase
import com.edutrack.domain.usecase.SeedMetricsTestBenchUseCase
import com.edutrack.presentation.state.ReportUiState
import com.edutrack.presentation.state.SelectedSemesterStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel responsable de generar y exponer reportes consolidados de asistencia.
 *
 * Reacciona automáticamente ante cambios en [SelectedSemesterStore.currentSemester] para
 * recalcular estadísticas cuando el administrador consulta tanto el período vigente como
 * cualquier período histórico cerrado, y provee acciones para cargar/limpiar el banco
 * de pruebas de métricas en Firestore.
 */
@HiltViewModel
class ReportViewModel @Inject constructor(
    private val generateReportUseCase: GenerateReportUseCase,
    private val seedMetricsTestBenchUseCase: SeedMetricsTestBenchUseCase,
    private val clearMetricsTestBenchUseCase: ClearMetricsTestBenchUseCase,
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val selectedSemesterStore: SelectedSemesterStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    private var reportJob: Job? = null

    init {
        observeSelectedSemester()
        loadCurrentSemesterReport()
    }

    private fun observeSelectedSemester() {
        viewModelScope.launch {
            selectedSemesterStore.currentSemester.collect { selected ->
                if (selected != null) {
                    _uiState.update {
                        it.copy(
                            selectedSemester = selected,
                            isHistoricalReadOnly = selected.isReadOnly
                        )
                    }
                    loadSemesterReport(selected.id)
                }
            }
        }
    }

    /**
     * Carga el reporte del semestre seleccionado globalmente o del semestre activo por defecto.
     */
    fun loadCurrentSemesterReport() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                selectedSemesterStore.initializeIfNeeded(semesterRepository)
                val targetSemester = selectedSemesterStore.currentSemester.value
                    ?: semesterRepository.getCurrentSemester()
                if (targetSemester == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "No hay un semestre activo configurado en el sistema."
                        )
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        selectedSemester = targetSemester,
                        isHistoricalReadOnly = targetSemester.isReadOnly
                    )
                }
                loadSemesterReport(targetSemester.id)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Error al obtener el semestre actual."
                    )
                }
            }
        }
    }

    /**
     * Genera el reporte consolidado para un [semesterId] específico.
     */
    fun loadSemesterReport(semesterId: String) {
        reportJob?.cancel()
        reportJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = generateReportUseCase(semesterId)
            result.fold(
                onSuccess = { report ->
                    _uiState.update {
                        it.copy(
                            academicReport = report,
                            isLoading = false,
                            error = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: "Error al generar el reporte académico."
                        )
                    }
                }
            )
        }
    }

    fun loadCourseReport(courseId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = generateReportUseCase.forCourse(courseId)
            result.fold(
                onSuccess = { courseReport ->
                    _uiState.update {
                        it.copy(
                            selectedCourseReport = courseReport,
                            isLoading = false
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.message ?: "Error al generar reporte del curso."
                        )
                    }
                }
            )
        }
    }

    fun setExportingState(isExporting: Boolean, message: String? = null) {
        _uiState.update {
            it.copy(
                isExporting = isExporting,
                successMessage = message
            )
        }
    }

    /**
     * Puebla Firestore con el Banco de Pruebas de Métricas y recalcula inmediatamente el reporte
     * del semestre destino.
     */
    fun seedMetricsTestBench() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSeedingTestBench = true, error = null, successMessage = null) }
            val result = seedMetricsTestBenchUseCase(selectedSemesterStore.currentSemester.value?.id)
            result.fold(
                onSuccess = { summary ->
                    selectedSemesterStore.initializeIfNeeded(semesterRepository)
                    loadSemesterReport(summary.targetSemesterId)
                    _uiState.update {
                        it.copy(
                            isSeedingTestBench = false,
                            successMessage = "Banco cargado en ${summary.targetSemesterName}: " +
                                "${summary.coursesCount} cursos, ${summary.sessionsCount} sesiones, " +
                                "${summary.attendancesCount} asistencias y ${summary.pendingJustificationsCount} " +
                                "justificaciones pendientes (Esperado del banco: ${summary.expectedGlobalAttendanceRate}% asistencia, " +
                                "${summary.expectedStudentsAtRisk} en riesgo)."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSeedingTestBench = false,
                            error = error.message ?: "Error al cargar el banco de pruebas de métricas."
                        )
                    }
                }
            )
        }
    }

    /**
     * Elimina los datos sembrados del banco de pruebas (`bench_*`) y recalcula el reporte actual.
     */
    fun clearMetricsTestBench() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSeedingTestBench = true, error = null, successMessage = null) }
            val result = clearMetricsTestBenchUseCase()
            result.fold(
                onSuccess = { deleted ->
                    loadCurrentSemesterReport()
                    _uiState.update {
                        it.copy(
                            isSeedingTestBench = false,
                            successMessage = "Se eliminaron $deleted registros del banco de pruebas."
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSeedingTestBench = false,
                            error = error.message ?: "Error al limpiar el banco de pruebas."
                        )
                    }
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }
}
