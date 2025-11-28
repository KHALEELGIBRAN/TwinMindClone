// worker/TranscriptionWorker.kt
package com.nool.twinmindclone.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.nool.twinmindclone.data.local.AudioChunkDao
import com.nool.twinmindclone.data.local.TranscriptDao
import com.nool.twinmindclone.data.local.TranscriptEntity
import com.nool.twinmindclone.data.remote.TranscriptionApi
import com.nool.twinmindclone.data.repository.SummaryRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

class TranscriptionWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface TranscriptionWorkerDeps {
        fun audioChunkDao(): AudioChunkDao
        fun transcriptDao(): TranscriptDao
        fun transcriptionApi(): TranscriptionApi
        fun summaryRepository(): SummaryRepository   // Added this!
    }

    private val deps: TranscriptionWorkerDeps by lazy {
        EntryPointAccessors.fromApplication(
            applicationContext,
            TranscriptionWorkerDeps::class.java
        )
    }

    override suspend fun doWork(): Result {
        val sessionId = inputData.getLong("sessionId", -1L)
        if (sessionId <= 0L) {
            Log.e("TranscriptionWorker", "Invalid sessionId=$sessionId")
            return Result.failure(workDataOf("error" to "Invalid sessionId"))
        }

        val audioChunkDao = deps.audioChunkDao()
        val transcriptDao = deps.transcriptDao()
        val transcriptionApi = deps.transcriptionApi()
        val summaryRepository = deps.summaryRepository()  // Here it is!

        Log.d("TranscriptionWorker", "Starting transcription for sessionId=$sessionId")

        try {
            val chunks = audioChunkDao.getChunksForSessionNow(sessionId)

            if (chunks.isEmpty()) {
                Log.w("TranscriptionWorker", "No audio chunks found for session $sessionId")
                return Result.success(workDataOf("sessionId" to sessionId))
            }

            var hasAnyTranscript = false

            for (chunk in chunks.sortedBy { it.sequence }) {
                try {
                    val text = transcriptionApi.transcribeChunk(
                        filePath = chunk.filePath,
                        sequence = chunk.sequence
                    ).trim()

                    if (text.isNotBlank()) {
                        hasAnyTranscript = true
                    }

                    Log.d("TranscriptionWorker", "Chunk ${chunk.sequence} → \"$text\"")

                    val entity = TranscriptEntity(
                        sessionId = sessionId,
                        chunkSequence = chunk.sequence,
                        text = text,
                        createdAt = System.currentTimeMillis()
                    )
                    transcriptDao.insertTranscript(entity)

                    audioChunkDao.updateChunk(
                        chunk.copy(transcripted = true, error = null)
                    )

                } catch (e: Exception) {
                    Log.e("TranscriptionWorker", "Failed to transcribe chunk ${chunk.id}", e)
                    audioChunkDao.updateChunk(
                        chunk.copy(transcripted = false, error = e.message)
                    )
                }
            }

            // SUCCESS: Transcription done → Trigger Summary Generation
            Log.d("TranscriptionWorker", "Transcription completed. Starting summary generation...")

            // Fire-and-forget: Summary runs in background, no need to await
            summaryRepository.generateSummaryForSession(sessionId)

            return Result.success(
                workDataOf(
                    "sessionId" to sessionId,
                    "transcribed" to true
                )
            )

        } catch (e: Exception) {
            Log.e("TranscriptionWorker", "Unexpected error during transcription", e)
            return Result.failure(
                workDataOf("error" to (e.message ?: "Unknown error"))
            )
        }
    }
}