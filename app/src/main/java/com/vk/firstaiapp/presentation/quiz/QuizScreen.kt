package com.vk.firstaiapp.presentation.quiz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

// AI Crorepati TV Show Color Palette (Shortcut 1)
object CrorepatiColors {
    val DarkBg = Color(0xFF0B1D3A)
    val CardBg = Color(0xFF13294B)
    val Gold = Color(0xFFF2C14E)
    val CorrectGreen = Color(0xFF2E9E62)
    val WrongRed = Color(0xFFD9534F)
    val TextWhite = Color(0xFFFFFFFF)
    val BorderBlue = Color(0xFF1E3A6E)
}

/**
 * Main container screen for Day 6: AI Crorepati (Structured Output & JSON Schema).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    modifier: Modifier = Modifier,
    viewModel: QuizViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    QuizScreenContent(
        uiState = uiState,
        onTopicChanged = { viewModel.updateTopic(it) },
        onChipClicked = { viewModel.updateTopic(it) },
        onStartClicked = { viewModel.start(uiState.topic) },
        onRetry = { viewModel.retryLast() },
        onOptionSelected = { viewModel.answer(it) },
        onNextClicked = { viewModel.nextStep() },
        onFiftyFifty = { viewModel.useFiftyFifty() },
        onAskAi = { viewModel.askAi() },
        onReport = { viewModel.reportWrongAnswer() },
        onPlayAgain = { viewModel.reset() },
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

/**
 * Stateless overload of QuizScreen for Previews and testing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreenContent(
    uiState: QuizUiState,
    onTopicChanged: (String) -> Unit,
    onChipClicked: (String) -> Unit,
    onStartClicked: () -> Unit,
    onRetry: () -> Unit = {},
    onOptionSelected: (Int) -> Unit,
    onNextClicked: () -> Unit,
    onFiftyFifty: () -> Unit,
    onAskAi: () -> Unit,
    onReport: () -> Unit,
    onPlayAgain: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = CrorepatiColors.DarkBg
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Day 6 - AI Crorepati", color = CrorepatiColors.Gold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CrorepatiColors.Gold)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CrorepatiColors.DarkBg)
                )
            },
            containerColor = CrorepatiColors.DarkBg
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when {
                    uiState.isGenerating -> CrorepatiGeneratingView()
                    uiState.currentScreen == QuizScreenState.Setup -> CrorepatiSetupView(
                        uiState = uiState,
                        onTopicChanged = onTopicChanged,
                        onChipClicked = onChipClicked,
                        onStartClicked = onStartClicked,
                        onRetry = onRetry
                    )
                    uiState.currentScreen == QuizScreenState.Playing -> CrorepatiPlayingView(
                        uiState = uiState,
                        onOptionSelected = onOptionSelected,
                        onNextClicked = onNextClicked,
                        onFiftyFifty = onFiftyFifty,
                        onAskAi = onAskAi,
                        onRetry = onRetry,
                        onReport = onReport
                    )
                    uiState.currentScreen == QuizScreenState.Result -> CrorepatiResultView(
                        uiState = uiState,
                        onPlayAgain = onPlayAgain
                    )
                }
            }
        }
    }
}

/**
 * Screen 1: Topic Selection with Chips and Custom Input (Shortcut 1)
 */
