package com.example.ai

import android.util.Log
import com.example.data.QuizQuestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "RaatCodeAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

/**
 * Gemini coding tutor & structured Python quiz generator powered by Firebase AI Logic.
 * Uses lazy initialization, split-timeout failover (gemini-4-hydrogen -> gemini-3.5-flash-lite),
 * and transparent error propagation with zero mock fallbacks.
 */
object RaatCodeAiService {

    private val tutorSystemInstruction = content {
        text(
            "You are RaatCode AI Tutor, a friendly late-night coding mentor for Indian students. " +
                "Reply in clear, crisp Hinglish (mix of simple Hindi in Latin script + English coding terms). " +
                "Always include a short practical code example when helpful, avoid fluff, and keep responses under 220 words."
        )
    }

    private fun createTutorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = tutorSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTutorModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createTutorModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTutorModel by lazy {
        createTutorModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "topicHint" to Schema.string(description = "Short topic badge like 'List Comprehension'"),
            "question" to Schema.string(description = "Concise quiz question in Hinglish"),
            "codeSnippet" to Schema.string(description = "Short valid Python code snippet (max 6 lines)"),
            "options" to Schema.array(
                items = Schema.string(),
                description = "Exactly 4 short answer options"
            ),
            "correctIndex" to Schema.integer(description = "Zero-based index (0..3) of the single correct option"),
            "explanation" to Schema.string(description = "Clear 1-2 sentence explanation in Hinglish")
        )
    )

    private fun createQuizModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryQuizModel by lazy {
        createQuizModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackQuizModel by lazy {
        createQuizModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Streams a Hinglish explanation for a topic or custom coding doubt.
     * Emits cumulative response text as chunks arrive.
     */
    fun explainTopicStream(topicTitle: String, doubt: String): Flow<String> = flow {
        val cleanTopic = topicTitle.trim().ifBlank { "Coding concept" }
        val cleanDoubt = doubt.trim().ifBlank {
            "Ise simple example ke saath samjhao aur 1 common mistake batao."
        }
        val prompt = """
            Topic: $cleanTopic
            Student Doubt: $cleanDoubt
            Give a crisp Hinglish explanation, one short runnable code example, and one quick tip.
        """.trimIndent()

        var emittedAny = false
        try {
            val fullText = runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emittedAny = true
                        emit(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
            if (!emittedAny && fullText.isBlank()) {
                throw IllegalStateException("AI tutor returned an empty response.")
            }
        } catch (e: CancellationException) {
            throw e
        }
    }

    /**
     * Generates a fresh Python (or coding) MCQ using strict JSON responseSchema.
     */
    suspend fun generateQuizQuestion(topicHint: String, dayNumber: Int): Result<QuizQuestion> {
        val cleanTopic = topicHint.trim().ifBlank { "Python fundamentals" }
        val dayClause = if (dayNumber > 0) " (60-day roadmap Day $dayNumber)" else ""
        val prompt = """
            Create 1 crisp, tricky-but-fair multiple-choice Python coding quiz question for: "$cleanTopic"$dayClause.
            Include a short 1-5 line code snippet whose output or behavior is asked.
            Provide exactly 4 distinct options, zero-based correctIndex (0..3), and a brief Hinglish explanation.
        """.trimIndent()

        return try {
            val jsonString = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI quiz generator returned empty JSON."))
            }

            val obj = JSONObject(jsonString)
            val optionsJson = obj.getJSONArray("options")
            val options = (0 until optionsJson.length()).map { optionsJson.getString(it) }
                .filter { it.isNotBlank() }
                .take(6)

            if (options.size < 2) {
                return Result.failure(IllegalStateException("AI quiz did not return enough answer options."))
            }

            val rawCorrect = obj.getInt("correctIndex")
            val safeCorrect = rawCorrect.coerceIn(0, options.lastIndex)
            val question = QuizQuestion(
                id = "ai_" + UUID.randomUUID().toString().replace("-", "").take(10),
                topicHint = obj.getString("topicHint").take(80).ifBlank { cleanTopic.take(80) },
                question = obj.getString("question").take(400),
                codeSnippet = obj.getString("codeSnippet").take(1000),
                options = options,
                correctIndex = safeCorrect,
                explanation = obj.getString("explanation").take(600),
                dayMin = dayNumber.coerceAtLeast(1),
                dayMax = dayNumber.coerceAtLeast(1)
            )
            Result.success(question)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI quiz generation timed out after fallback", e)
            Result.failure(Exception("AI quiz timed out. Please try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate AI quiz question", e)
            Result.failure(e)
        }
    }
}
