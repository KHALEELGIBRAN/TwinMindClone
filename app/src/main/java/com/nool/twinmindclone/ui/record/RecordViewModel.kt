package com.nool.twinmindclone.ui.record

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.nool.twinmindclone.data.local.SummaryEntity
import com.nool.twinmindclone.data.local.SummaryStatus
import com.nool.twinmindclone.data.local.TranscriptEntity
import com.nool.twinmindclone.data.repository.MeetingRepository
import com.nool.twinmindclone.data.repository.SummaryRepository
import com.nool.twinmindclone.data.repository.TranscriptionRepository
import com.nool.twinmindclone.worker.TranscriptionWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@HiltViewModel
class RecordViewModel @Inject constructor(
    private val meetingRepository: MeetingRepository,
    private val summaryRepository: SummaryRepository,
    private val transcriptionRepository: TranscriptionRepository,
    private val workManager: WorkManager
) : ViewModel() {

    // UI state
    data class UiState(
        val isRecording: Boolean = false,
        val statusText: String = "Stopped",
        val elapsedSec: Int = 0,
        val currentSessionId: Long? = null,

        // NEW: Show latest summary when not recording
        val latestSummary: SummaryEntity? = null,
        val isSummaryLoading: Boolean = false,

        val latestTranscript: TranscriptEntity? = null,
        val isTranscriptLoading: Boolean = false,
    )

    private val _uiState = MutableStateFlow(UiState())
    private var timerJob: Job? = null
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()



    init {
        // Observe summary
        viewModelScope.launch {
            summaryRepository.getLatestCompletedSummary().collect { summary ->
                _uiState.update {
                    it.copy(
                        latestSummary = summary,
                        // In ViewModel — update this logic
//                        isSummaryLoading = summary?.status != SummaryStatus.COMPLETED && !it.isRecording
                    )
                }
            }
        }

        // Observe latest transcript (separately!)
        viewModelScope.launch {
            transcriptionRepository.getLatestCompletedTranscripts().collect { transcript ->
                _uiState.update {
                    it.copy(
                        latestTranscript = transcript,
//                        isTranscriptLoading = transcript == null && it.currentSessionId != null && !it.isRecording
                    )
                }
            }
        }
    }

    fun onRecordClicked(context: Context) {
        val current = _uiState.value
        if (current.isRecording) {
            stopRecording(context)
        } else {
            startRecording()
        }
    }

    private fun startRecording() {
        viewModelScope.launch {
            val sessionId = meetingRepository.createNewSession()
            _uiState.update {
                it.copy(
                    isRecording = true,
                    statusText = "Recording...",
                    elapsedSec = 0,
                    currentSessionId = sessionId
                )
            }
            startTimer()
        }
    }

    private fun stopRecording(context: Context) {
        val sessionId = _uiState.value.currentSessionId ?: return
        viewModelScope.launch {
            timerJob?.cancel()
            timerJob = null

            meetingRepository.endSession(sessionId, _uiState.value.elapsedSec)

            // FORCE LOADER ON + CLEAR OLD DATA
            _uiState.update {
                it.copy(
                    isRecording = false,
                    statusText = "Processing...",
                    latestSummary = null,
                    latestTranscript = null,
                    isSummaryLoading = true,
                    isTranscriptLoading = true
                )
            }

            val workRequest = OneTimeWorkRequestBuilder<TranscriptionWorker>()
                .setInputData(workDataOf("sessionId" to sessionId))
                .build()

            val workManager = WorkManager.getInstance(context)
            workManager.enqueue(workRequest)

            // THIS IS THE KEY: Listen to the worker result
            workManager.getWorkInfoByIdLiveData(workRequest.id).observeForever { info ->
                if (info?.state?.isFinished == true) {
                    viewModelScope.launch {
                        if (info.state == WorkInfo.State.SUCCEEDED) {
                            Log.d("RecordViewModel", "Worker SUCCESS → stopping loader")
                            _uiState.update {
                                it.copy(
                                    isSummaryLoading = false,
                                    isTranscriptLoading = false,
                                    statusText = "Ready"
                                )
                            }
                        } else if (info.state == WorkInfo.State.FAILED) {
                            _uiState.update {
                                it.copy(
                                    isSummaryLoading = false,
                                    isTranscriptLoading = false,
                                    statusText = "Failed"
                                )
                            }
                        }
                    }
                    // Remove observer after first finish
                    workManager.getWorkInfoByIdLiveData(workRequest.id).removeObserver {}
                }
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel() // safety
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L) // every second
                _uiState.update { it.copy(elapsedSec = it.elapsedSec + 1) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }


    fun updateElapsed(seconds: Int) {
        _uiState.update { it.copy(elapsedSec = seconds) }
    }

    fun updateStatus(status: String) {
        _uiState.update { it.copy(statusText = status) }
    }
}