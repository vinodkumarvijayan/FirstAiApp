package com.vk.firstaiapp.presentation.chat

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ==========================================
// Notebook Color Palette
// ==========================================
object NotebookColors {
    val LightBg = Color(0xFFFBF7EE)
    val LightText = Color(0xFF073042)
    val LightPrimary = Color(0xFF157447)
    val LightAccent = Color(0xFF2747D4)
    val LightWarning = Color(0xFFB3541E)
    val LightBorder = Color(0xFFE2D9C5)
    val LightCardBg = Color(0xFFFFFFFF)

    val DarkBg = Color(0xFF121815)
    val DarkText = Color(0xFFEAE0D0)
    val DarkPrimary = Color(0xFF229E60)
    val DarkAccent = Color(0xFF4F70E8)
    val DarkWarning = Color(0xFFD87035)
    val DarkBorder = Color(0xFF28362F)
    val DarkCardBg = Color(0xFF1A2420)
}

@Composable
fun NotebookTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val bg = if (darkTheme) NotebookColors.DarkBg else NotebookColors.LightBg

    MaterialTheme(
        colorScheme = if (darkTheme) {
            darkColorScheme(
                background = NotebookColors.DarkBg,
                surface = NotebookColors.DarkCardBg,
                primary = NotebookColors.DarkPrimary,
                secondary = NotebookColors.DarkAccent,
                error = NotebookColors.DarkWarning,
                onBackground = NotebookColors.DarkText,
                onSurface = NotebookColors.DarkText
            )
        } else {
            lightColorScheme(
                background = NotebookColors.LightBg,
                surface = NotebookColors.LightCardBg,
                primary = NotebookColors.LightPrimary,
                secondary = NotebookColors.LightAccent,
                error = NotebookColors.LightWarning,
                onBackground = NotebookColors.LightText,
                onSurface = NotebookColors.LightText
            )
        }
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bg
        ) {
            content()
        }
    }
}

