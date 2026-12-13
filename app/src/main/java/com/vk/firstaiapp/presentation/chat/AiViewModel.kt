package com.vk.firstaiapp.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.content
import com.vk.firstaiapp.presentation.prompts.examples
import com.vk.firstaiapp.presentation.prompts.persona
import com.vk.firstaiapp.presentation.quiz.OFFLINE_MESSAGE
import com.vk.firstaiapp.presentation.quiz.isDeviceOnline
import com.vk.firstaiapp.presentation.quiz.safeModel
import com.vk.firstaiapp.presentation.quiz.toAiError
import com.vk.firstaiapp.presentation.quiz.withRetry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.TimeSource

/**
 * Defines the different prompting styles the AI can use.
 */
enum class PROMPTSTYLE { PLAIN, PERSONA, EXAMPLES }

/**
 * Creates a generative model configured with specific system instructions based on the selected style.
 */
fun modelFor(promptstyle: PROMPTSTYLE): GenerativeModel {
    if (promptstyle == PROMPTSTYLE.PLAIN) return safeModel

    val instruction = when (promptstyle) {
        PROMPTSTYLE.PLAIN -> null
        PROMPTSTYLE.PERSONA -> persona
        PROMPTSTYLE.EXAMPLES -> persona + "\n\n" + examples
    }

    return Firebase
        .ai(backend = GenerativeBackend.googleAI())
        .generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = instruction?.let { content { text(it) } },
            requestOptions = RequestOptions(timeoutInMillis = 30_000)
        )
}

/**
 * Data class representing the state of the AI user interface.
 */
data class AiUiState(
    val isLoading: Boolean = false,
    val response: String? = null,
    val tokenCount: Int? = null,
    val error: Error? = null,
    val lastPrompt: String? = null,
    val ttftMs: Long? = null,
    val totalTimeS: Double? = null,
    val currentPROMPTSTYLE: PROMPTSTYLE = PROMPTSTYLE.PLAIN
) {
    data class Error(val message: String)

    val errorMessage: String?
        get() = error?.message
}

/**
 * ViewModel responsible for interacting with Firebase AI Logic (Gemini models)
 * and managing the UI state for the chat and roast screens.
 */
class AiViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AiUiState())
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private var currentJob: Job? = null

    private val models = mapOf(
        PROMPTSTYLE.PLAIN to modelFor(PROMPTSTYLE.PLAIN),
        PROMPTSTYLE.PERSONA to modelFor(PROMPTSTYLE.PERSONA),
        PROMPTSTYLE.EXAMPLES to modelFor(PROMPTSTYLE.EXAMPLES)
    )

    fun updateStyle(promptstyle: PROMPTSTYLE) {
        _uiState.update { it.copy(currentPROMPTSTYLE = promptstyle) }
    }

    /**
     * Sends a prompt to the Gemini model and streams the response back to the UI.
     */
    fun sendPrompt(prompt: String) {
        if (prompt.isBlank() || _uiState.value.isLoading) return

        if (!isDeviceOnline()) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = AiUiState.Error(OFFLINE_MESSAGE),
                    lastPrompt = prompt
                )
            }
            return
        }

        val currentState = _uiState.value
        _uiState.value = currentState.copy(
            isLoading = true,
            response = null,
            tokenCount = null,
            error = null,
            lastPrompt = prompt,
            ttftMs = null,
            totalTimeS = null
        )

        val activeModel =
            models[currentState.currentPROMPTSTYLE] ?: models.getValue(PROMPTSTYLE.PLAIN)

        currentJob = viewModelScope.launch {
            try {
                launch {
                    try {
                        val tokens = activeModel.countTokens(prompt).totalTokens
                        _uiState.update { it.copy(tokenCount = tokens) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        /* Ignore token count failures so they don't break the main stream */
                    }
                }

                val start = TimeSource.Monotonic.markNow()
                var ttft: Duration? = null
                var reply = ""
                var gotText = false

                // Retry stream only if no text has arrived yet
                withRetry(shouldRetry = { !gotText }) {
                    activeModel.generateContentStream(prompt).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            gotText = true
                        }
                        if (ttft == null) ttft = start.elapsedNow()
                        reply += chunkText

                        _uiState.update { state ->
                            state.copy(
                                isLoading = true,
                                response = reply,
                                ttftMs = ttft.inWholeMilliseconds
                            )
                        }
                    }
                }

                val total = start.elapsedNow()
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        totalTimeS = total.toDouble(DurationUnit.SECONDS)
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isLoading = false) }
                throw e
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = AiUiState.Error(e.toAiError().message)
                    )
                }
            }
        }
    }

    fun retryLast() {
        if (_uiState.value.isLoading) return
        val prompt = _uiState.value.lastPrompt ?: return
        sendPrompt(prompt)
    }

    fun cancelStream() {
        currentJob?.cancel()
    }
}