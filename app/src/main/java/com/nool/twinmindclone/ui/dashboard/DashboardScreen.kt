package com.nool.twinmindclone.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nool.twinmindclone.data.local.MeetingSessionEntity
import java.util.Date

import androidx.compose.material.icons.Icons
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.ButtonDefaults
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.util.lerp
import com.nool.twinmindclone.R
import kotlin.math.absoluteValue

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    onStartNewMeeting: (Long) -> Unit,
    onOpenSummary: (Long) -> Unit
) {
    val sessions by viewModel.sessions.collectAsState()

    Scaffold(
        topBar = { TwinMindTopBar() },
        bottomBar = { TwinMindBottomBar(
            onStartRecording = {
                // Call ViewModel to create new session + navigate
                onStartNewMeeting(0L) // or better: trigger VM to create real session
            }
        ) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(5.dp)
        ) {

            Text(
                text = "Insights",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 11.dp)
            )
            Spacer(Modifier.height(16.dp))

            MindPalacePager(
                onStartRecording = {
                    // Call ViewModel to create new session + navigate
                    onStartNewMeeting(0L) // or better: trigger VM to create real session
                },
                onComingSoon = {

                }
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Up next",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 11.dp)
            )

            Spacer(Modifier.height(8.dp))

            MeetingList(
                meetings = sessions,
                onOpenSummary = onOpenSummary,
            )
        }
    }
}

@Composable
fun TwinMindTopBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Profile circle
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Gray)
        )

        Spacer(Modifier.width(12.dp))

        Column {
            Text(
                text = "KHALEEL's TwinMind",
                style = MaterialTheme.typography.titleMedium
            )
//            Row {
//                Text("Suggestions  •  To-do  •  Digest  •  Insights",
//                    style = MaterialTheme.typography.bodySmall,
//                    color = Color.Gray
//                )
//            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MindPalacePager(
    onStartRecording: () -> Unit,
    onComingSoon: () -> Unit,
    modifier: Modifier = Modifier
) {
    val realPageCount = 4
    val pagerState = rememberPagerState(
        initialPage = realPageCount * 1000,
        pageCount = { realPageCount * 2000 }
    )
    val scope = rememberCoroutineScope()

    // Tab items with dynamic colors
    val tabs = listOf(
        TabItem(R.drawable.menu, "Suggestions", Color(0xFFD9F0F0), Color(0xFFD9F0F0), R.drawable.brainstorm),
        TabItem(R.drawable.checklist, "To-do", Color(0xFFFFF2CC), Color(0xFFFFF2CC), R.drawable.to_do_list),
        TabItem(R.drawable.calendar, "Digest", Color(0xFFF4EDF1), Color(0xFFF4EDF1), R.drawable.note),
        TabItem(R.drawable.idea, "Insights", Color(0xFFCEECD5), Color(0xFFCEECD5), R.drawable.brainstorm)
    )

    val selectedIndex = pagerState.currentPage % tabs.size

    Column(modifier = modifier.fillMaxWidth()) {

        // ── Top Tab Row ───────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {

            tabs.forEachIndexed { index, tab ->
                val selected = selectedIndex == index

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(8.dp) // removed clickable here
                ) {

                    // --- Icon ONLY clickable ---
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                color = if (selected) tab.highlightColor
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable {
                                scope.launch {
                                    val base = pagerState.currentPage -
                                            (pagerState.currentPage % tabs.size)
                                    pagerState.animateScrollToPage(base + index)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = tab.icon),
                            contentDescription = tab.label,
                            modifier = Modifier.size(32.dp),
                            colorFilter = ColorFilter.tint(
                                if (selected) Color.Black
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Color.Black
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }


        Spacer(modifier = Modifier.height(16.dp))

        // ── Pager (Swipeable Cards) ───────────────────────────
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            pageSpacing = 10.dp,
            contentPadding = PaddingValues(horizontal = 28.dp)
        ) { page ->

            val logicalPage = page % realPageCount
            val selectedTabObj = tabs[logicalPage]

            val pageOffset =
                ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue

            MindPalacePageCard(
                title = when (logicalPage) {
                    0 -> "Suggestions for You"
                    1 -> "Your To-Do List"
                    2 -> "Your Daily Brief"
                    else -> "Your Mind Palace"
                },
                description = when (logicalPage) {
                    0 -> "Discover recurring themes in your conversations and thoughts"
                    1 -> "TwinMind will automatically track to-dos from your memories."
                    2 -> "Capture memories today to get your digest tomorrow."
                    else -> "TwinMind reveals the trends behind your daily flow."
                },
                buttonText = if (logicalPage == 0) "Start new recording" else "Coming Soon",
                onClick = if (logicalPage == 0) onStartRecording else onComingSoon,
                backgroundColor = selectedTabObj.cardBackground,
                backgroundImage = selectedTabObj.backgroundImage,
                modifier = Modifier
                    .graphicsLayer {
                        val scale = lerp(1f, 1f, 1f - pageOffset.coerceIn(0f, 1f))
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(0.3f, 1f, 1f - pageOffset.coerceIn(0f, 1f))
                    }
                    .fillMaxWidth()
                    .height(280.dp)
            )
        }
    }
}



// Simple data class for tabs
private data class TabItem(
    val icon: Int,              // Top icon
    val label: String,          // Tab label
    val highlightColor: Color,  // Selected icon color
    val cardBackground: Color,  // Background color overlay for card
    val backgroundImage: Int    // Drawable resource for card background
)

// Updated Card with fixed height support
@Composable
fun MindPalacePageCard(
    title: String,
    description: String,
    buttonText: String,
    onClick: () -> Unit,
    backgroundColor: Color,
    backgroundImage: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {

        Box(modifier = Modifier.fillMaxSize()) {

            // 👉 Background image at top-right
            Image(
                painter = painterResource(id = backgroundImage),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(100.dp)               // adjust size as needed
                    .padding(12.dp),
                alpha = 0.35f                  // light overlay look
            )

            // Existing card content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    Text(text = description, style = MaterialTheme.typography.bodyMedium)
                }

                OutlinedButton(
                    onClick = onClick,
                    modifier = Modifier
                        .wrapContentWidth()
                        .align(Alignment.Start),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,              // background
                        contentColor = MaterialTheme.colorScheme.primary // icon + text color
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = R.drawable.lock),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(buttonText)
                    }
                }
            }
        }
    }
}



@Composable
fun MeetingList(
    meetings: List<MeetingSessionEntity>,
    onOpenSummary: (Long) -> Unit
) {
    if (meetings.isEmpty()) {
        Text(
            "No meetings yet. Tap “Capture Note”.",
            modifier = Modifier.padding(horizontal = 11.dp)
        )
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 11.dp)
        ) {
            meetings.forEach { session ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSummary(session.id) },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = session.title ?: "${session.title}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Recording on ${Date(session.startedAt)} Duration: ${session.totalDurationSec}s",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun TwinMindBottomBar(onStartRecording: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = { /* Ask TwinMind */ },
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .weight(1f)
                .height(52.dp)    // bigger height
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.shines),
                    contentDescription = "Ask TwinMind",
                    modifier = Modifier.size(20.dp)   // bigger icon
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ask TwinMind")
            }
        }

        Button(
            onClick = onStartRecording,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .weight(1f)
                .height(52.dp) // bigger height
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.microphone),
                    contentDescription = "Capture Note",
                    modifier = Modifier.size(20.dp),
                    colorFilter = ColorFilter.tint(Color.White)   // ← makes the icon white
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Capture Note")
            }
        }
    }
}
