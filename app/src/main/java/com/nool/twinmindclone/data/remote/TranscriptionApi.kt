package com.nool.twinmindclone.data.remote

/**
 * Abstraction for any transcription provider (Gemini, Whisper, mock, etc.)
 */
interface TranscriptionApi {
    /**
     * Transcribe a single recorded audio chunk.
     *
     * @param filePath Local file path of the audio chunk.
     * @param sequence Chunk index (0,1,2...) for logging / ordering.
     */
    suspend fun transcribeChunk(filePath: String, sequence: Int): String
}