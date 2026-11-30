package com.edutrack.domain.repository

import com.edutrack.domain.model.Professor
import kotlinx.coroutines.flow.Flow

interface ProfessorRepository {
    fun getProfessors(): Flow<List<Professor>>
    suspend fun getProfessorById(professorId: String): Professor?
    suspend fun getProfessorByUserId(userId: String): Professor?
    suspend fun createProfessor(professor: Professor)
    suspend fun updateProfessor(professor: Professor)
    suspend fun deleteProfessor(professorId: String)

    suspend fun createProfessors(professors: List<Professor>)

    suspend fun deleteProfessors(professorIds: List<String>)
}
