package com.nool.twinmindclone.di

import com.nool.twinmindclone.data.remote.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/") // Updated
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideGeminiService(retrofit: Retrofit): GeminiService =
        retrofit.create(GeminiService::class.java)

    // Real transcription using Gemini
    // ✅ Transcription now uses LOCAL dummy, NOT Gemini
    @Provides
    @Singleton
    fun provideTranscriptionApi(
        impl: VoskTranscriptionApi
    ): TranscriptionApi = impl

    // Real summary using Gemini
    @Provides
    @Singleton
    fun provideSummaryApi(
        impl: GeminiSummaryApi
    ): SummaryApi = impl
}
