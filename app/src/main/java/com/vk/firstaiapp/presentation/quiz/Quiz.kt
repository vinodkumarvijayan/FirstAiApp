package com.vk.firstaiapp.presentation.quiz

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import org.json.JSONObject

/**
 * Day 6: Define the JSON Schema using Firebase AI Schema builder.
 * This guarantees Gemini returns the exact shape required by our app.
 */
val quizSchema = Schema.obj(
    mapOf(
        "questions" to Schema.array(
            Schema.obj(
                mapOf(
                    "question" to Schema.string(),
                    "options" to Schema.array(Schema.string()),
                    "answer" to Schema.integer(),
                    "explanation" to Schema.string(),
                    "level" to Schema.enumeration(listOf("easy", "medium", "hard"))
                )
            )
        )
    )
)

/**
 * System instruction for the Quiz Master.
 */
val quizMaster = """
    You write questions for a TV-style quiz game.
    - Write 12 questions on the player's topic, from easy to hard.
    - Each question has exactly 4 options, and only one is correct.
    - "answer" is the position of the correct option: 0, 1, 2 or 3.
    - Use well-known facts only. If you are not sure, pick another question.
    - "explanation" is one short sentence on why the answer is right.
    - If the topic is unsafe or makes no sense, use "General knowledge".
""".trimIndent()

/**
 * Generative Model configured with strict JSON schema output.
 */
val quizModel by lazy {
    Firebase
        .ai(backend = GenerativeBackend.googleAI())
        .generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = content { text(quizMaster) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
            },
            requestOptions = RequestOptions(
                timeoutInMillis = 30_000,
            ),
        )
}

/**
 * Second model used for the "Ask the AI" lifeline (no schema constraint for natural hints).
 */
val hintModel by lazy {
    Firebase
        .ai(backend = GenerativeBackend.googleAI())
        .generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = content { text("You are a helpful quiz game assistant. Give a short, helpful hint for the quiz question without naming or quoting the correct answer.") },
            requestOptions = RequestOptions(
                timeoutInMillis = 30_000,
            ),
        )
}

/**
 * Kotlin data class representing a single Quiz Question.
 */
data class Question(
    val question: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String,
    val level: String,
)

/**
 * Parses raw JSON string into a list of Question objects using org.json.
 */
fun parseQuiz(json: String): List<Question> {
    val list = JSONObject(json).getJSONArray("questions")
    return List(list.length()) { i ->
        val q = list.getJSONObject(i)
        val opts = q.getJSONArray("options")
        Question(
            question = q.getString("question"),
            options = List(opts.length()) { opts.getString(it) },
            answer = q.getInt("answer"),
            explanation = q.getString("explanation"),
            level = q.getString("level"),
        )
    }
}

/**
 * Validates a question against strict sanity rules (Never trust the model!).
 */
fun Question.isValid(): Boolean =
    question.isNotBlank() &&
            options.size == 4 &&
            options.map { it.trim().lowercase() }.distinct().size == 4 &&
            answer in 0..3

/**
 * Shuffles options so the correct answer isn't always in the same position (Position Bias fix).
 */
fun Question.shuffled(): Question {
    val order = options.indices.shuffled()
    return copy(
        options = order.map { options[it] },
        answer = order.indexOf(answer),
    )
}

/**
 * Generates a new game by asking for 12 questions, validating them, dropping bad ones, and taking 10.
 */
suspend fun newGame(topic: String): List<Question>? {
    repeat(2) {
        val json = withRetry {
            quizModel
                .generateContent("Topic: $topic")
                .text.orEmpty()
        }
        val all = runCatching { parseQuiz(json) }
            .getOrDefault(emptyList())
        val good = all.filter { it.isValid() }
        
        // Log validation results to Android Logcat
        android.util.Log.d("QuizMaster", "Valid questions: ${good.size} out of ${all.size} generated")
        
        if (good.size >= 10) {
            return good.take(10).map { it.shuffled() }
        }
    }
    return null
}

/**
 * Prize ladder from ₹1,000 to ₹1 Crore.
 */
val prizes = listOf(
    "₹ 1,000", "₹ 2,000", "₹ 5,000", "₹ 10,000",
    "₹ 20,000", "₹ 50,000", "₹ 1,00,000",
    "₹ 12,50,000", "₹ 50,00,000", "₹ 1 crore",
)

/**
 * 50:50 lifeline: Returns 2 incorrect option indices to hide.
 */
fun Question.fiftyFifty(): Set<Int> =
    (options.indices - answer)
        .shuffled().take(2).toSet()
