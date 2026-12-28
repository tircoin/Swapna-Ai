package com.example.service

import android.util.Log
import com.example.data.DreamAnalysisResult
import com.example.data.DreamMood
import com.example.data.DreamSymbol
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiDreamService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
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

data class GuideChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

/**
 * Firebase AI Logic (Gemini) service for SwapnaAI.
 * Provides structured bilingual dream interpretation and streaming follow-up chat
 * with split-timeout failover from gemini-4-hydrogen (LOW) to gemini-3.5-flash-lite (MINIMAL).
 */
class GeminiDreamService {

    private val dreamReadingSchema = Schema.obj(
        properties = mapOf(
            "traditionalHi" to Schema.string(
                description = "2-3 sentence Swapna Shastra (traditional Indian) interpretation in natural Devanagari Hindi."
            ),
            "traditionalEn" to Schema.string(
                description = "2-3 sentence traditional cultural interpretation in clear, warm English."
            ),
            "psychologicalHi" to Schema.string(
                description = "2-3 sentence modern psychological reflection in natural Devanagari Hindi tailored to the dream mood."
            ),
            "psychologicalEn" to Schema.string(
                description = "2-3 sentence modern psychological reflection in clear English tailored to the dream mood."
            ),
            "guidanceHi" to Schema.string(
                description = "1-2 sentences of grounded, positive daily guidance in Devanagari Hindi."
            ),
            "guidanceEn" to Schema.string(
                description = "1-2 sentences of grounded, positive daily guidance in English."
            ),
            "bonusReflectionHi" to Schema.string(
                description = "2-3 sentences of deeper symbolic reflection and one calming evening practice in Devanagari Hindi."
            ),
            "bonusReflectionEn" to Schema.string(
                description = "2-3 sentences of deeper symbolic reflection and one calming evening practice in English."
            ),
            "sentimentLabelHi" to Schema.string(
                description = "Short 2-word aura label in Hindi, e.g. 'शुभ ऊर्जा' or 'संतुलित संकेत'."
            ),
            "sentimentLabelEn" to Schema.string(
                description = "Short 2-word aura label in English, e.g. 'Auspicious Flow' or 'Mindful Transition'."
            ),
            "sentimentScore" to Schema.integer(
                description = "Integer score from 22 to 96 reflecting overall dream tone and mood."
            )
        )
    )

    private val dreamSystemInstruction = content {
        text(
            "You are SwapnaAI, a thoughtful, culturally respectful dream interpreter fluent in " +
                "Hindi (Devanagari), English, and Hinglish. You blend classical Indian Swapna Shastra " +
                "symbolism with gentle, grounded modern psychology. Never give medical, legal, or " +
                "superstitious fear-mongering advice. Keep every response calm, encouraging, concise, " +
                "and deeply personalized to the exact details of the user's dream."
        )
    }

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = dreamReadingSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = structuredConfig(ThinkingLevel.LOW),
            systemInstruction = dreamSystemInstruction
        )
    }

    private val fallbackStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL),
            systemInstruction = dreamSystemInstruction
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = dreamSystemInstruction
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = dreamSystemInstruction
        )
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
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Streams a structured bilingual dream interpretation from Gemini and parses raw JSON directly.
     */
    suspend fun interpretDream(
        dreamText: String,
        mood: DreamMood,
        matchedSymbols: List<DreamSymbol>
    ): DreamAnalysisResult {
        val symbolContext = if (matchedSymbols.isNotEmpty()) {
            matchedSymbols.joinToString(", ") { "${it.nameEn} (${it.nameHi})" }
        } else {
            "None pre-matched; interpret the imagery directly."
        }

        val prompt = buildString {
            appendLine("Interpret this dream with both Hindi (Devanagari) and English fields.")
            appendLine("Dream: $dreamText")
            appendLine("Dreamer's feeling inside the dream: ${mood.labelEn} (${mood.labelHi})")
            appendLine("Notable motifs detected: $symbolContext")
            appendLine("Ensure all Hindi fields use clear Devanagari script and match the exact dream details.")
        }

        val jsonString = runWithFallback(
            primary = primaryStructuredModel,
            fallback = fallbackStructuredModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty dream interpretation.")
        }

        val json = JSONObject(jsonString)
        val rawScore = json.optInt("sentimentScore", 62)

        return DreamAnalysisResult(
            dreamText = dreamText.trim(),
            mood = mood,
            matchedSymbols = matchedSymbols,
            traditionalHi = json.getString("traditionalHi"),
            traditionalEn = json.getString("traditionalEn"),
            psychologicalHi = json.getString("psychologicalHi"),
            psychologicalEn = json.getString("psychologicalEn"),
            guidanceHi = json.getString("guidanceHi"),
            guidanceEn = json.getString("guidanceEn"),
            bonusReflectionHi = json.getString("bonusReflectionHi"),
            bonusReflectionEn = json.getString("bonusReflectionEn"),
            sentimentLabelEn = json.optString("sentimentLabelEn", "Balanced Reflection"),
            sentimentLabelHi = json.optString("sentimentLabelHi", "संतुलित संकेत"),
            sentimentScore = rawScore.coerceIn(22, 96),
            isAiGenerated = true
        )
    }

    /**
     * Streams a multi-turn follow-up answer grounded in the active dream reading.
     */
    suspend fun streamFollowUp(
        dreamResult: DreamAnalysisResult,
        priorMessages: List<GuideChatMessage>,
        userMessage: String,
        onPartialUpdate: (String) -> Unit
    ): String {
        val seedHistory = buildList<Content> {
            add(
                content("user") {
                    text(
                        "Here is my dream: \"${dreamResult.dreamText}\". " +
                            "I felt ${dreamResult.mood.labelEn} (${dreamResult.mood.labelHi}). " +
                            "Initial traditional meaning: ${dreamResult.traditionalEn}. " +
                            "Initial psychological insight: ${dreamResult.psychologicalEn}. " +
                            "Please answer follow-up questions warmly and concisely in the same " +
                            "language (Hindi, English, or Hinglish) I use."
                    )
                }
            )
            add(
                content("model") {
                    text(
                        "I am holding your dream in mind. Feel free to ask about any symbol, " +
                            "emotion, or grounding step from it."
                    )
                }
            )
            priorMessages.forEach { msg ->
                add(
                    content(if (msg.isUser) "user" else "model") {
                        text(msg.text)
                    }
                )
            }
        }

        val fullReply = runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel
        ) { model ->
            val chat = model.startChat(history = seedHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialUpdate(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (fullReply.isBlank()) {
            throw IllegalStateException("Gemini returned an empty reply.")
        }
        return fullReply
    }
}
