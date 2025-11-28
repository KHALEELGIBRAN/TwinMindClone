package com.nool.twinmindclone.di

import android.content.Context
import androidx.room.Room
import com.nool.twinmindclone.data.local.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton


@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "twinmind.db"
        ).build()

    @Provides fun provideMeetingDao(db: AppDatabase) = db.meetingDao()
    @Provides fun provideAudioChunkDao(db: AppDatabase) = db.audioChunkDao()
    @Provides fun provideTranscriptDao(db: AppDatabase) = db.transcriptDao()
    @Provides fun provideSummaryDao(db: AppDatabase) = db.summaryDao()
}