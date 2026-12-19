package com.vk.firstaiapp.presentation.ondevice

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.genai.common.GenAiException
import com.vk.firstaiapp.presentation.quiz.OFFLINE_MESSAGE
import com.vk.firstaiapp.presentation.quiz.isDeviceOnline
import com.vk.firstaiapp.presentation.quiz.toAiError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Setup status of Gemini Nano for the Day 9 offline summariser. */
sealed interface NanoSetupState {
    data object Checking : NanoSetupState
    data class Downloading(val progress: Float) : NanoSetupState
    data object Ready : NanoSetupState
    data object Unavailable : NanoSetupState
}

/** UI state for the Day 9 "Offline summariser" screen. */
data class SummarizerUiState(
    val nanoSetup: NanoSetupState = NanoSetupState.Checking,
    val cloudAllowed: Boolean = true,
    val inputText: String = "",
    val isRunning: Boolean = false,
    val sourceLabel: String? = null,
    val isCloudSource: Boolean = false,
    val summary: String = "",
    val firstWordsMs: Long? = null,
    val totalTimeMs: Long? = null,
    val message: String? = null,
) {
    val charCount: Int get() = inputText.length
    val estimatedTokens: Int get() = estimateTokens(inputText)
    val exceedsOnDeviceLimit: Boolean get() = estimatedTokens > 3_500
}

/** Runs Gemini Nano setup once, routes summaries on-device or to cloud, and handles errors safely. */
class SummarizerViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(SummarizerUiState())
    val uiState: StateFlow<SummarizerUiState> = _uiState.asStateFlow()

    private val nano = NanoSummarizer(application)
    private var summarizeJob: Job? = null

    init {
        prepareNano()
    }

    private fun prepareNano() {
        viewModelScope.launch(Dispatchers.IO) {
            val ready = try {
                nano.ensureReady { progress ->
                    _uiState.update {
                        it.copy(nanoSetup = NanoSetupState.Downloading(progress.coerceIn(0f, 1f)))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                false
            }
            _uiState.update {
                it.copy(nanoSetup = if (ready) NanoSetupState.Ready else NanoSetupState.Unavailable)
            }
        }
    }

    fun updateInput(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun setCloudAllowed(allowed: Boolean) {
        _uiState.update { it.copy(cloudAllowed = allowed) }
    }

    fun summarize() {
        val state = _uiState.value
        if (state.isRunning) return

        val route = chooseRoute(
            text = state.inputText,
            nanoReady = state.nanoSetup == NanoSetupState.Ready,
            cloudAllowed = state.cloudAllowed,
        )

        // Blocked routes explain why without making any AI call
        if (route is Route.Blocked) {
            _uiState.update {
                it.copy(
                    isRunning = false,
                    sourceLabel = null,
                    summary = "",
                    firstWordsMs = null,
                    totalTimeMs = null,
                    message = route.why,
                )
            }
            return
        }

        if (route is Route.Cloud && !isDeviceOnline()) {
            _uiState.update {
                it.copy(
                    isRunning = false,
                    sourceLabel = "Cloud · ${route.why}",
                    isCloudSource = true,
                    summary = "",
                    firstWordsMs = null,
                    totalTimeMs = null,
                    message = OFFLINE_MESSAGE,
                )
            }
            return
        }

        summarizeJob?.cancel()
        _uiState.update {
            it.copy(
                isRunning = true,
                sourceLabel = if (route is Route.Cloud) "Cloud · ${route.why}" else null,
                isCloudSource = route is Route.Cloud,
                summary = "",
                firstWordsMs = null,
                totalTimeMs = null,
                message = null,
            )
        }

        val text = state.inputText
        val cloudAllowed = state.cloudAllowed
        val startMs = SystemClock.elapsedRealtime()

        summarizeJob = viewModelScope.launch {
            try {
                when (route) {
                    Route.OnDevice -> collectWithFallback(text, cloudAllowed, startMs)
                    is Route.Cloud -> collectCloudOnly(text, startMs)
                    is Route.Blocked -> Unit
                }
                val doneMs = SystemClock.elapsedRealtime() - startMs
                _uiState.update { it.copy(isRunning = false, totalTimeMs = doneMs) }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isRunning = false) }
                throw e
            } catch (e: GenAiException) {
                val friendly = when (e.errorCode) {
                    GenAiException.ErrorCode.CANCELLED -> null
                    GenAiException.ErrorCode.REQUEST_TOO_SMALL -> "Too short. Paste more text."
                    GenAiException.ErrorCode.REQUEST_TOO_LARGE -> "Too long for on-device."
                    GenAiException.ErrorCode.NOT_ENOUGH_DISK_SPACE -> "Not enough free storage for Gemini Nano."
                    else -> e.message?.takeIf { it.isNotBlank() } ?: "Couldn't summarise on this device."
                }
                _uiState.update { it.copy(isRunning = false, message = friendly) }
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        message = e.toAiError().message,
                    )
                }
            }
        }
    }

    private suspend fun collectWithFallback(
        text: String,
        cloudAllowed: Boolean,
        startMs: Long,
    ) {
        var firstMs: Long? = null
        summarizeWithFallback(text, nano, cloudAllowed).collect { event ->
            when (event) {
                is Event.Source -> {
                    _uiState.update {
                        it.copy(
                            sourceLabel = event.label,
                            isCloudSource = event.label.startsWith("Cloud"),
                        )
                    }
                }
                Event.Reset -> {
                    // Drop partial on-device output before the cloud reply streams in
                    firstMs = null
                    _uiState.update { it.copy(summary = "", firstWordsMs = null) }
                }
                is Event.Piece -> {
                    if (firstMs == null && event.text.isNotEmpty()) {
                        firstMs = SystemClock.elapsedRealtime() - startMs
                    }
                    _uiState.update {
                        it.copy(
                            summary = it.summary + event.text,
                            firstWordsMs = firstMs,
                        )
                    }
                }
            }
        }
    }

    private suspend fun collectCloudOnly(
        text: String,
        startMs: Long,
    ) {
        var firstMs: Long? = null
        summarizeInCloud(text).collect { piece ->
            if (firstMs == null && piece.isNotEmpty()) {
                firstMs = SystemClock.elapsedRealtime() - startMs
            }
            _uiState.update {
                it.copy(
                    summary = it.summary + piece,
                    firstWordsMs = firstMs,
                )
            }
        }
    }

    fun cancel() {
        summarizeJob?.cancel()
    }

    override fun onCleared() {
        nano.close()
        super.onCleared()
    }
}
