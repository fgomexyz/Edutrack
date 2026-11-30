package com.edutrack.data.repository

import com.edutrack.data.datasource.ProfessorDataSource
import com.edutrack.data.mapper.toDomain
import com.edutrack.data.mapper.toDto
import com.edutrack.domain.model.Professor
import com.edutrack.domain.repository.ProfessorRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfessorRepositoryImpl @Inject constructor(
    private val professorDataSource: ProfessorDataSource
) : ProfessorRepository {

    override fun getProfessors(): Flow<List<Professor>> {
        return professorDataSource.getProfessors().map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override suspend fun getProfessorById(professorId: String): Professor? {
        return professorDataSource.getProfessorById(professorId)?.toDomain()
    }

    override suspend fun getProfessorByUserId(userId: String): Professor? {
        return professorDataSource.getProfessorByUserId(userId)?.toDomain()
    }

    override suspend fun createProfessor(professor: Professor) {
        professorDataSource.createProfessor(professor.toDto())
    }

    override suspend fun updateProfessor(professor: Professor) {
        professorDataSource.updateProfessor(professor.toDto())
    }

    override suspend fun deleteProfessor(professorId: String) {
        professorDataSource.deleteProfessor(professorId)
    }

    override suspend fun createProfessors(professors: List<Professor>) {
        professorDataSource.createProfessors(professors.map { it.toDto() })
    }

    override suspend fun deleteProfessors(professorIds: List<String>) {
        professorDataSource.deleteProfessors(professorIds)
    }
}
