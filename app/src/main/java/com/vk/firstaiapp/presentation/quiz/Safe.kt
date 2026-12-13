package com.vk.firstaiapp.presentation.quiz

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import com.vk.firstaiapp.MyApp
import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random

const val OFFLINE_MESSAGE = "No internet. Connect and tap Retry."

fun isDeviceOnline(): Boolean {
    val context = MyApp.appContext ?: return true
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return true
    val network = cm.activeNetwork ?: return false
    val capabilities = cm.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

interface AiError {
    val message: String
    val retry: Boolean
}

data class Temporary(override val message: String) : AiError {
    override val retry = true
}

data class Permanent(override val message: String) : AiError {
    override val retry = false
}

private fun Throwable.hasIoCause(): Boolean =
    generateSequence(this) { it.cause }.any { it is IOException }

fun Throwable.toAiError(): AiError = when {
    hasIoCause() -> Temporary(OFFLINE_MESSAGE)
    this is QuotaExceededException -> Temporary("Lots of people here. Trying again…")
    this is ServerException -> Temporary("The AI is busy. Trying again…")
    this is RequestTimeoutException -> Temporary("Taking too long. Check your internet.")
    this is PromptBlockedException -> Permanent("That was blocked. Try other words.")
    this is ResponseStoppedException -> Permanent("The AI stopped early. Try again.")
    this is InvalidAPIKeyException || this is ServiceDisabledException -> Permanent("App isn't set up right. Update it.")
    else -> Permanent("Something went wrong. Tap Retry.")
}

suspend fun <T> withRetry(
    times: Int = 3,
    shouldRetry: () -> Boolean = { true },
    block: suspend () -> T
): T {
    var wait = 1_000L
    repeat(times - 1) {
        try {
            return block()
        } catch (e: Throwable) {
            if (e is CancellationException || !shouldRetry() || !e.toAiError().retry) throw e
            delay(wait + Random.nextLong(250))
            wait *= 2
        }
    }
    return block()
}

val safeModel: GenerativeModel by lazy {
    Firebase
        .ai(backend = GenerativeBackend.googleAI())
        .generativeModel(
            modelName = "gemini-3.5-flash-lite",
            requestOptions = RequestOptions(
                timeoutInMillis = 30_000,
            ),
        )
}