package com.vk.firstaiapp.presentation.ondevice

import com.google.mlkit.genai.common.GenAiException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Routing decision made before running any summarizer call. */
sealed interface Route {
    data object OnDevice : Route
    data class Cloud(val why: String) : Route
    data class Blocked(val why: String) : Route
}

/** Rough English token estimate (~4 characters per token). */
fun estimateTokens(text: String) = text.length / 4

/** Chooses on-device Nano, cloud fallback, or blocked state before making a request. */
fun chooseRoute(
    text: String,
    nanoReady: Boolean,
    cloudAllowed: Boolean,
): Route {
    // Gemini Nano rejects articles shorter than 400 characters
    if (text.length < 400) {
        return Route.Blocked("Too short. Paste more text.")
    }
    // Check Nano availability and stay under the 3,500-token safety margin (vs ~4,000 limit)
    val why = when {
        !nanoReady -> "No Gemini Nano on this phone"
        estimateTokens(text) > 3_500 -> "Too long for on-device"
        else -> return Route.OnDevice
    }
    // Respect the user's cloud preference before falling back
    return if (cloudAllowed) Route.Cloud(why)
    else Route.Blocked("$why, and the cloud is off.")
}

/** Stream events emitted while summarizing with on-device Nano or cloud fallback. */
sealed interface Event {
    data class Source(val label: String) : Event
    data class Piece(val text: String) : Event
    data object Reset : Event
}

/** Maps a [GenAiException] to a user-facing fallback reason, or null to avoid falling back. */
fun fallbackReason(e: GenAiException): String? =
    when (e.errorCode) {
        // genai-common 1.0.0-beta1 does not expose BACKGROUND_USE_BLOCKED or
        // PER_APP_BATTERY_USE_QUOTA_EXCEEDED separately; both are grouped under BUSY (9).
        GenAiException.ErrorCode.CANCELLED -> null
        GenAiException.ErrorCode.BUSY -> "Gemini Nano was busy"
        GenAiException.ErrorCode.REQUEST_TOO_LARGE -> "Too long for on-device"
        else -> "On-device error ${e.errorCode}"
    }

/** Starts on-device with Nano; on eligible failure (if allowed), clears partial text and falls back to cloud. */
fun summarizeWithFallback(
    text: String,
    nano: NanoSummarizer,
    cloudAllowed: Boolean,
): Flow<Event> = flow {
    emit(Event.Source("On this phone · Gemini Nano"))
    try {
        nano.summarize(text).collect {
            emit(Event.Piece(it))
        }
    } catch (e: GenAiException) {
        val why = fallbackReason(e)
        if (why == null || !cloudAllowed) throw e
        emit(Event.Reset) // drop the half-written text
        emit(Event.Source("Cloud · $why"))
        summarizeInCloud(text).collect {
            emit(Event.Piece(it))
        }
    }
}
