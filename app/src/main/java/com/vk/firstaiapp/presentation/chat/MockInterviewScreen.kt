package com.vk.firstaiapp.presentation.chat

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

/**
 * Main container screen for the Mock Interviewer app (Day 5).
 * Handles switching between Setup, Active Interview, and Scorecard screens,
 * connects to InterviewViewModel, and implements scorecard sharing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockInterviewScreen(
    modifier: Modifier = Modifier,
    viewModel: InterviewViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val graphicsLayer = rememberGraphicsLayer()

    // Function to share the scorecard screenshot using FileProvider
    val shareScorecard: () -> Unit = {
        coroutineScope.launch {
            val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
            val cachePath = File(context.cacheDir, "images")
            cachePath.mkdirs()
            val file = File(cachePath, "interview_scorecard.png")
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Scorecard"))
        }
    }

    MockInterviewScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onTopicSelected = { viewModel.updateTopic(it) },
        onLevelSelected = { viewModel.updateLevel(it) },
        onStartInterview = { viewModel.startInterview() },
        onAnswerChanged = { viewModel.updateAnswerText(it) },
        onSendAnswer = { viewModel.submitAnswer() },
        onRetry = { viewModel.retryLast() },
        onNewInterview = { viewModel.resetInterview() },
        onShareScorecard = shareScorecard,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockInterviewScreen(
    uiState: InterviewUiState,
    onNavigateBack: () -> Unit,
    onTopicSelected: (String) -> Unit,
    onLevelSelected: (String) -> Unit,
    onStartInterview: () -> Unit,
    onAnswerChanged: (String) -> Unit,
    onSendAnswer: () -> Unit,
    onRetry: () -> Unit,
    onNewInterview: () -> Unit,
    onShareScorecard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val graphicsLayer = rememberGraphicsLayer()

    NotebookTheme(darkTheme = false) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Day 5: Mock Interviewer") },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                uiState.error?.let { error ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = error.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = onRetry,
                                enabled = !uiState.isWaitingForResponse
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }

                // Screen Switcher based on currentScreen state
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (uiState.currentScreen) {
                        InterviewScreenState.Setup -> {
                            SetupScreen(
                                uiState = uiState,
                                onTopicSelected = onTopicSelected,
                                onLevelSelected = onLevelSelected,
                                onStartInterview = onStartInterview
                            )
                        }
                        InterviewScreenState.Interview -> {
                            InterviewScreen(
                                uiState = uiState,
                                onAnswerChanged = onAnswerChanged,
                                onSendAnswer = onSendAnswer
                            )
                        }
                        InterviewScreenState.Scorecard -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawWithContent {
                                        graphicsLayer.record { this@drawWithContent.drawContent() }
                                        drawContent()
                                    }
                            ) {
                                ScorecardScreen(
                                    uiState = uiState,
                                    onShare = onShareScorecard,
                                    onNewInterview = onNewInterview
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Mock Interview Setup - Light", showBackground = true)
@Composable
fun MockInterviewScreenSetupPreview() {
    MockInterviewScreen(
        uiState = InterviewUiState(currentScreen = InterviewScreenState.Setup),
        onNavigateBack = {},
        onTopicSelected = {},
        onLevelSelected = {},
        onStartInterview = {},
        onAnswerChanged = {},
        onSendAnswer = {},
        onRetry = {},
        onNewInterview = {},
        onShareScorecard = {}
    )
}

@Preview(name = "Mock Interview Active - Light", showBackground = true)
@Composable
fun MockInterviewScreenActivePreview() {
    MockInterviewScreen(
        uiState = InterviewUiState(
            currentScreen = InterviewScreenState.Interview,
            messages = listOf(
                InterviewMessage("1", "Explain Jetpack Compose side effects.", false)
            )
        ),
        onNavigateBack = {},
        onTopicSelected = {},
        onLevelSelected = {},
        onStartInterview = {},
        onAnswerChanged = {},
        onSendAnswer = {},
        onRetry = {},
        onNewInterview = {},
        onShareScorecard = {}
    )
}

@Preview(name = "Mock Interview Scorecard - Light", showBackground = true)
@Composable
fun MockInterviewScreenScorecardPreview() {
    MockInterviewScreen(
        uiState = InterviewUiState(
            currentScreen = InterviewScreenState.Scorecard
        ),
        onNavigateBack = {},
        onTopicSelected = {},
        onLevelSelected = {},
        onStartInterview = {},
        onAnswerChanged = {},
        onSendAnswer = {},
        onRetry = {},
        onNewInterview = {},
        onShareScorecard = {}
    )
}
