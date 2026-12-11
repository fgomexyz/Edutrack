package com.edutrack.domain.repository

import com.edutrack.domain.model.Session
import kotlinx.coroutines.flow.Flow

interface SessionRepository {
    fun getSessions(): Flow<List<Session>>
    fun getSessionsByCourse(courseId: String): Flow<List<Session>>
    fun getSessionsByProfessor(professorId: String): Flow<List<Session>>
    suspend fun getSessionByQrCode(qrCode: String): Session?
    suspend fun getActiveSession(courseId: String): Session?
    suspend fun createSession(session: Session)
    suspend fun updateSession(session: Session)
    suspend fun deleteSession(sessionId: String)

    suspend fun createSessions(sessions: List<Session>)

    suspend fun deleteSessions(sessionIds: List<String>)
}
