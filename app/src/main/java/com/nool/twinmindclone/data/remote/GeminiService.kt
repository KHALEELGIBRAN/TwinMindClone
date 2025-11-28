package com.nool.twinmindclone.data.remote

import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Models/paths use the public Gemini REST API pattern:
 * POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent
 */
interface GeminiService {

    @POST("v1beta/models/gemini-2.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

