package com.nool.twinmindclone.di

import com.nool.twinmindclone.data.local.AudioChunkDao
import com.nool.twinmindclone.data.local.TranscriptDao
import com.nool.twinmindclone.data.remote.TranscriptionApi
import com.nool.twinmindclone.data.repository.TranscriptionRepository
import com.nool.twinmindclone.data.repository.TranscriptionRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TranscriptionModule {

    @Provides
    @Singleton
    fun provideTranscriptionRepository(
        audioChunkDao: AudioChunkDao,
        transcriptDao: TranscriptDao,
        transcriptionApi: TranscriptionApi
    ): TranscriptionRepository = TranscriptionRepositoryImpl(
        audioChunkDao = audioChunkDao,
        transcriptDao = transcriptDao,
        transcriptionApi = transcriptionApi
    )
}
