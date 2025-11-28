package com.nool.twinmindclone.data.repository

import com.nool.twinmindclone.data.local.MeetingDao
import com.nool.twinmindclone.data.local.MeetingSessionEntity
import com.nool.twinmindclone.data.local.SessionStatus

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

interface MeetingRepository {
    fun getAllSessions(): Flow<List<MeetingSessionEntity>>
    fun getSession(sessionId: Long): Flow<MeetingSessionEntity?>
    suspend fun createNewSession(): Long
    suspend fun endSession(sessionId: Long, durationSec: Int)
}

class MeetingRepositoryImpl @Inject constructor(
    private val meetingDao: MeetingDao
) : MeetingRepository {

    override fun getAllSessions() = meetingDao.getAllSessionsFlow()

    override fun getSession(sessionId: Long) = meetingDao.getSessionFlow(sessionId)

    override suspend fun createNewSession(): Long {
        val now = System.currentTimeMillis()
        val session = MeetingSessionEntity(
            title = null,
            startedAt = now,
            endedAt = null,
            status = SessionStatus.RECORDING,
            totalDurationSec = 0
        )
        return meetingDao.insertSession(session)
    }

    override suspend fun endSession(sessionId: Long, durationSec: Int) {
        val current = meetingDao.getSessionFlow(sessionId)
            .firstOrNull() ?: return
        meetingDao.updateSession(
            current.copy(
                endedAt = System.currentTimeMillis(),
                status = SessionStatus.COMPLETED,
                totalDurationSec = durationSec
            )
        )
    }
}