package com.vk.firstaiapp.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vk.firstaiapp.presentation.quiz.OFFLINE_MESSAGE
import com.vk.firstaiapp.presentation.quiz.isDeviceOnline
import com.vk.firstaiapp.presentation.quiz.toAiError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Parsed scorecard containing individual structured fields extracted from the AI response.
 */
data class ParsedScorecard(
    val rawText: String,
    val score: String = "0/10",
    val numericScore: Int = 0,
    val strongest: String = "N/A",
    val weakest: String = "N/A",
    val studyNext: String = "N/A"
)

/**
 * Parses raw AI evaluation text into structured scorecard fields.
 * If labels are missing, it falls back to showing the raw text as the strongest answer.
 */
fun parseScorecard(text: String): ParsedScorecard {
    if (!text.contains("Score:") && !text.contains("Strongest:") && !text.contains("Weakest:") && !text.contains("Study next:")) {
        return ParsedScorecard(rawText = text, strongest = text)
    }
    val s = text.indexOf("Score:")
    val str = text.indexOf("Strongest:")
    val w = text.indexOf("Weakest:")
    val st = text.indexOf("Study next:")

    val score = if (s != -1) text.substring(s + 6, listOf(str, w, st).filter { it > s }.minOrNull() ?: text.length).trim() else "7/10"
    val strongest = if (str != -1) text.substring(str + 10, listOf(s, w, st).filter { it > str }.minOrNull() ?: text.length).trim() else "N/A"
    val weakest = if (w != -1) text.substring(w + 8, listOf(s, str, st).filter { it > w }.minOrNull() ?: text.length).trim() else "N/A"
    val studyNext = if (st != -1) text.substring(st + 11, listOf(s, str, w).filter { it > st }.minOrNull() ?: text.length).trim() else "N/A"

    val numericScore = score.takeWhile { it.isDigit() }.toIntOrNull() ?: 7

    return ParsedScorecard(
        rawText = text,
        score = "$numericScore/10",
        numericScore = numericScore,
        strongest = strongest,
        weakest = weakest,
        studyNext = studyNext
    )
}

/**
 * UI State for the Mock Interviewer app.
 */
data class InterviewUiState(
    val currentScreen: InterviewScreenState = InterviewScreenState.Setup,
    val selectedTopic: String = "Compose",
    val selectedLevel: String = "Mid",
    val currentQuestionIndex: Int = 0, // 0 to 4 (Questions 1 to 5)
    val totalQuestions: Int = 5,
    val totalTokens: Int = 0,
    val totalCost: Double = 0.0,
    val requestTokenSizes: List<Float> = emptyList(),
    val messages: List<InterviewMessage> = emptyList(),
    val currentAnswerText: String = "",
    val isWaitingForResponse: Boolean = false,
    val error: Error? = null,
    val lastFailedAnswer: String = "",
    val lastFailedPrompt: String? = null,

    // Scorecard dual results for final turn
    val fullMemoryScorecard: ParsedScorecard? = null,
    val fullMemoryInputTokens: Int = 0,
    val last3Scorecard: ParsedScorecard? = null,
    val last3InputTokens: Int = 0
) {
    data class Error(val message: String)

    val errorMessage: String?
        get() = error?.message

    val finalScore: Int
        get() = fullMemoryScorecard?.numericScore ?: 7

    val strongestAnswer: String
        get() = fullMemoryScorecard?.strongest ?: "Demonstrated solid foundational knowledge."

    val weakestAnswer: String
        get() = fullMemoryScorecard?.weakest ?: "Could provide more architectural edge cases."

    val studyNextTopic: String
        get() = fullMemoryScorecard?.studyNext ?: "Continue practicing advanced state management."

    val fullMemoryScore: String
        get() = fullMemoryScorecard?.score ?: "8/10"

    val fullMemoryTokens: String
        get() = "$fullMemoryInputTokens tokens"

    val last3TurnsScore: String
        get() = last3Scorecard?.score ?: "6/10"

    val last3TurnsTokens: String
        get() = "$last3InputTokens tokens"

    val tokenCount: Int
        get() = totalTokens

    val costEstimate: String
        get() = String.format(java.util.Locale.US, "$%.4f", totalCost)
}

