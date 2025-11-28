package com.nool.twinmindclone.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@Database(
    entities = [
        MeetingSessionEntity::class,
        AudioChunkEntity::class,
        TranscriptEntity::class,
        SummaryEntity::class
    ],
    version = 1,
    exportSchema = false   // 👈 add this
)
@TypeConverters(EnumsConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun meetingDao(): MeetingDao
    abstract fun audioChunkDao(): AudioChunkDao
    abstract fun transcriptDao(): TranscriptDao
    abstract fun summaryDao(): SummaryDao
}

class EnumsConverter {
    @TypeConverter
    fun fromSessionStatus(value: SessionStatus): String = value.name
    @TypeConverter
    fun toSessionStatus(value: String): SessionStatus = SessionStatus.valueOf(value)

    @TypeConverter
    fun fromSummaryStatus(value: SummaryStatus): String = value.name
    @TypeConverter
    fun toSummaryStatus(value: String): SummaryStatus = SummaryStatus.valueOf(value)
}