@Composable
fun CrorepatiSetupView(
    uiState: QuizUiState,
    onTopicChanged: (String) -> Unit,
    onChipClicked: (String) -> Unit,
    onStartClicked: () -> Unit,
    onRetry: () -> Unit = onStartClicked
) {
    val presetTopics = listOf("Cricket", "Bollywood", "Space", "Indian history", "Food", "Geography")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "AI Crorepati 💰",
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            color = CrorepatiColors.Gold,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Pick any topic. The AI writes the questions.",
            fontSize = 16.sp,
            color = CrorepatiColors.TextWhite.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Topic Chips
        Text("Popular Topics:", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CrorepatiColors.Gold, modifier = Modifier.align(Alignment.Start))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            presetTopics.chunked(2).forEach { rowTopics ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowTopics.forEach { topic ->
                        val selected = uiState.topic.equals(topic, ignoreCase = true)
                        Button(
                            onClick = { onChipClicked(topic) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) CrorepatiColors.Gold else CrorepatiColors.CardBg
                            ),
                            border = BorderStroke(1.dp, CrorepatiColors.BorderBlue),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(
                                text = topic,
                                color = if (selected) CrorepatiColors.DarkBg else CrorepatiColors.TextWhite,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = uiState.topic,
            onValueChange = onTopicChanged,
            label = { Text("Or type your own topic...", color = Color.LightGray) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CrorepatiColors.Gold,
                unfocusedBorderColor = CrorepatiColors.BorderBlue,
                focusedTextColor = CrorepatiColors.TextWhite,
                unfocusedTextColor = CrorepatiColors.TextWhite
            ),
            modifier = Modifier.fillMaxWidth()
        )

        uiState.error?.let { error ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CrorepatiColors.WrongRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = error.message,
                        color = Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onRetry,
                        enabled = !uiState.isGenerating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = CrorepatiColors.WrongRed
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onStartClicked,
            enabled = uiState.topic.isNotBlank() && !uiState.isGenerating,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CrorepatiColors.Gold),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Start the game", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CrorepatiColors.DarkBg)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Generating View
 */
@Composable
fun CrorepatiGeneratingView() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = CrorepatiColors.Gold, modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Writing your questions...",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = CrorepatiColors.TextWhite
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Enforcing JSON schema & validating with code...",
            fontSize = 15.sp,
            color = CrorepatiColors.Gold.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Screen 2: Question & Quiz Play View (Shortcut 1)
 */
@Composable
fun CrorepatiPlayingView(
    uiState: QuizUiState,
    onOptionSelected: (Int) -> Unit,
    onNextClicked: () -> Unit,
    onFiftyFifty: () -> Unit,
    onAskAi: () -> Unit,
    onRetry: () -> Unit = onAskAi,
    onReport: () -> Unit
) {
    val currentQ = uiState.questions.getOrNull(uiState.currentQuestionIndex) ?: return
    val currentPrize = prizes.getOrElse(uiState.currentQuestionIndex) { "₹ 1 crore" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Prize & Ladder Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Question ${uiState.currentQuestionIndex + 1} of 10",
                fontSize = 15.sp,
                color = CrorepatiColors.TextWhite.copy(alpha = 0.7f)
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = CrorepatiColors.CardBg),
                border = BorderStroke(1.dp, CrorepatiColors.Gold),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = currentPrize,
                    color = CrorepatiColors.Gold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    fontSize = 16.sp
                )
            }
        }

        // Slim 10-step ladder representing question progression from ₹1,000 to ₹1 Crore
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (i in 0 until 10) {
                val isCurrent = i == uiState.currentQuestionIndex
                val isCompleted = i < uiState.currentQuestionIndex
                val barColor = when {
                    isCurrent -> CrorepatiColors.Gold
                    isCompleted -> CrorepatiColors.CorrectGreen
                    else -> CrorepatiColors.BorderBlue
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(barColor)
                )
            }
        }

        // Lifelines Row (50:50 and Ask AI)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onFiftyFifty,
                enabled = !uiState.isFiftyFiftyUsed && !uiState.isAnswerLocked,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (uiState.isFiftyFiftyUsed) Color.Gray else CrorepatiColors.Gold),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (uiState.isFiftyFiftyUsed) "50:50 (Used)" else "50:50", color = if (uiState.isFiftyFiftyUsed) Color.Gray else CrorepatiColors.Gold)
            }
            OutlinedButton(
                onClick = onAskAi,
                enabled = !uiState.isAskAiUsed && !uiState.isAskAiLoading && !uiState.isAnswerLocked,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (uiState.isAskAiUsed || uiState.isAskAiLoading) Color.Gray else CrorepatiColors.Gold),
                modifier = Modifier.weight(1f)
            ) {
                val askLabel = when {
                    uiState.isAskAiLoading -> "Asking AI..."
                    uiState.isAskAiUsed -> "Ask AI (Used)"
                    else -> "Ask the AI"
                }
                Text(askLabel, color = if (uiState.isAskAiUsed || uiState.isAskAiLoading) Color.Gray else CrorepatiColors.Gold)
            }
        }

        // AI Hint Display if requested
        if (uiState.aiHint != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CrorepatiColors.CardBg),
                border = BorderStroke(1.dp, CrorepatiColors.Gold),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("💡 AI Assistant Hint:", fontWeight = FontWeight.Bold, color = CrorepatiColors.Gold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(uiState.aiHint, color = CrorepatiColors.TextWhite, fontSize = 14.sp)
                }
            }
        } else {
            uiState.aiHintError?.let { error ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CrorepatiColors.WrongRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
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
                            color = Color.White,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onRetry,
                            enabled = !uiState.isAskAiLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = CrorepatiColors.WrongRed
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Retry", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Question Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CrorepatiColors.CardBg),
            border = BorderStroke(1.dp, CrorepatiColors.BorderBlue),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = currentQ.question,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = CrorepatiColors.TextWhite,
                modifier = Modifier.padding(20.dp)
            )
        }

        // Options A-D
        currentQ.options.forEachIndexed { index, option ->
            if (uiState.hiddenOptions.contains(index)) {
                return@forEachIndexed
            }

            val isSelected = uiState.selectedOptionIndex == index
            val isLocked = uiState.isAnswerLocked
            val isCorrectOption = index == currentQ.answer

            val cardColor = when {
                isLocked && isCorrectOption -> CrorepatiColors.CorrectGreen
                isLocked && isSelected && !isCorrectOption -> CrorepatiColors.WrongRed
                isSelected -> CrorepatiColors.Gold.copy(alpha = 0.2f)
                else -> CrorepatiColors.CardBg
            }

            val borderColor = when {
                isLocked && isCorrectOption -> CrorepatiColors.CorrectGreen
                isLocked && isSelected && !isCorrectOption -> CrorepatiColors.WrongRed
                isSelected -> CrorepatiColors.Gold
                else -> CrorepatiColors.BorderBlue
            }

            Card(
                onClick = { if (!isLocked) onOptionSelected(index) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor),
                border = BorderStroke(2.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${('A' + index)}.",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = CrorepatiColors.Gold,
                        modifier = Modifier.width(36.dp)
                    )
                    Text(
                        text = option,
                        fontSize = 17.sp,
                        color = CrorepatiColors.TextWhite,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Explanation if locked
        if (uiState.isAnswerLocked) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CrorepatiColors.CardBg),
                border = BorderStroke(1.dp, CrorepatiColors.BorderBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Explanation:", fontWeight = FontWeight.Bold, color = CrorepatiColors.Gold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(currentQ.explanation, color = CrorepatiColors.TextWhite, fontSize = 14.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Action Buttons
        if (!uiState.isAnswerLocked) {
            Button(
                onClick = {
                    uiState.selectedOptionIndex?.let { onOptionSelected(it) }
                },
                enabled = uiState.selectedOptionIndex != null,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrorepatiColors.Gold),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("Lock In Answer", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CrorepatiColors.DarkBg)
            }
        } else {
            val isWrong = uiState.isCorrect == false
            Button(
                onClick = onNextClicked,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isWrong) CrorepatiColors.WrongRed else CrorepatiColors.CorrectGreen
                ),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                val totalQ = uiState.quizGame?.questions?.size ?: 10
                val buttonText = when {
                    isWrong -> "View Result ➔"
                    uiState.currentQuestionIndex + 1 < totalQ -> "Next Question ➔"
                    else -> "Claim ₹ 1 Crore 🏆"
                }
                Text(
                    text = buttonText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // Report wrong answer button
        TextButton(
            onClick = onReport,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Report a wrong answer", color = CrorepatiColors.TextWhite.copy(alpha = 0.5f), fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * Screen 3: Result View (Shortcut 1)
 */
@Composable
fun CrorepatiResultView(
    uiState: QuizUiState,
    onPlayAgain: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("AI Crorepati Results 💰", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = CrorepatiColors.Gold)
        Spacer(modifier = Modifier.height(20.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CrorepatiColors.CardBg),
            border = BorderStroke(2.dp, CrorepatiColors.Gold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("You won", fontSize = 16.sp, color = CrorepatiColors.TextWhite.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = uiState.wonPrize,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    color = CrorepatiColors.Gold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = CrorepatiColors.BorderBlue)
                Spacer(modifier = Modifier.height(16.dp))

                if (uiState.missedQuestion != null) {
                    Text("The one you missed:", fontWeight = FontWeight.Bold, color = CrorepatiColors.WrongRed, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(uiState.missedQuestion.question, color = CrorepatiColors.TextWhite, fontSize = 15.sp, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Right answer: ${uiState.missedQuestion.options[uiState.missedQuestion.answer]}", color = CrorepatiColors.CorrectGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(uiState.missedExplanation ?: "", color = CrorepatiColors.TextWhite.copy(alpha = 0.8f), fontSize = 13.sp, textAlign = TextAlign.Center)
                } else {
                    Text("🎉 Incredible! You claimed the ultimate ₹ 1 Crore prize!", color = CrorepatiColors.CorrectGreen, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onPlayAgain,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CrorepatiColors.Gold),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Play again", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CrorepatiColors.DarkBg)
        }
    }
}

@Preview(name = "Quiz Setup Screen")
@Composable
fun QuizScreenSetupPreview() {
    QuizScreenContent(
        uiState = QuizUiState(currentScreen = QuizScreenState.Setup, topic = "Cricket"),
        onTopicChanged = {},
        onChipClicked = {},
        onStartClicked = {},
        onOptionSelected = {},
        onNextClicked = {},
        onFiftyFifty = {},
        onAskAi = {},
        onReport = {},
        onPlayAgain = {},
        onNavigateBack = {}
    )
}

@Preview(name = "Quiz Playing Screen")
@Composable
fun QuizScreenPlayingPreview() {
    val sampleGame = listOf(
        Question(
            question = "Who captained India to the 2011 Cricket World Cup title?",
            options = listOf("Sourav Ganguly", "MS Dhoni", "Rahul Dravid", "Virat Kohli"),
            answer = 1,
            explanation = "MS Dhoni led India to victory in 2011.",
            level = "easy"
        )
    )
    QuizScreenContent(
        uiState = QuizUiState(
            currentScreen = QuizScreenState.Playing,
            questions = sampleGame,
            currentQuestionIndex = 0,
            selectedOptionIndex = 1
        ),
        onTopicChanged = {},
        onChipClicked = {},
        onStartClicked = {},
        onOptionSelected = {},
        onNextClicked = {},
        onFiftyFifty = {},
        onAskAi = {},
        onReport = {},
        onPlayAgain = {},
        onNavigateBack = {}
    )
}
