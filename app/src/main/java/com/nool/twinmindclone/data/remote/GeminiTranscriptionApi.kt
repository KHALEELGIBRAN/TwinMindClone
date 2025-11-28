package com.nool.twinmindclone.data.remote

import android.util.Base64
import com.nool.twinmindclone.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GeminiTranscriptionApi @Inject constructor(
    private val geminiService: GeminiService
) : TranscriptionApi {

    override suspend fun transcribeChunk(filePath: String, sequence: Int): String {
        val file = File(filePath)
        if (!file.exists()) {
            return "Audio file missing for chunk #$sequence"
        }

        // 1) Read bytes + base64 encode
        val base64Audio = withContext(Dispatchers.IO) {
            val bytes = file.readBytes()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }

        // 2) Build Gemini multimodal request
        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(
                            text = "You are a transcription engine. Transcribe this meeting audio to plain text, no extra commentary."
                        ),
                        GeminiPart(
                            inline_data = GeminiInlineData(
                                mime_type = "audio/webm", // or "audio/wav" depending on what you record
                                data = base64Audio
                            )
                        )
                    )
                )
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.0f,
                maxOutputTokens = 2048
            )
        )

        val apiKey = BuildConfig.GEMINI_API_KEY
        require(apiKey.isNotBlank()) { "GEMINI_API_KEY is empty. Set it in local.properties." }

        val resp = geminiService.generateContent(apiKey, request)
        android.util.Log.d("GeminiTranscriptionApi", "Resp = $resp")

        val text = resp.candidates
            ?.firstOrNull()
            ?.content
            ?.parts
            ?.firstOrNull()
            ?.text

        return text?.trim().takeUnless { it.isNullOrEmpty() }
            ?: "Failed to transcribe chunk #$sequence"
    }
}