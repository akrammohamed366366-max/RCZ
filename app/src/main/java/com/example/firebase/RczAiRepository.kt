package com.example.firebase

import android.util.Log
import com.example.model.Flashcard
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class RczAiRepository {
    private val flashcardDeckSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear study flashcard question in Arabic matching the topic"),
                        "answer" to Schema.string(description = "Concise, accurate flashcard answer in Arabic"),
                    ),
                ),
                description = "5 high-yield educational flashcards for students",
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = flashcardDeckSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
        )
    }

    suspend fun generateFlashcards(
        topicTitle: String,
        subject: String,
        notes: String = "",
        cardCount: Int = 5,
    ): Result<List<Flashcard>> {
        val cleanTitle = topicTitle.trim().ifBlank { subject }
        val cleanSubject = subject.trim().ifBlank { "دراسة عامة" }
        val targetCount = cardCount.coerceIn(3, 15)
        val notesBlock = notes.trim().take(4000).let {
            if (it.isNotEmpty()) "\nملاحظات الطالب المرفقة:\n$it" else ""
        }
        val prompt = """
            أنت معلم خبير تصمم بطاقات استذكار (Flashcards) عالية الجودة لطلاب المرحلة الثانوية والجامعية.
            أنشئ $targetCount بطاقات تعليمية دقيقة ومفيدة باللغة العربية عن الموضوع التالي:
            العنوان: $cleanTitle
            المادة الدراسية: $cleanSubject$notesBlock
            اجعل كل سؤال واضحاً ومباشراً، وكل إجابة مركزة ومفيدة للحفظ والمراجعة السريعة.
        """.trimIndent()

        return try {
            val jsonText = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("لم يُرجع الذكاء الاصطناعي محتوى للبطاقات."))
            }
            val parsed = parseFlashcards(jsonText)
            if (parsed.isEmpty()) {
                Result.failure(IllegalStateException("تعذر استخراج بطاقات صالحة من استجابة الذكاء الاصطناعي."))
            } else {
                Result.success(parsed)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI flashcard generation timed out after fallback attempt", e)
            Result.failure(Exception("انتهت مهلة توليد البطاقات بالذكاء الاصطناعي. حاول مرة أخرى."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI flashcard generation failed", e)
            Result.failure(Exception(e.localizedMessage ?: "فشل توليد البطاقات بالذكاء الاصطناعي."))
        }
    }

    private fun parseFlashcards(rawJson: String): List<Flashcard> {
        val root = JSONObject(rawJson)
        val array = root.getJSONArray("cards")
        val now = System.currentTimeMillis()
        val result = ArrayList<Flashcard>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val question = item.optString("question").trim()
            val answer = item.optString("answer").trim()
            if (question.isNotEmpty() && answer.isNotEmpty()) {
                result.add(
                    Flashcard(
                        id = "ai-${now}-${i + 1}",
                        question = question,
                        answer = answer,
                    ),
                )
            }
        }
        return result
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
        block: suspend (GenerativeModel) -> T,
    ): T {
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

    private companion object {
        const val TAG = "RczAiRepository"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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
    }
}
