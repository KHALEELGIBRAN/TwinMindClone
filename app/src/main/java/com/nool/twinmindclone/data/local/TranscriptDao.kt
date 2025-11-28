package com.nool.twinmindclone.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranscript(t: TranscriptEntity)

    @Query("SELECT * FROM transcripts WHERE sessionId = :sessionId ORDER BY chunkSequence ASC")
    fun getTranscriptForSession(sessionId: Long): Flow<List<TranscriptEntity>>

    @Query("""
        SELECT * FROM transcripts 
        ORDER BY id DESC 
        LIMIT 1
    """)
    fun getLatestCompletedTranscript(): Flow<List<TranscriptEntity>>


}
