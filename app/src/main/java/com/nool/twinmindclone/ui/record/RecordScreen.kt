package com.nool.twinmindclone.ui.record

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.nool.twinmindclone.R
import com.nool.twinmindclone.data.local.SummaryEntity
import com.nool.twinmindclone.data.local.SummaryStatus
import com.nool.twinmindclone.data.local.TranscriptEntity
import com.nool.twinmindclone.recording.RecordingService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

enum class RecordTab(val label: String) {
    Questions("Questions"),
    Notes("Notes"),
    Transcript("Transcript")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(
    sessionId: Long,
    autoStart: Boolean = false,
    viewModel: RecordViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { RecordTab.entries.size })
    val scope = rememberCoroutineScope()   // 🔥 for tab → pager sync

    // Auto-switch to Notes tab when recording stops
    LaunchedEffect(state.isRecording, state.currentSessionId) {
        if (!state.isRecording && state.currentSessionId != null) {
            pagerState.animateScrollToPage(RecordTab.Notes.ordinal)
        }
    }

    // Auto-start recording if requested
    LaunchedEffect(autoStart) {
        if (autoStart && !state.isRecording) {
            viewModel.onRecordClicked(context)
        }
    }

    // Start/stop foreground service when recording state changes
    LaunchedEffect(state.isRecording, state.currentSessionId) {
        if (state.isRecording && state.currentSessionId != null) {
            RecordingService.start(context, state.currentSessionId!!)
        } else {
            RecordingService.stop(context)
        }
    }

    // Just check notification permission on T+ (you can wire a real request later)
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        topBar = {
            RecordTopBar(
                isRecording = state.isRecording,
                elapsedSec = state.elapsedSec,
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            RecordHeaderTitle(
                isRecording = state.isRecording,
                summary = state.latestSummary,
                elapsedSec = state.elapsedSec
            )

            Spacer(Modifier.height(24.dp))

            // TabRow with animated indicator + click → swipe
            TabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    if (tabPositions.isNotEmpty()) {
                        TabRowDefaults.Indicator(
                            modifier = Modifier.tabIndicatorOffset(
                                currentTabPosition = tabPositions[pagerState.currentPage]
                            )
                        )
                    }
                }
            ) {
                RecordTab.entries.forEachIndexed { index, tab ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(index)  // 🔥 tap tab = swipe pager
                            }
                        },
                        text = {
                            Text(
                                text = tab.label,
                                fontWeight = if (pagerState.currentPage == index)
                                    FontWeight.SemiBold else FontWeight.Normal,
                                color = if (pagerState.currentPage == index)
                                    MaterialTheme.colorScheme.primary else Color.Gray
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                when (page) {
                    0 -> if (state.isRecording) TranscribingCenterContent() else QuestionsList()
                    1 -> NotesPlaceholder(
                        summary = state.latestSummary,
                        isLoading = state.isTranscriptLoading || state.isSummaryLoading
                    )
                    2 -> TranscriptPlaceholder(
                        transcript = state.latestTranscript,
                        isLoading = state.isTranscriptLoading
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            RecordBottomBar(
                isRecording = state.isRecording,
                onAskTwinMind = { /* hook later */ },
                onStop = { viewModel.onRecordClicked(context) }
            )
        }
    }
}

// ───────────────── UI Components ─────────────────

@Composable
private fun RecordTopBar(isRecording: Boolean, elapsedSec: Int, onBack: () -> Unit) {
    Surface(shadowElevation = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.clickable { onBack() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text("Back", color = MaterialTheme.colorScheme.primary)
            }

            Spacer(Modifier.weight(1f))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(
                            if (isRecording) Color.Red else Color.Black,
                            CircleShape
                        )
                )
                Spacer(Modifier.width(8.dp))
                Text(String.format("%02d:%02d", elapsedSec / 60, elapsedSec % 60))
            }

            Spacer(Modifier.weight(1f))

            IconButton(onClick = { /* share later */ }) {
                Image(
                    painter = painterResource(R.drawable.share),
                    contentDescription = "Share",
                    modifier = Modifier.size(22.dp),
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@Composable
private fun RecordHeaderTitle(
    isRecording: Boolean,
    summary: SummaryEntity?,
    elapsedSec: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        val title = when {
            isRecording -> "Listening and taking notes..."
            summary?.status == SummaryStatus.COMPLETED -> summary.title ?: "Meeting Notes"
            else -> "Empty Audio Recording"
        }

        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold
            )
        )

        Spacer(Modifier.height(6.dp))

        val timeText = remember {
            SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(Date())
        }
        Text(
            text = "$timeText • ${elapsedSec}s",
            color = Color.Gray,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun QuestionsList() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuestionCard("📝  Draft a follow-up email with next steps")
        QuestionCard("🌟  Find memorable moments and funny quotes")
        QuestionCard("💡  What are the key insights?")
    }
}

@Composable
private fun QuestionCard(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, Color(0xFFE3E5EA))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Go",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun TranscribingCenterContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
            .padding(top = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "≋",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium
            )
        }

        Spacer(Modifier.height(32.dp))

        Text(
            text = "TwinMind is transcribing…",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "You can lock the screen or switch apps.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NotesPlaceholder(
    summary: SummaryEntity?,
    isLoading: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
    ) {
        when {
            isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 5.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(32.dp))
                    Text(
                        "TwinMind is thinking...",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Transcribing • Summarizing • Extracting actions...",
                        color = Color.Gray
                    )
                }
            }

            summary?.status == SummaryStatus.COMPLETED -> {
                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        summary.title ?: "Meeting Notes",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        summary.summary.orEmpty(),
                        color = Color(0xFF333333)
                    )
                    summary.actionItems?.takeIf { it.isNotBlank() }?.let { actions ->
                        Text(
                            "Action Items",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(actions.trim())
                    }
                }
            }

            else -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No notes yet. Record a meeting to see the magic!",
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
private fun TranscriptPlaceholder(
    transcript: TranscriptEntity?,
    isLoading: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
    ) {
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(16.dp))
                        Text("Generating transcript...", color = Color.Gray)
                    }
                }
            }

            transcript != null -> {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        "Transcript",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        transcript.text,
                        color = Color(0xFF444444)
                    )
                }
            }

            else -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No transcript available yet.", color = Color.Gray)
                }
            }
        }
    }
}

@Composable
private fun RecordBottomBar(
    isRecording: Boolean,
    onAskTwinMind: () -> Unit,
    onStop: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onAskTwinMind,
            modifier = Modifier
                .weight(1f)
                .height(56.dp),
            shape = RoundedCornerShape(50)
        ) {
            Image(
                painter = painterResource(R.drawable.shines),
                contentDescription = "AI",
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("Ask TwinMind", fontWeight = FontWeight.Medium)
        }

        if (isRecording) {
            Button(
                onClick = onStop,
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF5252).copy(alpha = 0.12f),
                    contentColor = Color(0xFFD32F2F)
                )
            ) {
                Text("Stop", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// Indicator helper for TabRow
private fun Modifier.tabIndicatorOffset(
    currentTabPosition: TabPosition
): Modifier = this
    .wrapContentSize(Alignment.BottomStart)
    .offset(x = currentTabPosition.left)
    .width(currentTabPosition.width)
