package com.nool.twinmindclone.data.repository

import android.util.Log
import com.nool.twinmindclone.data.local.AudioChunkDao
import com.nool.twinmindclone.data.local.SummaryEntity
import com.nool.twinmindclone.data.local.TranscriptDao
import com.nool.twinmindclone.data.local.TranscriptEntity
import com.nool.twinmindclone.data.remote.TranscriptionApi
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

interface TranscriptionRepository {
    suspend fun transcribeSession(sessionId: Long)
    fun getLatestCompletedTranscripts(): Flow<TranscriptEntity?>

    fun getTranscriptsForSession(sessionId: Long): Flow<List<TranscriptEntity>>
}

@Singleton
class TranscriptionRepositoryImpl @Inject constructor(
    private val audioChunkDao: AudioChunkDao,
    private val transcriptDao: TranscriptDao,
    private val transcriptionApi: TranscriptionApi
) : TranscriptionRepository {

    override suspend fun transcribeSession(sessionId: Long) =
        withContext(Dispatchers.IO) {
            Log.d("TranscriptionRepo", "Transcribing session $sessionId")

            // 1️⃣ Load chunks for this session (from Flow)
            val chunks = audioChunkDao.getChunksForSession(sessionId).first()
            Log.d("TranscriptionRepo", "Found ${chunks.size} chunks for session $sessionId")

            // 2️⃣ Only process those not transcribed yet
            val pending = chunks.filter { !it.transcripted }

            if (pending.isEmpty()) {
                Log.d("TranscriptionRepo", "No pending chunks for session $sessionId")
                return@withContext
            }

            for (chunk in pending.sortedBy { it.sequence }) {
                try {
                    Log.d(
                        "TranscriptionRepo",
                        "Transcribing chunk id=${chunk.id}, seq=${chunk.sequence}, path=${chunk.filePath}"
                    )

                    val text = transcriptionApi.transcribeChunk(
                        filePath = chunk.filePath,
                        sequence = chunk.sequence
                    )

                    Log.d("TranscriptionRepo", "Transcript result = $text")

                    // 3️⃣ Insert transcript row
                    val transcript = TranscriptEntity(
                        sessionId = sessionId,
                        chunkSequence = chunk.sequence,
                        text = text,
                        createdAt = System.currentTimeMillis()
                    )
                    transcriptDao.insertTranscript(transcript)

                    // 4️⃣ Mark chunk as transcribed
                    audioChunkDao.updateChunk(
                        chunk.copy(
                            transcripted = true,
                            error = null
                        )
                    )
                } catch (e: Exception) {
                    Log.e(
                        "TranscriptionRepo",
                        "Failed to transcribe chunk id=${chunk.id}, seq=${chunk.sequence}",
                        e
                    )
                    audioChunkDao.updateChunk(
                        chunk.copy(
                            transcripted = false,
                            error = e.message
                        )
                    )
                }
            }
        }

    override fun getLatestCompletedTranscripts(): Flow<TranscriptEntity?> = flow {
        transcriptDao.getLatestCompletedTranscript().collect { list ->
            emit(list.firstOrNull())
        }
    }

    override fun getTranscriptsForSession(sessionId: Long) =
        transcriptDao.getTranscriptForSession(sessionId)

}
