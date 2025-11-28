// data/remote/VoskTranscriptionApi.kt
package com.nool.twinmindclone.data.remote

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VoskTranscriptionApi @Inject constructor(
    @ApplicationContext private val appContext: Context
) : TranscriptionApi {

    private var model: Model? = null

    private fun loadModel(): Model {
        if (model == null) {
            val modelDir = File(appContext.filesDir, "vosk-model-small-en-us-0.15")

            if (!modelDir.exists()) {
                Log.d("Vosk", "Model dir not found, copying from assets…")
                copyModelFromAssets(modelDir)
            }

            Log.d("Vosk", "Loading model from: ${modelDir.absolutePath}")
            model = Model(modelDir.absolutePath)
        }
        return model!!
    }

    private fun copyModelFromAssets(targetDir: File) {
        targetDir.mkdirs()
        // super dumb recursive copy, but fine for now
        fun copyDir(assetPath: String, dest: File) {
            val assetManager = appContext.assets
            val list = assetManager.list(assetPath) ?: emptyArray()
            if (list.isEmpty()) {
                // it's a file
                assetManager.open(assetPath).use { inStream ->
                    dest.outputStream().use { out ->
                        inStream.copyTo(out)
                    }
                }
            } else {
                // it's a dir
                dest.mkdirs()
                for (name in list) {
                    val childAssetPath = if (assetPath.isEmpty()) name else "$assetPath/$name"
                    copyDir(childAssetPath, File(dest, name))
                }
            }
        }

        copyDir("vosk-model-small-en-us-0.15", targetDir)
    }

    override suspend fun transcribeChunk(filePath: String, sequence: Int): String =
        withContext(Dispatchers.IO) {
            val file = File(filePath)
            if (!file.exists()) {
                Log.w("Vosk", "Audio missing for chunk #$sequence → $filePath")
                return@withContext ""
            }

            val recognizer = Recognizer(loadModel(), 16000f)

            file.inputStream().use { input ->
                val buffer = ByteArray(4096)
                while (true) {
                    val bytes = input.read(buffer)
                    if (bytes <= 0) break
                    recognizer.acceptWaveForm(buffer, bytes)
                }
            }

            val raw = recognizer.finalResult
            Log.d("Vosk", "Transcript raw result = $raw")

            val text = try {
                val json = JSONObject(raw)
                json.optString("text", "").trim()
            } catch (e: Exception) {
                Log.e("Vosk", "Failed to parse JSON: $raw", e)
                ""
            }

            Log.d("Vosk", "Parsed text = '$text'")
            text
        }
}
