package com.nool.twinmindclone.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SummaryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSummary(summary: SummaryEntity)

    @Query("""
    SELECT * FROM summaries 
    WHERE status = 'COMPLETED' 
    ORDER BY id DESC
""")
    fun getAllCompletedSummariesFlow(): Flow<List<SummaryEntity>>

    @Query("SELECT * FROM summaries WHERE sessionId = :sessionId LIMIT 1")
    fun getSummaryFlow(sessionId: Long): Flow<SummaryEntity?>

    // ADD THIS: Get the most recent completed summary
    @Query("""
        SELECT * FROM summaries 
        WHERE status = 'COMPLETED' 
        ORDER BY id DESC 
        LIMIT 1
    """)
    fun getLatestCompletedSummary(): Flow<List<SummaryEntity>>

}