package com.edutrack.data.repository

import com.edutrack.data.datasource.JustificationDataSource
import com.edutrack.data.mapper.toDomain
import com.edutrack.data.mapper.toDto
import com.edutrack.domain.model.Justification
import com.edutrack.domain.model.JustificationStatus
import com.edutrack.domain.repository.JustificationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JustificationRepositoryImpl @Inject constructor(
    private val justificationDataSource: JustificationDataSource
) : JustificationRepository {

    override fun getJustifications(): Flow<List<Justification>> {
        return justificationDataSource.getJustifications().map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override fun getJustificationsByStudent(studentId: String): Flow<List<Justification>> {
        return justificationDataSource.getJustificationsByStudent(studentId).map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override suspend fun createJustification(justification: Justification) {
        justificationDataSource.createJustification(justification.toDto())
    }

    override suspend fun updateJustificationStatus(justificationId: String, status: JustificationStatus) {
        justificationDataSource.updateJustificationStatus(justificationId, status.name)
    }

    override suspend fun deleteJustification(justificationId: String) {
        justificationDataSource.deleteJustification(justificationId)
    }

    override suspend fun createJustifications(justifications: List<Justification>) {
        justificationDataSource.createJustifications(justifications.map { it.toDto() })
    }

    override suspend fun deleteJustifications(justificationIds: List<String>) {
        justificationDataSource.deleteJustifications(justificationIds)
    }
}
