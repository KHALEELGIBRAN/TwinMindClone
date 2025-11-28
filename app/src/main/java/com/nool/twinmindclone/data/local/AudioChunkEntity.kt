package com.nool.twinmindclone.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "audio_chunks",
    foreignKeys = [
        ForeignKey(
            entity = MeetingSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class AudioChunkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val filePath: String,
    val sequence: Int,              // 0,1,2... ensures order
    val startMs: Long,              // relative to meeting start
    val endMs: Long,
    val uploaded: Boolean,          // uploaded to transcription API
    val transcripted: Boolean,      // transcription done
    val error: String? = null
)
