package com.edutrack.domain.repository

import com.edutrack.domain.model.Justification
import com.edutrack.domain.model.JustificationStatus
import kotlinx.coroutines.flow.Flow

interface JustificationRepository {
    fun getJustifications(): Flow<List<Justification>>
    fun getJustificationsByStudent(studentId: String): Flow<List<Justification>>
    suspend fun createJustification(justification: Justification)
    suspend fun updateJustificationStatus(justificationId: String, status: JustificationStatus)
    suspend fun deleteJustification(justificationId: String)

    suspend fun createJustifications(justifications: List<Justification>)

    suspend fun deleteJustifications(justificationIds: List<String>)
}
