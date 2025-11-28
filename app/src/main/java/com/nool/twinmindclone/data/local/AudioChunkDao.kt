package com.nool.twinmindclone.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// data/local/AudioChunkDao.kt
@Dao
interface AudioChunkDao {

    @Insert
    suspend fun insertChunk(chunk: AudioChunkEntity): Long

    @Update
    suspend fun updateChunk(chunk: AudioChunkEntity)

    @Query("SELECT * FROM audio_chunks WHERE sessionId = :sessionId ORDER BY sequence ASC")
    fun getChunksForSession(sessionId: Long): Flow<List<AudioChunkEntity>>

    // 🔥 IMMEDIATE version for Worker (no Flow)
    @Query("SELECT * FROM audio_chunks WHERE sessionId = :sessionId ORDER BY sequence ASC")
    suspend fun getChunksForSessionNow(sessionId: Long): List<AudioChunkEntity>

}


