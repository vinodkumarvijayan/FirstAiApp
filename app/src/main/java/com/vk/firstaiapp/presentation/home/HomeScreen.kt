package com.vk.firstaiapp.presentation.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vk.firstaiapp.presentation.navigation.Screen
import com.vk.firstaiapp.ui.theme.FirstAiAppTheme

/** Data class representing a single day in the 31 Days Challenge list. */
data class DayItem(
    val title: String,
    val description: String,
    val route: String
)

/**
 * The Master list screen displaying all 31 Days of Android AI.
 *
 * @param onNavigate Lambda function triggered to navigate to a specific route.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    val days = listOf(
        DayItem("Day 1 & 2: Chat & Basics", "Tokens, TTFT, Latency, and Streaming", Screen.Chat.route),
        DayItem("Day 3: Sampler Playground", "Temperature, Top-K, and Top-P concepts", Screen.Sampler.route),
        DayItem("Day 4: Roast Reviewer", "Prompt Engineering, Personas, and Formatting", Screen.Roast.route),
        DayItem("Day 5: Mock Interviewer", "Multi-turn chat & Memory comparison (Full vs Last 3 turns)", Screen.MockInterview.route),
        DayItem("Day 6: Reliable Output", "Structured JSON Schema & Validation (Quiz Show)", Screen.Quiz.route),
        DayItem("Day 7: Production-Safe AI", "Retries, 30s timeout, offline guard, wrong model & App Check", Screen.SafeDemo.route),
        DayItem("Day 8: Can my phone run AI?", "Device RAM/storage, Gemini Nano status & model fit check", Screen.DeviceCheck.route),
        DayItem("Day 9: Offline summariser", "Gemini Nano summarization with honest cloud fallback", Screen.OfflineSummarizer.route)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("31 Days of Android AI") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(days) { day ->
                Card(
                    onClick = { onNavigate(day.route) },
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = day.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = day.description,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Home Screen Light")
@Preview(name = "Home Screen Dark", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
fun HomeScreenPreview() {
    FirstAiAppTheme {
        HomeScreen(onNavigate = {})
    }
}