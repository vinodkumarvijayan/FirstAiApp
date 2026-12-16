package com.vk.firstaiapp.presentation.safe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.RequestOptions
import com.vk.firstaiapp.BuildConfig
import com.vk.firstaiapp.presentation.quiz.OFFLINE_MESSAGE
import com.vk.firstaiapp.presentation.quiz.isDeviceOnline
import com.vk.firstaiapp.presentation.quiz.safeModel
import com.vk.firstaiapp.presentation.quiz.toAiError
import com.vk.firstaiapp.presentation.quiz.withRetry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UI state for the Day 7 Production-Safe verification screen. */
data class SafeDemoUiState(
    val prompt: String = "Explain exponential backoff in 2 sentences.",
    val useWrongModel: Boolean = false,
    val isLoading: Boolean = false,
    val reply: String? = null,
    val error: Error? = null,
    val lastPrompt: String? = null,
    val requestCount: Int = 0,
    val appCheckMode: String = if (BuildConfig.DEBUG) "Debug Provider (DEBUG build)" else "Play Integrity (RELEASE build)",
) {
    data class Error(
        val message: String,
        val canRetry: Boolean = true,
    )
}

/** ViewModel demonstrating Day 7 safety: offline guard, single-flight lock, 30s timeout, and retry. */
class SafeDemoViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SafeDemoUiState())
    val uiState: StateFlow<SafeDemoUiState> = _uiState.asStateFlow()

    private val wrongModel by lazy {
        Firebase
            .ai(backend = GenerativeBackend.googleAI())
            .generativeModel(
                modelName = "gemini-3.5-flash-lite-wrong-model",
                requestOptions = RequestOptions(timeoutInMillis = 30_000),
            )
    }

    fun updatePrompt(text: String) {
        _uiState.update { it.copy(prompt = text) }
    }

    fun setUseWrongModel(enabled: Boolean) {
        _uiState.update { it.copy(useWrongModel = enabled) }
    }

    fun send(promptOverride: String? = null) {
        val state = _uiState.value
        val promptToSend = (promptOverride ?: state.prompt).trim()
        if (promptToSend.isBlank() || state.isLoading) return

        // Fail fast without calling the model when the device has no active network
        if (!isDeviceOnline()) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = SafeDemoUiState.Error(OFFLINE_MESSAGE, canRetry = true),
                    lastPrompt = promptToSend,
                )
            }
            return
        }

        val activeModel = if (state.useWrongModel) wrongModel else safeModel

        _uiState.update {
            it.copy(
                isLoading = true,
                reply = null,
                error = null,
                lastPrompt = promptToSend,
                requestCount = it.requestCount + 1,
            )
        }

        viewModelScope.launch {
            try {
                val text = withRetry {
                    activeModel.generateContent(promptToSend).text.orEmpty()
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        reply = text,
                        error = null,
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isLoading = false) }
                throw e
            } catch (e: Throwable) {
                val aiError = e.toAiError()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = SafeDemoUiState.Error(
                            message = aiError.message,
                            // Don't offer Retry on blocked prompts
                            canRetry = e !is PromptBlockedException,
                        ),
                    )
                }
            }
        }
    }

    fun retryLast() {
        val state = _uiState.value
        if (state.isLoading) return
        val last = state.lastPrompt ?: return
        send(last)
    }
}
