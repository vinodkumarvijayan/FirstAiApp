package com.vk.firstaiapp.presentation.quiz

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Represents a single quiz question in the AI Quiz Show.
 * Annotated with @Serializable for type-safe JSON parsing (Android recommended practice).
 */
@Serializable
data class QuizQuestion(
    val level: Int,
    val prize: String,
    val question: String,
    val options: List<String>,
    val correctAnswerIndex: Int,
    val explanation: String
)

/**
 * Represents the complete game structure containing 10 questions.
 */
@Serializable
data class QuizGame(
    val topic: String,
    val questions: List<QuizQuestion>
)

/**
 * Screens/states for the Quiz Show flow.
 */
sealed interface QuizScreenState {
    object Setup : QuizScreenState
    object Generating : QuizScreenState
    object Playing : QuizScreenState
    object Result : QuizScreenState
}

/**
 * UI State for the Quiz Show ViewModel.
 */
data class QuizUiState(
    val currentScreen: QuizScreenState = QuizScreenState.Setup,
    val topic: String = "Android & Kotlin",
    val lastTopic: String? = null,
    val quizGame: QuizGame? = null,
    val questions: List<Question> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isAnswerLocked: Boolean = false,
    val isCorrect: Boolean? = null,
    val wonPrize: String = "₹ 0",
    val isFiftyFiftyUsed: Boolean = false,
    val hiddenOptions: Set<Int> = emptySet(),
    val isAskAiUsed: Boolean = false,
    val isAskAiLoading: Boolean = false,
    val aiHint: String? = null,
    val aiHintError: Error? = null,
    val isGenerating: Boolean = false,
    val failedValidationsCount: Int = 0,
    val error: Error? = null,
    val reportedQuestions: List<Question> = emptyList(),
    val missedQuestion: Question? = null,
    val missedExplanation: String? = null
) {
    data class Error(val message: String)

    val errorMessage: String?
        get() = error?.message
}

// Configure lenient Kotlinx Serialization JSON parser that ignores unknown keys
private val jsonParser = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

/**
 * DAY 6 GOLDEN RULE: Never trust the model's output until code has validated it!
 * This function validates and parses the incoming JSON string using Kotlin Serialization,
 * then enforces our strict game schema rules:
 * - Must be valid JSON matching QuizGame.
 * - Must contain exactly 10 questions.
 * - Each question must have exactly 4 options.
 * - Correct answer index must be between 0 and 3.
 */
fun validateAndParseQuizJson(jsonString: String): Result<QuizGame> {
    return try {
        // Clean up markdown code blocks if the model included them
        val cleanedJson = jsonString
            .replace("```json", "")
            .replace("```", "")
            .trim()

        val game = jsonParser.decodeFromString<QuizGame>(cleanedJson)

        // Validation Rule 1: Must have exactly 10 questions for the game show
        if (game.questions.size != 10) {
            return Result.failure(Exception("Expected 10 questions, but received ${game.questions.size}."))
        }

        // Validation Rule 2 & 3: Check each question's options and correct answer index
        game.questions.forEachIndexed { index, q ->
            if (q.options.size != 4) {
                return Result.failure(Exception("Question ${index + 1} has ${q.options.size} options (Expected 4)."))
            }
            if (q.correctAnswerIndex !in 0..3) {
                return Result.failure(Exception("Question ${index + 1} has an invalid answer index (${q.correctAnswerIndex})."))
            }
        }

        Result.success(game)
    } catch (e: Exception) {
        Result.failure(Exception("JSON Deserialization/Validation Failed: ${e.localizedMessage}"))
    }
}
