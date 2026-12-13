package com.vk.firstaiapp.presentation.chat

import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.content
import com.vk.firstaiapp.presentation.quiz.withRetry

/**
 * Sealed interface representing the 3 screens of the Mock Interviewer app.
 */
sealed interface InterviewScreenState {
    object Setup : InterviewScreenState
    object Interview : InterviewScreenState
    object Scorecard : InterviewScreenState
}

/**
 * Represents a single chat message in the interview.
 */
data class InterviewMessage(
    val id: String,
    val text: String,
    val isUser: Boolean
)

/**
 * Memory configuration for multi-turn chat turns.
 */
enum class Memory {
    FULL, LAST_3
}

/**
 * Tracks token usage and estimated cost for AI requests.
 */
data class Usage(
    val promptTokens: Int,
    val candidateTokens: Int,
    val totalTokens: Int,
    val usd: Double
)

/**
 * Extension function to extract token usage and calculate estimated cost from a response.
 */
fun GenerateContentResponse.usage(): Usage {
    val pTokens = usageMetadata?.promptTokenCount ?: 0
    val cTokens = usageMetadata?.candidatesTokenCount ?: 0
    val tTokens = usageMetadata?.totalTokenCount ?: (pTokens + cTokens)
    // Pricing estimation for Flash-Lite (e.g. $0.075 / 1M input, $0.30 / 1M output)
    val usd = (pTokens * 0.075 / 1_000_000.0) + (cTokens * 0.30 / 1_000_000.0)
    return Usage(pTokens, cTokens, tTokens, usd)
}

/**
 * Generates the system instruction persona for the Mock Interviewer.
 */
fun interviewer(topic: String, level: String): String = """
    You are a strict, fair technical mock interviewer specializing in $topic for a $level engineer.
    Conduct a 5-question interview, asking one question at a time.
    When the user says 'I'm ready. Ask question 1.', output only question 1.
    When the user answers, provide concise feedback and ask the next question (up to question 5).
    When the user answers question 5, or when asked to evaluate the interview, you must output your final evaluation strictly using these exact labels:
    Score: [X]/10
    Strongest: [text]
    Weakest: [text]
    Study next: [text]
""".trimIndent()

/**
 * Creates a Gemini generative model configured with the interviewer persona.
 */
fun modelFor(topic: String, level: String): GenerativeModel {
    return Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
        modelName = "gemini-3.5-flash-lite",
        systemInstruction = content { text(interviewer(topic, level)) },
        requestOptions = RequestOptions(timeoutInMillis = 30_000)
    )
}

/**
 * Static metadata for interview setup chips.
 */
object FakeInterviewData {
    val topics = listOf("Compose", "Coroutines", "Architecture", "Performance", "Testing")
    val levels = listOf("Junior", "Mid", "Senior")
}

/**
 * Manages conversation history and AI interaction for the interview.
 */
class Interview(private val model: GenerativeModel) {
    private val _history = mutableListOf<Content>()
    val history: List<Content> get() = _history

    /**
     * Sends a prompt to the model using either full memory or the last 3 turns.
     */
    suspend fun ask(prompt: String, memory: Memory): Pair<String, Usage> {
        val userContent = content(role = "user") { text(prompt) }
        val contentsToSend = mutableListOf<Content>()

        if (memory == Memory.LAST_3) {
            // Last 3 turns = up to last 6 items (3 user + 3 model)
            contentsToSend.addAll(_history.takeLast(6))
        } else {
            contentsToSend.addAll(_history)
        }
        contentsToSend.add(userContent)

        val response = withRetry {
            model.generateContent(contentsToSend)
        }
        val replyText = response.text.orEmpty()
        val usage = response.usage()
        return Pair(replyText, usage)
    }

    /**
     * Records a successful turn into the permanent conversation history.
     */
    fun remember(prompt: String, responseText: String) {
        _history.add(content(role = "user") { text(prompt) })
        _history.add(content(role = "model") { text(responseText) })
    }
}
