package com.vk.firstaiapp.presentation.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * ViewModel for the AI Crorepati Quiz Show (Day 6: Shortcut 2).
 * Manages game state, AI model generation via newGame(), 50:50 and Ask the AI lifelines,
 * and reporting wrong answers.
 */
class QuizViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    fun updateTopic(topic: String) {
        _uiState.update { it.copy(topic = topic) }
    }

    /**
     * Starts the quiz game by generating 10 validated questions on the given topic.
     */
    fun start(topic: String) {
        if (topic.isBlank() || _uiState.value.isGenerating) return

        if (!isDeviceOnline()) {
            _uiState.update {
                it.copy(
                    isGenerating = false,
                    lastTopic = topic,
                    error = QuizUiState.Error(OFFLINE_MESSAGE)
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isGenerating = true,
                lastTopic = topic,
                error = null
            )
        }

        viewModelScope.launch {
            try {
                val qs = newGame(topic)
                if (!qs.isNullOrEmpty()) {
                    _uiState.update {
                        it.copy(
                            currentScreen = QuizScreenState.Playing,
                            questions = qs,
                            currentQuestionIndex = 0,
                            selectedOptionIndex = null,
                            isAnswerLocked = false,
                            isCorrect = null,
                            wonPrize = "₹ 0",
                            isFiftyFiftyUsed = false,
                            hiddenOptions = emptySet(),
                            isAskAiUsed = false,
                            isAskAiLoading = false,
                            aiHint = null,
                            aiHintError = null,
                            isGenerating = false,
                            error = null,
                            missedQuestion = null,
                            missedExplanation = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            error = QuizUiState.Error("Those questions didn't pass our checks. Try again.")
                        )
                    }
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isGenerating = false) }
                throw e
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        error = QuizUiState.Error(e.toAiError().message)
                    )
                }
            }
        }
    }

    /**
     * Answers the question at the given option index.
     */
    fun answer(index: Int) {
        val state = _uiState.value
        if (state.isAnswerLocked || state.questions.isEmpty()) return

        val currentQ = state.questions[state.currentQuestionIndex]
        val correct = index == currentQ.answer

        _uiState.update {
            it.copy(
                selectedOptionIndex = index,
                isAnswerLocked = true,
                isCorrect = correct
            )
        }
    }

    /**
     * Proceeds to the next step or concludes the game if wrong or won.
     */
    fun nextStep() {
        val state = _uiState.value
        val correct = state.isCorrect == true
        if (!correct) {
            val currentQ = state.questions[state.currentQuestionIndex]
            val lastWon =
                if (state.currentQuestionIndex > 0) prizes[state.currentQuestionIndex - 1] else "₹ 0"
            _uiState.update {
                it.copy(
                    currentScreen = QuizScreenState.Result,
                    wonPrize = lastWon,
                    missedQuestion = currentQ,
                    missedExplanation = currentQ.explanation
                )
            }
            return
        }

        val nextIndex = state.currentQuestionIndex + 1
        val currentPrize = prizes.getOrElse(state.currentQuestionIndex) { "₹ 1 crore" }

        if (nextIndex >= state.questions.size || nextIndex >= prizes.size) {
            _uiState.update {
                it.copy(
                    currentScreen = QuizScreenState.Result,
                    wonPrize = "₹ 1 crore"
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    currentQuestionIndex = nextIndex,
                    selectedOptionIndex = null,
                    isAnswerLocked = false,
                    isCorrect = null,
                    wonPrize = currentPrize,
                    hiddenOptions = emptySet(),
                    aiHint = null,
                    aiHintError = null
                )
            }
        }
    }

    /**
     * 50:50 Lifeline: Hides 2 incorrect options. Once per game.
     */
    fun useFiftyFifty() {
        val state = _uiState.value
        if (state.isFiftyFiftyUsed || state.isAnswerLocked || state.questions.isEmpty()) return
        val currentQ = state.questions[state.currentQuestionIndex]
        val toHide = currentQ.fiftyFifty()
        _uiState.update {
            it.copy(
                isFiftyFiftyUsed = true,
                hiddenOptions = toHide
            )
        }
    }

    /**
     * Ask the AI Lifeline: Asks the hint model for a concise hint. Once per game.
     */
    fun askAi() {
        val state = _uiState.value
        if (state.isAskAiUsed || state.isAskAiLoading || state.isAnswerLocked || state.questions.isEmpty()) return

        if (!isDeviceOnline()) {
            _uiState.update {
                it.copy(
                    isAskAiLoading = false,
                    aiHintError = QuizUiState.Error(OFFLINE_MESSAGE)
                )
            }
            return
        }

        val currentQ = state.questions[state.currentQuestionIndex]
        _uiState.update { it.copy(isAskAiLoading = true, aiHintError = null) }

        viewModelScope.launch {
            try {
                val prompt =
                    "Question: ${currentQ.question}\nOptions: ${currentQ.options.joinToString()}"
                val hint = withRetry {
                    hintModel.generateContent(prompt).text.orEmpty()
                }
                _uiState.update {
                    it.copy(
                        isAskAiUsed = true,
                        isAskAiLoading = false,
                        aiHint = hint,
                        aiHintError = null
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isAskAiLoading = false) }
                throw e
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        isAskAiUsed = false,
                        isAskAiLoading = false,
                        aiHintError = QuizUiState.Error(e.toAiError().message)
                    )
                }
            }
        }
    }

    fun retryLast() {
        val state = _uiState.value
        if (state.currentScreen == QuizScreenState.Playing) {
            askAi()
        } else {
            start(state.lastTopic ?: state.topic)
        }
    }

    /**
     * Report a wrong answer: saves question and topic to in-memory list.
     */
    fun reportWrongAnswer() {
        val state = _uiState.value
        if (state.questions.isEmpty()) return
        val currentQ = state.questions[state.currentQuestionIndex]
        _uiState.update {
            it.copy(reportedQuestions = it.reportedQuestions + currentQ)
        }
    }

    fun reset() {
        _uiState.update { QuizUiState(currentScreen = QuizScreenState.Setup) }
    }
}
