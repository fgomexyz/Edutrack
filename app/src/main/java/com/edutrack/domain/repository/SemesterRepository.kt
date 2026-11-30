package com.edutrack.domain.repository

import com.edutrack.domain.model.Semester
import kotlinx.coroutines.flow.Flow

interface SemesterRepository {
    fun getSemesters(): Flow<List<Semester>>
    suspend fun getSemesterById(semesterId: String): Semester?
    suspend fun getCurrentSemester(): Semester?
    suspend fun createSemester(semester: Semester)
    suspend fun updateSemester(semester: Semester)
    suspend fun deleteSemester(semesterId: String)

    suspend fun createSemesters(semesters: List<Semester>)

    suspend fun deleteSemesters(semesterIds: List<String>)
}
