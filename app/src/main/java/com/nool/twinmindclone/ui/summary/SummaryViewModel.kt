package com.nool.twinmindclone.ui.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nool.twinmindclone.data.local.SummaryStatus
import com.nool.twinmindclone.data.repository.SummaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class SummaryUiState(
    val isLoading: Boolean = true,
    val title: String = "",
    val summary: String = "",
    val actionItems: String = "",
    val keyPoints: String = "",
    val error: String? = null
)

@HiltViewModel
class SummaryViewModel @Inject constructor(
    private val summaryRepository: SummaryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SummaryUiState())
    val uiState: StateFlow<SummaryUiState> = _uiState.asStateFlow()

    fun load(sessionId: Long) {
        // avoid re-triggering for the same session if you want
        viewModelScope.launch {
            _uiState.value = SummaryUiState(isLoading = true)

            // 1) Start generation in background
//            summaryRepository.generateSummaryForSession(sessionId)

            // 2) Observe summary changes
            summaryRepository.getSummary(sessionId).collectLatest { summaryEntity ->
                if (summaryEntity == null) {
                    _uiState.value = SummaryUiState(
                        isLoading = true,
                        error = null
                    )
                } else {
                    when (summaryEntity.status) {
                        SummaryStatus.GENERATING, SummaryStatus.PENDING -> {
                            _uiState.value = SummaryUiState(
                                isLoading = true,
                                error = null
                            )
                        }

                        SummaryStatus.COMPLETED -> {
                            _uiState.value = SummaryUiState(
                                isLoading = false,
                                title = summaryEntity.title.orEmpty(),
                                summary = summaryEntity.summary.orEmpty(),
                                actionItems = summaryEntity.actionItems.orEmpty(),
                                keyPoints = summaryEntity.keyPoints.orEmpty(),
                                error = null
                            )
                        }

                        SummaryStatus.FAILED -> {
                            _uiState.value = SummaryUiState(
                                isLoading = false,
                                error = summaryEntity.error ?: "Failed to generate summary"
                            )
                        }
                    }
                }
            }
        }
    }

    fun retry(sessionId: Long) {
        load(sessionId)
    }
}