/**
 * ViewModel managing the state and AI interactions for the Mock Interviewer app.
 */
class InterviewViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(InterviewUiState())
    val uiState: StateFlow<InterviewUiState> = _uiState.asStateFlow()

    private var interview: Interview? = null

    fun updateTopic(topic: String) {
        _uiState.update { it.copy(selectedTopic = topic) }
    }

    fun updateLevel(level: String) {
        _uiState.update { it.copy(selectedLevel = level) }
    }

    fun updateAnswerText(text: String) {
        _uiState.update { it.copy(currentAnswerText = text) }
    }

    /**
     * Starts a new interview session.
     */
    fun startInterview() {
        val state = _uiState.value
        if (state.isWaitingForResponse) return

        val model = modelFor(state.selectedTopic, state.selectedLevel)
        interview = Interview(model)

        _uiState.update {
            it.copy(
                currentScreen = InterviewScreenState.Interview,
                currentQuestionIndex = 0,
                totalTokens = 0,
                totalCost = 0.0,
                requestTokenSizes = emptyList(),
                messages = emptyList(),
                error = null,
                lastFailedAnswer = "",
                lastFailedPrompt = null,
                fullMemoryScorecard = null,
                last3Scorecard = null
            )
        }

        sendPromptToAi("I'm ready. Ask question 1.")
    }

    /**
     * Submits the user's answer and progresses the interview.
     */
    fun submitAnswer() {
        val state = _uiState.value
        if (state.currentAnswerText.isBlank() || state.isWaitingForResponse) return

        val answer = state.currentAnswerText
        if (!isDeviceOnline()) {
            _uiState.update {
                it.copy(
                    isWaitingForResponse = false,
                    error = InterviewUiState.Error(OFFLINE_MESSAGE),
                    lastFailedAnswer = answer,
                    lastFailedPrompt = null
                )
            }
            return
        }

        val qNum = state.currentQuestionIndex + 1

        val updatedMessages = state.messages + InterviewMessage(
            id = System.currentTimeMillis().toString(),
            text = answer,
            isUser = true
        )

        _uiState.update {
            it.copy(
                messages = updatedMessages,
                currentAnswerText = "",
                isWaitingForResponse = true,
                error = null,
                lastFailedAnswer = answer,
                lastFailedPrompt = null
            )
        }

        if (qNum < 5) {
            val prompt = "Answer $qNum of 5: $answer"
            viewModelScope.launch {
                try {
                    val (reply, usage) = interview!!.ask(prompt, Memory.FULL)
                    interview!!.remember(prompt, reply)

                    _uiState.update { st ->
                        val newTotalTokens = st.totalTokens + usage.totalTokens
                        val newTotalCost = st.totalCost + usage.usd
                        val newSizes = st.requestTokenSizes + minOf(usage.totalTokens.toFloat() / 2000f, 1f)
                        st.copy(
                            currentQuestionIndex = st.currentQuestionIndex + 1,
                            totalTokens = newTotalTokens,
                            totalCost = newTotalCost,
                            requestTokenSizes = newSizes,
                            messages = st.messages + InterviewMessage(
                                id = System.currentTimeMillis().toString(),
                                text = reply,
                                isUser = false
                            ),
                            isWaitingForResponse = false
                        )
                    }
                } catch (e: CancellationException) {
                    _uiState.update { it.copy(isWaitingForResponse = false) }
                    throw e
                } catch (e: Throwable) {
                    _uiState.update {
                        it.copy(
                            isWaitingForResponse = false,
                            error = InterviewUiState.Error(e.toAiError().message),
                            messages = it.messages.dropLast(1),
                            currentAnswerText = it.lastFailedAnswer
                        )
                    }
                }
            }
        } else {
            // Answer 5: Call ask() with FULL and with LAST_3. Remember neither.
            val prompt = "Answer 5 of 5: $answer. Evaluate the interview and provide Score:, Strongest:, Weakest:, Study next:."
            viewModelScope.launch {
                try {
                    val (fullReply, fullUsage) = interview!!.ask(prompt, Memory.FULL)
                    val fullCard = parseScorecard(fullReply)

                    val (last3Reply, last3Usage) = interview!!.ask(prompt, Memory.LAST_3)
                    val last3Card = parseScorecard(last3Reply)

                    val newTotalTokens = state.totalTokens + fullUsage.totalTokens + last3Usage.totalTokens
                    val newTotalCost = state.totalCost + fullUsage.usd + last3Usage.usd
                    val newSizes = state.requestTokenSizes + listOf(
                        minOf(fullUsage.totalTokens.toFloat() / 2000f, 1f),
                        minOf(last3Usage.totalTokens.toFloat() / 2000f, 1f)
                    )

                    _uiState.update { st ->
                        st.copy(
                            currentScreen = InterviewScreenState.Scorecard,
                            totalTokens = newTotalTokens,
                            totalCost = newTotalCost,
                            requestTokenSizes = newSizes,
                            isWaitingForResponse = false,
                            fullMemoryScorecard = fullCard,
                            fullMemoryInputTokens = fullUsage.promptTokens,
                            last3Scorecard = last3Card,
                            last3InputTokens = last3Usage.promptTokens
                        )
                    }
                } catch (e: CancellationException) {
                    _uiState.update { it.copy(isWaitingForResponse = false) }
                    throw e
                } catch (e: Throwable) {
                    _uiState.update {
                        it.copy(
                            isWaitingForResponse = false,
                            error = InterviewUiState.Error(e.toAiError().message),
                            messages = it.messages.dropLast(1),
                            currentAnswerText = it.lastFailedAnswer
                        )
                    }
                }
            }
        }
    }

    fun retryLast() {
        val state = _uiState.value
        if (state.isWaitingForResponse) return

        val failedPrompt = state.lastFailedPrompt
        if (failedPrompt != null) {
            sendPromptToAi(failedPrompt)
        } else {
            if (state.currentAnswerText.isBlank() && state.lastFailedAnswer.isNotBlank()) {
                _uiState.update { it.copy(currentAnswerText = it.lastFailedAnswer) }
            }
            submitAnswer()
        }
    }

    fun resetInterview() {
        _uiState.update { InterviewUiState(currentScreen = InterviewScreenState.Setup) }
    }

    private fun sendPromptToAi(prompt: String) {
        if (!isDeviceOnline()) {
            _uiState.update {
                it.copy(
                    isWaitingForResponse = false,
                    error = InterviewUiState.Error(OFFLINE_MESSAGE),
                    lastFailedPrompt = prompt
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isWaitingForResponse = true,
                error = null,
                lastFailedPrompt = prompt
            )
        }
        viewModelScope.launch {
            try {
                val (reply, usage) = interview!!.ask(prompt, Memory.FULL)
                interview!!.remember(prompt, reply)

                _uiState.update { st ->
                    st.copy(
                        totalTokens = st.totalTokens + usage.totalTokens,
                        totalCost = st.totalCost + usage.usd,
                        requestTokenSizes = st.requestTokenSizes + minOf(usage.totalTokens.toFloat() / 2000f, 1f),
                        messages = st.messages + InterviewMessage(
                            id = System.currentTimeMillis().toString(),
                            text = reply,
                            isUser = false
                        ),
                        isWaitingForResponse = false,
                        lastFailedPrompt = null
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isWaitingForResponse = false) }
                throw e
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        isWaitingForResponse = false,
                        error = InterviewUiState.Error(e.toAiError().message),
                        lastFailedPrompt = prompt
                    )
                }
            }
        }
    }
}
