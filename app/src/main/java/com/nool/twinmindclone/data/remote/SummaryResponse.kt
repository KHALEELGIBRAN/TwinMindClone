package com.nool.twinmindclone.data.remote


data class SummaryResponse(
    val title: String,
    val summary: String,
    val actionItems: String,
    val keyPoints: String
)

interface SummaryApi {
    suspend fun generateSummary(fullTranscript: String): SummaryResponse
}