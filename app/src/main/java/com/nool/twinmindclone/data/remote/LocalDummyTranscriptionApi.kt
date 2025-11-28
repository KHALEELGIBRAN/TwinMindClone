package com.nool.twinmindclone.data.remote

import android.util.Log
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalDummyTranscriptionApi @Inject constructor() : TranscriptionApi {

    override suspend fun transcribeChunk(filePath: String, sequence: Int): String {
        val file = File(filePath)
        if (!file.exists()) {
            Log.w("LocalTranscription", "File not found for chunk #$sequence: $filePath")
            return "Audio chunk #$sequence (file missing)"
        }

        // ⚠️ TEMP: just fake text based on the file name/sequence.
        // Later you’ll replace this with Vosk / your own backend / Google STT, etc.
        return "Transcribed placeholder for chunk #$sequence from ${file.name}"
    }
}