// ==========================================
// Screen 1: Setup Screen
// ==========================================
@Composable
fun SetupScreen(
    uiState: InterviewUiState,
    onTopicSelected: (String) -> Unit,
    onLevelSelected: (String) -> Unit,
    onStartInterview: () -> Unit,
    modifier: Modifier = Modifier,
    isDark: Boolean = false
) {
    val textColor = if (isDark) NotebookColors.DarkText else NotebookColors.LightText
    val borderColor = if (isDark) NotebookColors.DarkBorder else NotebookColors.LightBorder
    val primaryColor = if (isDark) NotebookColors.DarkPrimary else NotebookColors.LightPrimary

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Ready for your interview?",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
        Text(
            text = "Multi-turn chat · History · Token counting · Stateless · Sliding window · Usage metadata",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = primaryColor
        )
        Text(
            text = "• Multi-turn chat: Enables continuous conversation memory.\n• History: Past messages attached to every new prompt.\n• Token counting: Tracks cumulative context consumption.\n• Stateless: LLMs treat each API request independently without built-in memory.\n• Sliding window: Keeps only recent turns (like Last 3) to fit token limits.\n• Usage metadata: Provides exact prompt and candidate token counts.",
            style = MaterialTheme.typography.bodySmall,
            color = textColor.copy(alpha = 0.8f)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Topic Section
        Text("Select Topic", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FakeInterviewData.topics.forEach { topic ->
                val selected = uiState.selectedTopic == topic
                FilterChip(
                    selected = selected,
                    onClick = { onTopicSelected(topic) },
                    label = { Text(topic, fontSize = 14.sp) },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Level Section
        Text("Select Level", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FakeInterviewData.levels.forEach { level ->
                val selected = uiState.selectedLevel == level
                OutlinedCard(
                    onClick = { onLevelSelected(level) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (selected) primaryColor else borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = level,
                            fontSize = 16.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = textColor
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Start Button
        Button(
            onClick = onStartInterview,
            enabled = !uiState.isWaitingForResponse,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                "Start interview",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ==========================================
// Screen 2: Interview Screen
// ==========================================
@Composable
fun InterviewScreen(
    uiState: InterviewUiState,
    onAnswerChanged: (String) -> Unit,
    onSendAnswer: () -> Unit,
    modifier: Modifier = Modifier,
    isDark: Boolean = false
) {
    val textColor = if (isDark) NotebookColors.DarkText else NotebookColors.LightText
    val borderColor = if (isDark) NotebookColors.DarkBorder else NotebookColors.LightBorder
    val primaryColor = if (isDark) NotebookColors.DarkPrimary else NotebookColors.LightPrimary
    val cardBg = if (isDark) NotebookColors.DarkCardBg else NotebookColors.LightCardBg

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Progress header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Question ${uiState.currentQuestionIndex + 1} of ${uiState.totalQuestions}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Text(
                text = "${uiState.tokenCount} tokens · ${uiState.costEstimate}",
                fontSize = 14.sp,
                color = if (isDark) Color.LightGray else Color.DarkGray
            )
        }

        // 5-step progress bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (i in 0 until uiState.totalQuestions) {
                val active = i <= uiState.currentQuestionIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (active) primaryColor else borderColor)
                )
            }
        }

        // Slim token meter bars growing left to right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(borderColor.copy(alpha = 0.3f))
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            uiState.requestTokenSizes.forEach { fraction ->
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction)
                        .clip(RoundedCornerShape(2.dp))
                        .background(primaryColor.copy(alpha = 0.7f))
                )
            }
        }

        val listState = rememberLazyListState()

        // Automatically scroll to the bottom when new messages arrive or loading state changes
        LaunchedEffect(uiState.messages.size, uiState.isWaitingForResponse) {
            val totalItems = uiState.messages.size + if (uiState.isWaitingForResponse) 1 else 0
            if (totalItems > 0) {
                listState.animateScrollToItem(totalItems - 1)
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(uiState.messages) { msg ->
                if (!msg.isUser) {
                    // Interviewer message (Left, outlined card)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        Text(
                            text = msg.text,
                            fontSize = 16.sp,
                            color = textColor,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    // User answer (Right, filled green card)
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = primaryColor),
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            Text(
                                text = msg.text,
                                fontSize = 16.sp,
                                color = Color.White,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }

            // Waiting / Three animated dots indicator
            if (uiState.isWaitingForResponse) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.width(80.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val infiniteTransition = rememberInfiniteTransition(label = "dots")
                            for (i in 0..2) {
                                val alpha by infiniteTransition.animateFloat(
                                    initialValue = 0.3f,
                                    targetValue = 1f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(400, delayMillis = i * 150),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "dot_$i"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(primaryColor.copy(alpha = alpha))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Input & Send button above keyboard
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = uiState.currentAnswerText,
                onValueChange = onAnswerChanged,
                enabled = !uiState.isWaitingForResponse,
                placeholder = { Text("Type your answer...", color = textColor.copy(alpha = 0.5f)) },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = primaryColor,
                    unfocusedBorderColor = borderColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            )
            Button(
                onClick = onSendAnswer,
                enabled = uiState.currentAnswerText.isNotBlank() && !uiState.isWaitingForResponse,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

// ==========================================
// Screen 3: Scorecard Screen
// ==========================================
@Composable
fun ScorecardScreen(
    uiState: InterviewUiState,
    onShare: () -> Unit,
    onNewInterview: () -> Unit,
    modifier: Modifier = Modifier,
    isDark: Boolean = false
) {
    val textColor = if (isDark) NotebookColors.DarkText else NotebookColors.LightText
    val borderColor = if (isDark) NotebookColors.DarkBorder else NotebookColors.LightBorder
    val primaryColor = if (isDark) NotebookColors.DarkPrimary else NotebookColors.LightPrimary
    val cardBg = if (isDark) NotebookColors.DarkCardBg else NotebookColors.LightCardBg

    // Animated score counting up from 0
    val animatedScore by animateIntAsState(
        targetValue = uiState.finalScore,
        animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
        label = "score_animation"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Huge Score Header
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Interview Scorecard", fontSize = 18.sp, color = textColor.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "$animatedScore/10",
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                color = primaryColor
            )
        }

        // Cards: Strongest, Weakest, Study next
        ScorecardFeedbackCard(
            title = "Strongest answer",
            content = uiState.strongestAnswer,
            cardBg = cardBg,
            borderColor = borderColor,
            textColor = textColor
        )
        ScorecardFeedbackCard(
            title = "Weakest answer",
            content = uiState.weakestAnswer,
            cardBg = cardBg,
            borderColor = borderColor,
            textColor = textColor
        )
        ScorecardFeedbackCard(
            title = "Study next",
            content = uiState.studyNextTopic,
            cardBg = cardBg,
            borderColor = borderColor,
            textColor = textColor
        )

        // Two columns: "Full memory" and "Last 3 turns"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MemoryColumnCard(
                title = "Full memory",
                score = uiState.fullMemoryScore,
                tokens = uiState.fullMemoryTokens,
                cardBg = cardBg,
                borderColor = borderColor,
                textColor = textColor,
                modifier = Modifier.weight(1f)
            )
            MemoryColumnCard(
                title = "Last 3 turns",
                score = uiState.last3TurnsScore,
                tokens = uiState.last3TurnsTokens,
                cardBg = cardBg,
                borderColor = borderColor,
                textColor = textColor,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onShare,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, primaryColor),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
            ) {
                Text("Share", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = primaryColor)
            }
            Button(
                onClick = onNewInterview,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
            ) {
                Text(
                    "New interview",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun ScorecardFeedbackCard(
    title: String,
    content: String,
    cardBg: Color,
    borderColor: Color,
    textColor: Color
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = textColor.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(content, fontSize = 16.sp, color = textColor)
        }
    }
}

@Composable
fun MemoryColumnCard(
    title: String,
    score: String,
    tokens: String,
    cardBg: Color,
    borderColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, fontSize = 14.sp, color = textColor.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(4.dp))
            Text(score, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = textColor)
            Spacer(modifier = Modifier.height(2.dp))
            Text(tokens, fontSize = 12.sp, color = textColor.copy(alpha = 0.5f))
        }
    }
}

// ==========================================
// Previews for each screen in Light & Dark
// ==========================================
@Preview(name = "Setup - Light", showBackground = true)
@Composable
fun SetupScreenLightPreview() {
    NotebookTheme(darkTheme = false) {
        SetupScreen(
            uiState = InterviewUiState(),
            onTopicSelected = {},
            onLevelSelected = {},
            onStartInterview = {}
        )
    }
}

@Preview(name = "Setup - Dark", showBackground = true)
@Composable
fun SetupScreenDarkPreview() {
    NotebookTheme(darkTheme = true) {
        SetupScreen(
            uiState = InterviewUiState(),
            onTopicSelected = {},
            onLevelSelected = {},
            onStartInterview = {},
            isDark = true
        )
    }
}

@Preview(name = "Interview - Light", showBackground = true)
@Composable
fun InterviewScreenLightPreview() {
    NotebookTheme(darkTheme = false) {
        InterviewScreen(
            uiState = InterviewUiState(isWaitingForResponse = true),
            onAnswerChanged = {},
            onSendAnswer = {}
        )
    }
}

@Preview(name = "Interview - Dark", showBackground = true)
@Composable
fun InterviewScreenDarkPreview() {
    NotebookTheme(darkTheme = true) {
        InterviewScreen(
            uiState = InterviewUiState(isWaitingForResponse = true),
            onAnswerChanged = {},
            onSendAnswer = {},
            isDark = true
        )
    }
}

@Preview(name = "Scorecard - Light", showBackground = true)
@Composable
fun ScorecardScreenLightPreview() {
    NotebookTheme(darkTheme = false) {
        ScorecardScreen(
            uiState = InterviewUiState(),
            onShare = {},
            onNewInterview = {}
        )
    }
}

@Preview(name = "Scorecard - Dark", showBackground = true)
@Composable
fun ScorecardScreenDarkPreview() {
    NotebookTheme(darkTheme = true) {
        ScorecardScreen(
            uiState = InterviewUiState(),
            onShare = {},
            onNewInterview = {},
            isDark = true
        )
    }
}
