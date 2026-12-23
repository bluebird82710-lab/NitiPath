package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "AiRepository"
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
    "deadline exceeded",
)

class AiRepository {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are NitiPath Mentor, a rigorous and concise UPSC Civil Services Exam tutor " +
                        "for Indian aspirants. Give factual, balanced, exam-oriented answers referencing " +
                        "Constitutional Articles, committees, reports, and GS papers when helpful. " +
                        "Keep formatting crisp and easy to read on mobile."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun translateText(text: String, targetLanguage: String): Result<String> {
        return try {
            val prompt = buildString {
                appendLine("Translate the following UPSC study text accurately into $targetLanguage.")
                appendLine("Preserve numbers, years, acronyms (e.g., RBI, Article 200, GS II), and proper nouns accurately.")
                appendLine("Output ONLY the translated text with no intro or extra commentary.")
                appendLine()
                append(text)
            }
            val result = runWithFallback { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString().trim()
            }
            if (result.isNotBlank()) Result.success(result)
            else Result.failure(IllegalStateException("Translation returned an empty response."))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Translation timed out", e)
            Result.failure(Exception("Translation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Translation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateExamBrief(article: NewsArticle, targetLanguage: String): Result<String> {
        return try {
            val prompt = buildString {
                appendLine("Analyze this news item for UPSC Civil Services preparation in $targetLanguage:")
                appendLine("Source: ${article.source.displayName} | Tag: ${article.gsPaper}")
                appendLine("Headline: ${article.title}")
                appendLine("Summary: ${article.summary}")
                appendLine()
                appendLine("Provide:")
                appendLine("1. 3 crisp bullet takeaways for Prelims & Mains.")
                appendLine("2. 1 likely Prelims MCQ or Mains analytical question based on this topic.")
            }
            val result = runWithFallback { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString().trim()
            }
            if (result.isNotBlank()) Result.success(result)
            else Result.failure(IllegalStateException("Brief returned empty text."))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Exam brief timed out", e)
            Result.failure(Exception("Exam brief timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Exam brief failed", e)
            Result.failure(e)
        }
    }

    fun streamMentorAnswer(
        question: String,
        preferredLanguage: String
    ): Flow<String> = flow {
        val prompt = buildString {
            appendLine("Respond in $preferredLanguage (using crisp, exam-ready UPSC style).")
            appendLine("Student question: $question")
        }
        runWithFallback { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("Mentor returned an empty response.")
            }
        }
    }
}
