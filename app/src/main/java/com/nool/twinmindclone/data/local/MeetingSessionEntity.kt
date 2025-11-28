package com.nool.twinmindclone.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "meeting_sessions")
data class MeetingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String?,
    val startedAt: Long,
    val endedAt: Long?,
    val status: SessionStatus,
    val totalDurationSec: Int,
)

enum class SessionStatus {
    RECORDING, PAUSED, COMPLETED, FAILED
}
