package com.nool.twinmindclone.data.repository

import com.nool.twinmindclone.data.local.MeetingDao
import com.nool.twinmindclone.data.local.MeetingSessionEntity
import com.nool.twinmindclone.data.local.SummaryDao
import com.nool.twinmindclone.data.local.SummaryEntity
import com.nool.twinmindclone.data.local.SummaryStatus
import com.nool.twinmindclone.data.local.TranscriptDao
import com.nool.twinmindclone.data.remote.GeminiSummaryApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface SummaryRepository {
    fun getAllSummary(): Flow<List<SummaryEntity>>
    fun getSummary(sessionId: Long): Flow<SummaryEntity?>
    suspend fun generateSummaryForSession(sessionId: Long)
    fun getLatestCompletedSummary(): Flow<SummaryEntity?>

}

@Singleton
class SummaryRepositoryImpl @Inject constructor(
    private val summaryDao: SummaryDao,
    private val meetingDao: MeetingDao,
    private val transcriptDao: TranscriptDao,
    private val geminiApi: GeminiSummaryApi
) : SummaryRepository {

    override fun getAllSummary() = summaryDao.getAllCompletedSummariesFlow()

    override fun getSummary(sessionId: Long): Flow<SummaryEntity?> {
        return summaryDao.getSummaryFlow(sessionId)
    }

    override suspend fun generateSummaryForSession(sessionId: Long) =
        withContext(Dispatchers.IO) {

            val chunks = transcriptDao.getTranscriptForSession(sessionId).first()

            android.util.Log.d("SummaryRepo", "chunks.size = ${chunks.size}")
            android.util.Log.d("SummaryRepo", "first chunk = ${chunks.firstOrNull()?.text}")

            val fullTranscript = chunks
                .sortedBy { it.chunkSequence }
                .joinToString(separator = "\n") { it.text }
                .trim()

            // If already completed or generating (and not failed), don't spam Gemini
            val existing = summaryDao.getSummaryFlow(sessionId).first()
            if (existing != null && existing.status != SummaryStatus.FAILED) {
                return@withContext
            }

            // Mark as GENERATING
            val pending = SummaryEntity(
                id = existing?.id ?: 0,
                sessionId = sessionId,
                title = null,
                summary = null,
                actionItems = null,
                keyPoints = null,
                status = SummaryStatus.GENERATING,
                error = null
            )
            summaryDao.insertSummary(pending)

            try {
                // 1️⃣ Build full transcript from Transcript table
                val chunks = transcriptDao.getTranscriptForSession(sessionId).first()
                val fullTranscript = chunks
                    .sortedBy { it.chunkSequence }
                    .joinToString(separator = "\n") { it.text }
                    .trim()

                // If no transcript, fail gracefully and don't waste API calls
                if (fullTranscript.isBlank()) {
                    val failedEmpty = pending.copy(
                        status = SummaryStatus.FAILED,
                        error = "Transcript is empty. No summary can be generated."
                    )
                    summaryDao.insertSummary(failedEmpty)
                    return@withContext
                }

                // 2️⃣ Call Gemini with real transcript
                val resp = geminiApi.generateSummary(fullTranscript)

                // 3️⃣ Save success
                val completed = pending.copy(
                    title = resp.title,
                    summary = resp.summary,
                    actionItems = resp.actionItems,
                    keyPoints = resp.keyPoints,
                    status = SummaryStatus.COMPLETED,
                    error = null
                )
                summaryDao.insertSummary(completed)
                meetingDao.updateTitle(sessionId,resp.title)

            } catch (e: Exception) {
                val failed = pending.copy(
                    status = SummaryStatus.FAILED,
                    error = e.message ?: "Unknown error while generating summary"
                )
                summaryDao.insertSummary(failed)
            }
        }

    override fun getLatestCompletedSummary(): Flow<SummaryEntity?> = flow {
        summaryDao.getLatestCompletedSummary().collect { list ->
            emit(list.firstOrNull())
        }
    }
}
