package com.vk.firstaiapp.presentation.ondevice

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.mlkit.genai.common.DownloadCallback
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.summarization.Summarization
import com.google.mlkit.genai.summarization.SummarizationRequest
import com.google.mlkit.genai.summarization.SummarizerOptions
import com.google.mlkit.genai.summarization.SummarizerOptions.InputType
import com.google.mlkit.genai.summarization.SummarizerOptions.Language
import com.google.mlkit.genai.summarization.SummarizerOptions.OutputType
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.guava.await

/** Runs the ML Kit GenAI Gemini Nano summarizer lifecycle (steps 1–3 here). */
class NanoSummarizer(context: Context) {
    private val client = Summarization.getClient(
        SummarizerOptions.builder(context)
            .setInputType(InputType.ARTICLE)
            .setOutputType(OutputType.THREE_BULLETS)
            .setLanguage(Language.ENGLISH)
            .build()
    )

    /** Returns true when Nano is ready to infer; false if this phone cannot run it. */
    suspend fun ensureReady(
        onProgress: (Float) -> Unit,
    ): Boolean {
        when (client.checkFeatureStatus().await()) {
            FeatureStatus.AVAILABLE -> Unit
            FeatureStatus.DOWNLOADABLE,
            FeatureStatus.DOWNLOADING -> download(onProgress)
            else -> return false
        }
        client.prepareInferenceEngine().await()
        return true
    }

    /** Downloads missing Nano feature files and reports progress as a 0..1 fraction. */
    private suspend fun download(
        onProgress: (Float) -> Unit,
    ) {
        var total = 0L
        client.downloadFeature(object : DownloadCallback {
            override fun onDownloadStarted(bytesToDownload: Long) {
                total = bytesToDownload
            }

            override fun onDownloadProgress(
                totalBytesDownloaded: Long,
            ) {
                if (total > 0) {
                    onProgress(totalBytesDownloaded.toFloat() / total)
                }
            }

            override fun onDownloadCompleted() = onProgress(1f)

            // The await() below throws the error for us.
            override fun onDownloadFailed(e: GenAiException) = Unit
        }).await()
    }

    /** Streams summary pieces as a Flow and cancels inference if collection stops. */
    fun summarize(text: String): Flow<String> = callbackFlow {
        val request = SummarizationRequest.builder(text).build()
        val future = client.runInference(request) { piece ->
            trySend(piece)
        }
        future.addListener({
            try {
                future.get()
                close()
            } catch (e: Exception) {
                // Unwrap ExecutionException so callers receive the real GenAiException
                close(e.cause ?: e)
            }
        }, Runnable::run)
        awaitClose { future.cancel(true) }
    }

    /** Releases the underlying ML Kit summarizer client. */
    fun close() = client.close()
}

private val cloudModel =
    Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel("gemini-3.5-flash-lite")

/** Streams up to three '* ' bullets from Firebase AI Logic using only facts from [text]. */
fun summarizeInCloud(text: String): Flow<String> =
    cloudModel.generateContentStream(
        "Summarise this in up to three short bullets. " +
            "Start each bullet with \"* \". " +
            "Use only facts from the text.\n\n" + text
    ).map { it.text.orEmpty() }
