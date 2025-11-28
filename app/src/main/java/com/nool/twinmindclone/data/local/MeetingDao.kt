package com.nool.twinmindclone.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MeetingDao {

    @Insert
    suspend fun insertSession(session: MeetingSessionEntity): Long

    @Update
    suspend fun updateSession(session: MeetingSessionEntity)

    @Query("SELECT * FROM meeting_sessions ORDER BY startedAt DESC")
    fun getAllSessionsFlow(): Flow<List<MeetingSessionEntity>>

    // UPDATE TITLE BY ID — THIS IS WHAT YOU ASKED FOR
    @Query("UPDATE meeting_sessions SET title = :title WHERE id = :sessionId")
    suspend fun updateTitle(sessionId: Long, title: String?)

    @Query("SELECT * FROM meeting_sessions WHERE id = :id")
    fun getSessionFlow(id: Long): Flow<MeetingSessionEntity?>
}