package com.edutrack.presentation.state

import com.edutrack.domain.model.Semester
import com.edutrack.domain.model.SemesterStatus
import com.edutrack.domain.repository.SemesterRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Almacén de estado global compartido que mantiene el semestre académico seleccionado
 * en la barra superior de la aplicación.
 *
 * Permite que [com.edutrack.presentation.viewmodel.CourseViewModel],
 * [com.edutrack.presentation.viewmodel.EnrollmentViewModel],
 * [com.edutrack.presentation.viewmodel.SessionViewModel] y
 * [com.edutrack.presentation.viewmodel.ReportViewModel] reaccionen automáticamente
 * al cambiar de período académico (incluyendo el cambio a períodos históricos [SemesterStatus.CLOSED]).
 */
@Singleton
class SelectedSemesterStore @Inject constructor() {

    private val _currentSemester = MutableStateFlow<Semester?>(null)

    /**
     * Flujo reactivo con el semestre seleccionado actualmente para consulta u operación.
     */
    val currentSemester: StateFlow<Semester?> = _currentSemester.asStateFlow()

    /**
     * Selecciona explícitamente un período académico desde el selector global de la barra superior.
     */
    fun selectSemester(semester: Semester?) {
        _currentSemester.value = semester
    }

    /**
     * Inicializa el período global usando el semestre [SemesterStatus.ACTIVE] del repositorio
     * únicamente si todavía no existe una selección previa.
     */
    suspend fun initializeIfNeeded(semesterRepository: SemesterRepository) {
        if (_currentSemester.value == null) {
            _currentSemester.value = semesterRepository.getCurrentSemester()
        }
    }

    /**
     * Sincroniza la selección actual con la lista actualizada de semestres provenientes de Firestore,
     * preservando el mismo ID si sigue existiendo o seleccionando el semestre activo por defecto.
     */
    fun syncWithSemesters(semesters: List<Semester>) {
        if (semesters.isEmpty()) {
            _currentSemester.value = null
            return
        }
        val selectedId = _currentSemester.value?.id
        val matching = semesters.find { it.id == selectedId }
        _currentSemester.value = matching
            ?: semesters.firstOrNull { it.status == SemesterStatus.ACTIVE }
            ?: semesters.firstOrNull()
    }
}
