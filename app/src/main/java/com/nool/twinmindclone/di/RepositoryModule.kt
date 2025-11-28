package com.nool.twinmindclone.di

import com.nool.twinmindclone.data.local.AudioChunkDao
import com.nool.twinmindclone.data.local.MeetingDao
import com.nool.twinmindclone.data.local.SummaryDao
import com.nool.twinmindclone.data.local.TranscriptDao
import com.nool.twinmindclone.data.repository.MeetingRepository
import com.nool.twinmindclone.data.repository.MeetingRepositoryImpl
import com.nool.twinmindclone.data.repository.SummaryRepository
import com.nool.twinmindclone.data.repository.SummaryRepositoryImpl
import com.nool.twinmindclone.data.remote.GeminiSummaryApi
import com.nool.twinmindclone.data.remote.TranscriptionApi
import com.nool.twinmindclone.data.repository.TranscriptionRepository
import com.nool.twinmindclone.data.repository.TranscriptionRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.InstallIn
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideMeetingRepository(
        meetingDao: MeetingDao
    ): MeetingRepository = MeetingRepositoryImpl(meetingDao)

    @Provides
    @Singleton
    fun provideSummaryRepository(
        summaryDao: SummaryDao,
        meetingDao: MeetingDao,
        transcriptDao: TranscriptDao,
        geminiApi: GeminiSummaryApi
    ): SummaryRepository = SummaryRepositoryImpl(summaryDao,meetingDao, transcriptDao, geminiApi)

//    @Provides
//    @Singleton
//    fun provideTranscriptionRepository(
//        audioChunkDao: AudioChunkDao,
//        transcriptDao1: TranscriptDao,
//        transcriptionApi: TranscriptionApi
//    ): TranscriptionRepository = TranscriptionRepositoryImpl(audioChunkDao, transcriptDao1, transcriptionApi)

}
