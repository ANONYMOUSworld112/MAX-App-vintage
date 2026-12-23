package com.example.data.repository

import android.util.Base64
import android.util.Log
import com.example.core.common.MaxConstants
import com.example.core.common.TimeFormatters
import com.example.core.datastore.MaxPreferencesRepository
import com.example.domain.models.ValidatedAiNoteResult
import com.example.domain.validation.AiResponseValidator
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File

/**
 * Gemini gateway supporting both the user's custom Gemini API key (configured encrypted in Settings)
 * and built-in Firebase AI Logic (App Check attested).
 */
class AiGatewayRepository(
    private val preferencesRepository: MaxPreferencesRepository? = null,
) {
    private val noteSchema: Schema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise 3 to 7 word title describing the voice note"),
            "tldr" to Schema.string(description = "Summary of at most 2 clear sentences"),
            "keyPoints" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(description = "Key insight or fact from the note"),
                        "timestampMs" to Schema.integer(description = "Approximate start timestamp in milliseconds"),
                    )
                ),
                description = "Up to 7 key points linked to timestamps"
            ),
            "decisions" to Schema.array(
                items = Schema.string(),
                description = "Decisions made or core ideas captured"
            ),
            "openQuestions" to Schema.array(
                items = Schema.string(),
                description = "Unresolved questions mentioned"
            ),
            "tags" to Schema.array(
                items = Schema.string(),
                description = "Up to 3 short lowercase tags"
            ),
            "transcriptSegments" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startMs" to Schema.integer(description = "Segment start time in milliseconds"),
                        "endMs" to Schema.integer(description = "Segment end time in milliseconds"),
                        "text" to Schema.string(description = "Verbatim transcribed speech segment"),
                    )
                ),
                description = "Timestamped transcript segments covering the entire audio"
            ),
            "suggestedActions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "kind" to Schema.enumeration(
                            values = listOf("TASK", "REMINDER", "EVENT"),
                            description = "Action type suggestion"
                        ),
                        "title" to Schema.string(description = "Actionable short description"),
                        "timeExpression" to Schema.string(
                            description = "Spoken time expression like 'tomorrow at 10 AM'",
                            nullable = true
                        ),
                        "isoDueDateTime" to Schema.string(
                            description = "Resolved ISO-8601 local datetime yyyy-MM-dd'T'HH:mm if implied",
                            nullable = true
                        ),
                        "sourceStartMs" to Schema.integer(description = "Clip start ms in the audio"),
                        "sourceEndMs" to Schema.integer(description = "Clip end ms in the audio"),
                    ),
                    optionalProperties = listOf("timeExpression", "isoDueDateTime")
                ),
                description = "Proposed tasks, reminders, or events for user review (never auto-created)"
            ),
        )
    )

    private val sharedSystemInstruction: Content = content {
        text(
            """
            You are MAX's voice-note structuring engine.
            Transcribe spoken audio faithfully (supporting English, Hindi, and Hinglish code-switching naturally)
            and structure the idea into the required JSON schema.
            Rules:
            - Keep tldr to at most 2 concise sentences.
            - Include up to 7 keyPoints with accurate timestampMs inside [0, durationMs].
            - Include up to 3 short lowercase tags.
            - Only list suggestedActions that the speaker genuinely intends to do; never invent tasks.
            - Provide sourceStartMs and sourceEndMs bounding the exact moment the action was mentioned.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = noteSchema
        // maxOutputTokens is shared with internal thinking tokens
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction,
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction,
        )
    }

    suspend fun transcribeAndSummarizeAudio(
        audioPath: String,
        durationMs: Long,
        fallbackTitle: String,
        recordedAtMs: Long,
    ): Result<Pair<ValidatedAiNoteResult, TokenEstimate>> = withContext(Dispatchers.IO) {
        val file = File(audioPath)
        if (!file.exists() || file.length() == 0L) {
            return@withContext Result.failure(IllegalStateException("Recording file is missing."))
        }
        if (file.length() > MaxConstants.MAX_INLINE_AUDIO_BYTES) {
            return@withContext Result.failure(
                IllegalStateException("Audio exceeds the 19 MB inline AI processing limit.")
            )
        }

        val audioBytes = file.readBytes()
        val promptText = "Recorded at: ${TimeFormatters.formatDateTime(recordedAtMs)}. " +
            "Total audio duration: ${durationMs}ms. " +
            "Transcribe and summarize this recording into the structured JSON schema."

        val customCreds = resolveCustomCredentials()
        if (customCreds != null) {
            val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
            return@withContext executeDirectStructured(
                apiKey = customCreds.first,
                modelId = customCreds.second,
                promptText = promptText,
                durationMs = durationMs,
                fallbackTitle = fallbackTitle,
                inlineBase64Audio = base64Audio,
            )
        }

        val promptContent = content {
            text(promptText)
            inlineData(audioBytes, "audio/aac")
        }

        return@withContext executeStructured(promptContent, durationMs, fallbackTitle)
    }

    suspend fun regenerateSummaryFromTranscript(
        transcriptText: String,
        durationMs: Long,
        fallbackTitle: String,
        recordedAtMs: Long,
    ): Result<Pair<ValidatedAiNoteResult, TokenEstimate>> = withContext(Dispatchers.IO) {
        val promptText = "Recorded at: ${TimeFormatters.formatDateTime(recordedAtMs)}. " +
            "Total audio duration: ${durationMs}ms. " +
            "Re-summarize and extract structured key points, decisions, questions, tags, and suggested actions from this transcript:\n\n$transcriptText"

        val customCreds = resolveCustomCredentials()
        if (customCreds != null) {
            return@withContext executeDirectStructured(
                apiKey = customCreds.first,
                modelId = customCreds.second,
                promptText = promptText,
                durationMs = durationMs,
                fallbackTitle = fallbackTitle,
                inlineBase64Audio = null,
            )
        }

        val promptContent = content {
            text(promptText)
        }
        return@withContext executeStructured(promptContent, durationMs, fallbackTitle)
    }

    private suspend fun resolveCustomCredentials(): Pair<String, String>? {
        val prefs = preferencesRepository?.getSnapshot() ?: return null
        if (!prefs.useCustomGeminiApiKey) return null
        val key = prefs.decryptedCustomGeminiApiKey()
        if (key.isBlank()) return null
        return key to prefs.customGeminiModel
    }

    private suspend fun executeDirectStructured(
        apiKey: String,
        modelId: String,
        promptText: String,
        durationMs: Long,
        fallbackTitle: String,
        inlineBase64Audio: String?,
    ): Result<Pair<ValidatedAiNoteResult, TokenEstimate>> {
        val jsonSchemaHint = """
            You are MAX's voice-note structuring engine. Return ONLY raw JSON with keys:
            "title" (3-7 words), "tldr" (<=2 sentences), "keyPoints" ([{"text":"...","timestampMs":0}]),
            "decisions" (string[]), "openQuestions" (string[]), "tags" (up to 3 lowercase strings),
            "transcriptSegments" ([{"startMs":0,"endMs":1000,"text":"..."}]),
            "suggestedActions" ([{"kind":"TASK|REMINDER|EVENT","title":"...","timeExpression":null,"isoDueDateTime":null,"sourceStartMs":0,"sourceEndMs":0}]).
        """.trimIndent()
        return DirectGeminiApiClient.generateStructuredJson(
            rawApiKey = apiKey,
            modelId = modelId,
            systemInstruction = jsonSchemaHint,
            promptText = promptText,
            inlineBase64Audio = inlineBase64Audio,
        ).fold(
            onSuccess = { rawJson ->
                AiResponseValidator.parseAndValidate(rawJson, durationMs, fallbackTitle).map { parsed ->
                    val inputEst = (durationMs / 1_000L * 32L).toInt().coerceAtLeast(100)
                    val outputEst = (rawJson.length / 4).coerceAtLeast(50)
                    parsed to TokenEstimate(inputEst, outputEst)
                }
            },
            onFailure = { Result.failure(it) },
        )
    }

    private suspend fun executeStructured(
        prompt: Content,
        durationMs: Long,
        fallbackTitle: String,
    ): Result<Pair<ValidatedAiNoteResult, TokenEstimate>> {
        return try {
            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            val validated = AiResponseValidator.parseAndValidate(rawJson, durationMs, fallbackTitle)
            validated.map { parsed ->
                val inputEst = (durationMs / 1_000L * 32L).toInt().coerceAtLeast(100)
                val outputEst = (rawJson.length / 4).coerceAtLeast(50)
                parsed to TokenEstimate(inputEst, outputEst)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI processing timed out after failover attempt", e)
            Result.failure(Exception("AI processing timed out. Please retry when your connection is stable."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI processing failed", e)
            Result.failure(e)
        }
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    data class TokenEstimate(val inputTokens: Int, val outputTokens: Int)

    companion object {
        private const val TAG = "AiGatewayRepository"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
        )
    }
}
