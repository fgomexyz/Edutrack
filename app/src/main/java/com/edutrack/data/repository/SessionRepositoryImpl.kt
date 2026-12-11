package com.edutrack.data.repository

import com.edutrack.data.datasource.SessionDataSource
import com.edutrack.data.mapper.toDomain
import com.edutrack.data.mapper.toDto
import com.edutrack.domain.model.Session
import com.edutrack.domain.repository.SessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepositoryImpl @Inject constructor(
    private val sessionDataSource: SessionDataSource
) : SessionRepository {

    override fun getSessions(): Flow<List<Session>> {
        return sessionDataSource.getSessions().map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override fun getSessionsByCourse(courseId: String): Flow<List<Session>> {
        return sessionDataSource.getSessionsByCourse(courseId).map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override fun getSessionsByProfessor(professorId: String): Flow<List<Session>> {
        return sessionDataSource.getSessionsByProfessor(professorId).map { dtoList ->
            dtoList.map { it.toDomain() }
        }
    }

    override suspend fun getSessionByQrCode(qrCode: String): Session? {
        return sessionDataSource.getSessionByQrCode(qrCode)?.toDomain()
    }

    override suspend fun getActiveSession(courseId: String): Session? {
        return sessionDataSource.getActiveSession(courseId)?.toDomain()
    }

    override suspend fun createSession(session: Session) {
        sessionDataSource.createSession(session.toDto())
    }

    override suspend fun updateSession(session: Session) {
        sessionDataSource.updateSession(session.toDto())
    }

    override suspend fun deleteSession(sessionId: String) {
        sessionDataSource.deleteSession(sessionId)
    }

    override suspend fun createSessions(sessions: List<Session>) {
        sessionDataSource.createSessions(sessions.map { it.toDto() })
    }

    override suspend fun deleteSessions(sessionIds: List<String>) {
        sessionDataSource.deleteSessions(sessionIds)
    }
}
