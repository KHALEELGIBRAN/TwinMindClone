package com.nool.twinmindclone.recording

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.nool.twinmindclone.R
import com.nool.twinmindclone.data.local.AudioChunkDao
import com.nool.twinmindclone.data.local.AudioChunkEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import java.io.*
import javax.inject.Inject

@AndroidEntryPoint
class RecordingService : Service() {



    @Inject
    lateinit var audioChunkDao: AudioChunkDao

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private val serviceScope = CoroutineScope(Dispatchers.IO)

    private var sessionId: Long = -1L
    private var chunkSequence = 0

    // 16 kHz mono PCM — perfect for Vosk
    private val sampleRate = 16_000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private val bufferSize: Int by lazy {
        AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
            .coerceAtLeast(8192)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        sessionId = intent?.getLongExtra(EXTRA_SESSION_ID, -1L) ?: -1L
        if (sessionId <= 0L) {
            stopSelf()
            return START_NOT_STICKY
        }

        // Always start foreground first
        startForeground(NOTIF_ID, buildNotification("Starting recording..."))

        // Check permission BEFORE accessing microphone
        if (!hasRecordPermission()) {
            updateNotification("Microphone permission denied", true)
            stopSelf()
            return START_NOT_STICKY
        }

        startChunkLoop()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAudioRecord()
        recordingJob?.cancel()
        serviceScope.cancel()
    }

    private fun hasRecordPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun startChunkLoop() {
        recordingJob?.cancel()
        recordingJob = serviceScope.launch {
            while (isActive) {
                val file = createChunkFile(sessionId, chunkSequence)
                val startMs = System.currentTimeMillis()

                val success = recordOneChunkToWav(file)

                if (!success) {
                    // Permission was revoked mid-session or hardware error
                    updateNotification("Recording failed", true)
                    break
                }

                val endMs = System.currentTimeMillis()

                val chunk = AudioChunkEntity(
                    sessionId = sessionId,
                    filePath = file.absolutePath,
                    sequence = chunkSequence,
                    startMs = startMs,
                    endMs = endMs,
                    uploaded = false,
                    transcripted = false,
                    error = null
                )
                audioChunkDao.insertChunk(chunk)

                chunkSequence++
            }
        }
    }

    private suspend fun recordOneChunkToWav(outFile: File): Boolean = withContext(Dispatchers.IO) {
        stopAudioRecord()

        // Double-check permission (can be revoked at any time)
        if (!hasRecordPermission()) {
            updateNotification("Microphone access revoked", true)
            return@withContext false
        }

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                updateNotification("Microphone not available", true)
                return@withContext false
            }

            audioRecord?.startRecording()
            if (audioRecord?.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                updateNotification("Microphone in use by another app", true)
                return@withContext false
            }

            updateNotification("Recording…")

            val buffer = ByteArray(bufferSize)
            var totalAudioBytes = 0L

            outFile.outputStream().use { fos ->
                DataOutputStream(BufferedOutputStream(fos)).use { dataOut ->
                    writeWavHeader(dataOut, sampleRate, 1, 16)

                    val startTime = System.currentTimeMillis()
                    while (isActive &&
                        System.currentTimeMillis() - startTime < 30_000L &&
                        audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING
                    ) {
                        val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                        if (read > 0) {
                            dataOut.write(buffer, 0, read)
                            totalAudioBytes += read
                        }
                    }
                    dataOut.flush()
                }
            }

            stopAudioRecord()
            fixWavHeader(outFile, totalAudioBytes)
            return@withContext true

        } catch (e: SecurityException) {
            updateNotification("Permission denied during recording", true)
            return@withContext false
        } catch (e: Exception) {
            updateNotification("Recording error: ${e.message}", true)
            return@withContext false
        }
    }

    private fun stopAudioRecord() {
        try {
            audioRecord?.apply {
                if (recordingState == AudioRecord.RECORDSTATE_RECORDING) stop()
                release()
            }
        } catch (_: Exception) { }
        audioRecord = null
    }

    // ───────────────── WAV Helpers ─────────────────

    private fun writeWavHeader(out: DataOutputStream, sampleRate: Int, channels: Int, bitsPerSample: Int) {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample) / 8

        out.writeBytes("RIFF")
        out.writeInt(0)
        out.writeBytes("WAVE")
        out.writeBytes("fmt ")
        out.writeInt(Integer.reverseBytes(16))
        out.writeShort(java.lang.Short.reverseBytes(1.toShort()).toInt())
        out.writeShort(java.lang.Short.reverseBytes(channels.toShort()).toInt())
        out.writeInt(Integer.reverseBytes(sampleRate))
        out.writeInt(Integer.reverseBytes(byteRate))
        out.writeShort(java.lang.Short.reverseBytes(blockAlign.toShort()).toInt())
        out.writeShort(java.lang.Short.reverseBytes(bitsPerSample.toShort()).toInt())
        out.writeBytes("data")
        out.writeInt(0)
    }

    private fun fixWavHeader(file: File, totalAudioBytes: Long) {
        try {
            RandomAccessFile(file, "rw").use { raf ->
                val dataSize = totalAudioBytes.toInt()
                val riffSize = dataSize + 36

                raf.seek(4)
                raf.writeInt(Integer.reverseBytes(riffSize))

                raf.seek(40)
                raf.writeInt(Integer.reverseBytes(dataSize))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ───────────────── Notification ─────────────────

    private fun updateNotification(text: String, isError: Boolean = false) {
        val notification = buildNotification(text, isError)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIF_ID, notification)
    }

    private fun buildNotification(contentText: String, isError: Boolean = false): Notification {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.microphone)
            .setContentTitle("TwinMind Recording")
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(!isError)
            .setContentIntent(pendingIntent)
            .setColorized(true)
            .apply {
                if (isError) {
                    setColor(0xFFD32F2F.toInt())// red
                    setOngoing(false)
                }
            }
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Meeting Recording",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun createChunkFile(sessionId: Long, seq: Int): File {
        val dir = File(filesDir, "audio_chunks/$sessionId").apply { mkdirs() }
        return File(dir, "chunk_${seq}.wav")
    }

    companion object {
        private const val CHANNEL_ID = "recording_channel"
        private const val NOTIF_ID = 1001
        const val EXTRA_SESSION_ID = "session_id"

        fun start(context: Context, sessionId: Long) {
            val intent = Intent(context, RecordingService::class.java).apply {
                putExtra(EXTRA_SESSION_ID, sessionId)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, RecordingService::class.java))
        }
    }
}