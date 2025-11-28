package com.nool.twinmindclone.data.remote

import com.nool.twinmindclone.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeminiSummaryApi @Inject constructor(
    private val geminiService: GeminiService
) : SummaryApi {

    override suspend fun generateSummary(fullTranscript: String): SummaryResponse {
        val prompt = """
            You are summarizing a meeting transcript.

            Transcript:
            $fullTranscript

            Please produce a structured response with the following sections:

            Title:
            <short title>

            Summary:
            <short paragraph>

            Action Items:
            <bullet list, one per line starting with "• ">

            Key Points:
            <bullet list, one per line starting with "• ">

            Do NOT add extra headings or commentary.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = prompt)
                    )
                )
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.4f,
                maxOutputTokens = 2048
            )
        )

        val apiKey = BuildConfig.GEMINI_API_KEY
        require(apiKey.isNotBlank()) { "GEMINI_API_KEY is empty. Set it in local.properties." }

        val resp = geminiService.generateContent(apiKey, request)

        android.util.Log.d("GeminiSummaryApi", "Raw resp = $resp")

        val rawText = resp.candidates
            ?.firstOrNull()
            ?.content
            ?.parts
            ?.firstOrNull()
            ?.text
            ?.trim()
            ?: "Title:\nUntitled\n\nSummary:\nNo summary\n\nAction Items:\n• None\n\nKey Points:\n• None"

        android.util.Log.d("GeminiSummaryApi", "rawText from Gemini = $rawText")

        // quick and dirty parsing based on headings
        fun extractSection(name: String): String {
            val regex = Regex("$name:\\s*(.*?)(?=(Title|Summary|Action Items|Key Points):|\$)", RegexOption.DOT_MATCHES_ALL)
            val match = regex.find(rawText) ?: return ""
            return match.groupValues[1].trim()
        }

        val title = extractSection("Title").ifBlank { "Meeting Summary" }
        val summary = extractSection("Summary").ifBlank { "No summary." }
        val actionItems = extractSection("Action Items").ifBlank { "• None" }
        val keyPoints = extractSection("Key Points").ifBlank { "• None" }

        return SummaryResponse(
            title = title,
            summary = summary,
            actionItems = actionItems,
            keyPoints = keyPoints
        )
    }
}