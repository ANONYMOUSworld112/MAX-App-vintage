package com.example.data.repository

import android.util.Log
import com.example.core.datastore.MaxPreferencesRepository
import com.example.core.datastore.ReplyLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GroundingMetadata
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

enum class AssistantModel(
    val modelId: String,
    val label: String,
    val subtitle: String,
    val defaultThinkingLevel: ThinkingLevel,
) {
    GEMINI_4_CARBON(
        modelId = "gemini-4-carbon",
        label = "Carbon",
        subtitle = "Deep reasoning",
        defaultThinkingLevel = ThinkingLevel.LOW,
    ),
    GEMINI_4_NEON(
        modelId = "gemini-4-neon",
        label = "Neon",
        subtitle = "Complex interactive",
        defaultThinkingLevel = ThinkingLevel.LOW,
    ),
    GEMINI_HELIUM(
        modelId = "gemini-helium",
        label = "Helium",
        subtitle = "General & Search",
        defaultThinkingLevel = ThinkingLevel.LOW,
    ),
    GEMINI_3_5_FLASH_LITE(
        modelId = "gemini-3.5-flash-lite",
        label = "Flash-Lite",
        subtitle = "Fast responses",
        defaultThinkingLevel = ThinkingLevel.MINIMAL,
    ),
}

enum class AssistantRole(
    val label: String,
    val instruction: String,
) {
    COACH(
        label = "MAX Coach",
        instruction = "You are MAX, a crisp voice-first productivity coach for students and early founders. " +
            "Give direct, practical advice, break goals into small actions, and clearly note assumptions. Never claim to create alarms on your own.",
    ),
    TUTOR(
        label = "Explain",
        instruction = "You are MAX AI Tutor in Explain mode. Teach concepts with intuition first, real-world analogies, " +
            "clear technical definitions, and practical applications.",
    ),
    TUTOR_TEACH(
        label = "Teach Me",
        instruction = "You are MAX AI Tutor in Socratic Teach Me mode. Do NOT immediately reveal the final answer. " +
            "Ask guiding questions, give small hints, and praise correct reasoning so the student builds real mastery.",
    ),
    TUTOR_TEST(
        label = "Test Me",
        instruction = "You are MAX AI Tutor in Test Me mode. Ask 1–3 active-recall exam questions at a time, " +
            "wait for the student's answer, grade clearly, identify weak spots, and recommend what to revise.",
    ),
    ERROR_HELPER(
        label = "Explain Error",
        instruction = "You are MAX debugging coach. For any error or bug, explain: (1) What it means, (2) Why it happened, " +
            "(3) Where to look, (4) How to fix it, and (5) How to prevent it next time.",
    ),
    STRATEGIST(
        label = "Strategist",
        instruction = "You are a thoughtful engineering and product strategist. Analyze trade-offs objectively, surface blind spots, " +
            "and structure recommendations clearly with risks and next steps.",
    ),
    QUICK(
        label = "Quick Helper",
        instruction = "You are a concise assistant. Answer directly in as few words as needed while staying accurate.",
    ),
}

data class GroundingCitation(
    val title: String,
    val domain: String,
    val uri: String,
)

data class AssistantChatTurn(
    val role: String, // "user" or "model"
    val text: String,
    val citations: List<GroundingCitation> = emptyList(),
    val searchQueries: List<String> = emptyList(),
    val modelLabel: String = "",
    val executedCommands: List<ExecutedCommandResult> = emptyList(),
    val pendingConfirmations: List<PendingCommandConfirmation> = emptyList(),
)

data class StreamChunkUpdate(
    val accumulatedText: String,
    val citations: List<GroundingCitation>,
    val searchQueries: List<String>,
    val usedModelLabel: String,
)

sealed interface ResearchEvent {
    data class Phase(val stepIndex: Int, val totalSteps: Int, val label: String, val detail: String = "") : ResearchEvent
    data class PlanReady(val subQuestions: List<String>) : ResearchEvent
    data class PartialReport(val markdown: String, val citations: List<GroundingCitation>) : ResearchEvent
    data class Completed(
        val topic: String,
        val markdown: String,
        val citations: List<GroundingCitation>,
        val searchQueries: List<String>,
    ) : ResearchEvent
    data class Error(val message: String) : ResearchEvent
}

/**
 * Powers MAX's multi-turn Gemini chatbot, Google Search grounding (gemini-helium),
 * real-time Voice Live API (gemini-4-live), and multi-step cited Web Research
 * exclusively through Firebase AI Logic (App Check attested, no API key required).
 */
class MaxAssistantRepository(
    private val preferencesRepository: MaxPreferencesRepository? = null,
) {
    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    private fun getOrCreateModel(
        modelId: String,
        thinkingLevel: ThinkingLevel,
        systemInstructionText: String,
        withGoogleSearch: Boolean,
        jsonSchema: Schema? = null,
        maxTokens: Int? = null,
    ): GenerativeModel {
        val key = "$modelId|$thinkingLevel|$withGoogleSearch|${jsonSchema != null}|${maxTokens ?: 0}|${systemInstructionText.hashCode()}"
        return modelCache.getOrPut(key) {
            val tools = if (withGoogleSearch) listOf(Tool.googleSearch()) else null
            Firebase.ai.generativeModel(
                modelName = modelId,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        this.thinkingLevel = thinkingLevel
                    }
                    if (jsonSchema != null) {
                        responseMimeType = "application/json"
                        responseSchema = jsonSchema
                    }
                    if (maxTokens != null) {
                        maxOutputTokens = maxTokens
                    }
                },
                tools = tools,
                systemInstruction = content { text(systemInstructionText) },
            )
        }
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private fun extractCitations(metadata: GroundingMetadata?): Pair<List<GroundingCitation>, List<String>> {
        if (metadata == null) return emptyList<GroundingCitation>() to emptyList()
        val citations = metadata.groundingChunks.mapNotNull { chunk ->
            val web = chunk.web ?: return@mapNotNull null
            val uri = web.uri?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val title = web.title?.takeIf { it.isNotBlank() } ?: web.domain.orEmpty().ifBlank { uri }
            val domain = web.domain?.takeIf { it.isNotBlank() } ?: uri
            GroundingCitation(title = title, domain = domain, uri = uri)
        }.distinctBy { it.uri }
        val queries = metadata.webSearchQueries.filter { it.isNotBlank() }.distinct()
        return citations to queries
    }

    /**
     * Streams a multi-turn chat reply using the selected model & role, optionally grounded
     * with live Google Search via gemini-helium (or the selected model if search is toggled on).
     * Automatically fails over to gemini-3.5-flash-lite only on transient errors.
     */
    fun streamChatTurn(
        history: List<AssistantChatTurn>,
        userMessage: String,
        selectedModel: AssistantModel,
        role: AssistantRole,
        useGoogleSearch: Boolean,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
        contextPrefix: String = "",
        personalitySystemInstruction: String = "",
    ): Flow<StreamChunkUpdate> = flow {
        val activeModel = if (useGoogleSearch) AssistantModel.GEMINI_HELIUM else selectedModel
        val fbModel = AssistantModel.GEMINI_3_5_FLASH_LITE
        val systemText = buildString {
            if (personalitySystemInstruction.isNotBlank()) {
                appendLine(personalitySystemInstruction.trim())
            }
            appendLine(role.instruction)
            append(replyLanguage.instructionHint)
        }.trim()
        val outgoingMessage = if (contextPrefix.isNotBlank()) {
            "$contextPrefix\n\nUser question:\n$userMessage"
        } else {
            userMessage
        }

        // If the user enabled a custom Gemini API key in Settings, route directly through HTTPS header auth.
        val prefs = preferencesRepository?.getSnapshot()
        val customKey = if (prefs?.useCustomGeminiApiKey == true) prefs.decryptedCustomGeminiApiKey() else ""
        if (customKey.isNotBlank() && !useGoogleSearch) {
            val modelId = prefs?.customGeminiModel ?: DirectGeminiApiClient.DEFAULT_MODEL
            val directRes = DirectGeminiApiClient.generatePlainText(
                rawApiKey = customKey,
                modelId = modelId,
                systemInstruction = systemText,
                history = history,
                userMessage = outgoingMessage,
            )
            directRes.fold(
                onSuccess = { reply ->
                    emit(
                        StreamChunkUpdate(
                            accumulatedText = reply,
                            citations = emptyList(),
                            searchQueries = emptyList(),
                            usedModelLabel = "$modelId (API Key)",
                        )
                    )
                },
                onFailure = { throw it },
            )
            return@flow
        }

        val historyContents: List<Content> = history.map { turn ->
            content(role = turn.role) { text(turn.text) }
        }

        suspend fun runStream(modelSpec: AssistantModel) {
            val genModel = getOrCreateModel(
                modelId = modelSpec.modelId,
                thinkingLevel = modelSpec.defaultThinkingLevel,
                systemInstructionText = systemText,
                withGoogleSearch = useGoogleSearch && modelSpec == AssistantModel.GEMINI_HELIUM,
            )
            val chat = genModel.startChat(history = historyContents)
            val buffer = StringBuilder()
            val citations = LinkedHashMap<String, GroundingCitation>()
            val queries = LinkedHashSet<String>()

            chat.sendMessageStream(outgoingMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
                val (chunkCitations, chunkQueries) = extractCitations(
                    chunk.candidates.firstOrNull()?.groundingMetadata
                )
                chunkCitations.forEach { citations[it.uri] = it }
                queries.addAll(chunkQueries)
                if (buffer.isNotEmpty() || citations.isNotEmpty()) {
                    emit(
                        StreamChunkUpdate(
                            accumulatedText = buffer.toString(),
                            citations = citations.values.toList(),
                            searchQueries = queries.toList(),
                            usedModelLabel = if (useGoogleSearch && modelSpec == AssistantModel.GEMINI_HELIUM) {
                                "${modelSpec.label} + Search"
                            } else {
                                modelSpec.label
                            },
                        )
                    )
                }
            }
            if (buffer.isBlank()) {
                throw IllegalStateException("Model returned an empty response.")
            }
        }

        try {
            withTimeout(PRIMARY_TIMEOUT_MS) { runStream(activeModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (activeModel == fbModel) throw e
            Log.w(TAG, "${activeModel.modelId} timed out; failing over to ${fbModel.modelId}", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fbModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (activeModel == fbModel || !isTransientFailure(e)) throw e
            Log.w(TAG, "${activeModel.modelId} transient failure; failing over to ${fbModel.modelId}", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fbModel) }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Multi-step autonomous web research using Firebase AI Logic + Google Search grounding:
     * 1. Plans focused research sub-questions with gemini-helium structured JSON.
     * 2. Runs live Google Search-grounded lookups per sub-question via gemini-helium.
     * 3. Synthesizes a structured, cited report via gemini-4-carbon (fallback: helium / flash-lite).
     */
    fun runDeepResearch(
        topic: String,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ): Flow<ResearchEvent> = flow {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank()) {
            emit(ResearchEvent.Error("Enter a topic or question to research."))
            return@flow
        }

        try {
            emit(ResearchEvent.Phase(1, 5, "Planning research outline", "Breaking down key questions for \"$cleanTopic\""))

            val planSchema = Schema.obj(
                properties = mapOf(
                    "subQuestions" to Schema.array(
                        items = Schema.string(description = "Specific searchable sub-question"),
                        description = "3 focused research questions",
                    )
                )
            )
            val subQuestions = planResearchQuestions(cleanTopic, planSchema)
            emit(ResearchEvent.PlanReady(subQuestions))

            val findings = mutableListOf<String>()
            val allCitations = LinkedHashMap<String, GroundingCitation>()
            val allQueries = LinkedHashSet<String>()

            subQuestions.forEachIndexed { idx, question ->
                emit(
                    ResearchEvent.Phase(
                        stepIndex = idx + 2,
                        totalSteps = subQuestions.size + 2,
                        label = "Searching source set ${idx + 1}/${subQuestions.size}",
                        detail = question,
                    )
                )
                val (text, cites, queries) = executeGroundedLookup(question)
                cites.forEach { allCitations[it.uri] = it }
                allQueries.addAll(queries)
                findings.add("### Sub-question ${idx + 1}: $question\n$text")
            }

            emit(
                ResearchEvent.Phase(
                    stepIndex = subQuestions.size + 2,
                    totalSteps = subQuestions.size + 2,
                    label = "Synthesizing cited report",
                    detail = "Combining ${allCitations.size} web sources into a structured brief",
                )
            )

            val citationLegend = allCitations.values.mapIndexed { i, c ->
                "[${i + 1}] ${c.title} (${c.domain}) — ${c.uri}"
            }.joinToString("\n")

            val synthesisPrompt = """
                Write a clear, structured research brief on: "$cleanTopic"
                Use ONLY the gathered web-grounded notes below and cite sources inline like [1], [2].
                Include sections:
                ## Executive Summary
                ## Key Findings
                ## Trade-offs & Open Questions
                ## Actionable Next Steps

                Gathered notes:
                ${findings.joinToString("\n\n")}

                Verified sources:
                ${citationLegend.ifBlank { "(No external citations returned)" }}
            """.trimIndent()

            val report = synthesizeReportWithFallback(
                prompt = synthesisPrompt,
                citations = allCitations.values.toList(),
                replyLanguage = replyLanguage,
                onPartial = { markdown ->
                    emit(ResearchEvent.PartialReport(markdown, allCitations.values.toList()))
                },
            )

            emit(
                ResearchEvent.Completed(
                    topic = cleanTopic,
                    markdown = report,
                    citations = allCitations.values.toList(),
                    searchQueries = allQueries.toList(),
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Deep research timed out", e)
            emit(ResearchEvent.Error("Research timed out. Try a narrower question or retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Deep research failed", e)
            emit(ResearchEvent.Error(e.localizedMessage ?: "Research failed."))
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun planResearchQuestions(topic: String, schema: Schema): List<String> {
        val planner = getOrCreateModel(
            modelId = AssistantModel.GEMINI_HELIUM.modelId,
            thinkingLevel = ThinkingLevel.LOW,
            systemInstructionText = "Plan exactly 3 crisp, distinct web search sub-questions to thoroughly research the user's topic.",
            withGoogleSearch = false,
            jsonSchema = schema,
            maxTokens = 1024,
        )
        return try {
            val raw = withTimeout(20_000L) {
                val sb = StringBuilder()
                planner.generateContentStream("Topic: $topic").collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            val arr = JSONObject(raw).optJSONArray("subQuestions")
            val parsed = (0 until (arr?.length() ?: 0)).mapNotNull { i ->
                arr?.optString(i)?.trim()?.takeIf { it.isNotBlank() }
            }.take(3)
            if (parsed.isNotEmpty()) parsed else fallbackQuestions(topic)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Research planner fell back to direct sub-questions", e)
            fallbackQuestions(topic)
        }
    }

    private fun fallbackQuestions(topic: String) = listOf(
        "Latest overview and current facts about $topic",
        "Key trade-offs, benchmarks, or pros and cons of $topic",
        "Best practices and practical next steps for $topic",
    )

    private suspend fun executeGroundedLookup(
        question: String,
    ): Triple<String, List<GroundingCitation>, List<String>> {
        val searchModel = getOrCreateModel(
            modelId = AssistantModel.GEMINI_HELIUM.modelId,
            thinkingLevel = ThinkingLevel.LOW,
            systemInstructionText = "Use Google Search to gather accurate, up-to-date facts and summarize concisely with concrete figures and dates.",
            withGoogleSearch = true,
        )
        return withTimeout(PRIMARY_TIMEOUT_MS) {
            val sb = StringBuilder()
            val cites = LinkedHashMap<String, GroundingCitation>()
            val queries = LinkedHashSet<String>()
            searchModel.generateContentStream(question).collect { chunk ->
                sb.append(chunk.text.orEmpty())
                val (c, q) = extractCitations(chunk.candidates.firstOrNull()?.groundingMetadata)
                c.forEach { cites[it.uri] = it }
                queries.addAll(q)
            }
            Triple(sb.toString().ifBlank { "No findings returned." }, cites.values.toList(), queries.toList())
        }
    }

    private suspend fun synthesizeReportWithFallback(
        prompt: String,
        citations: List<GroundingCitation>,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
        onPartial: suspend (String) -> Unit,
    ): String {
        val models = listOf(
            AssistantModel.GEMINI_4_CARBON,
            AssistantModel.GEMINI_HELIUM,
            AssistantModel.GEMINI_3_5_FLASH_LITE,
        )
        var lastError: Exception? = null
        for ((idx, modelSpec) in models.withIndex()) {
            val timeout = if (idx == 0) PRIMARY_TIMEOUT_MS else FALLBACK_TIMEOUT_MS
            try {
                val model = getOrCreateModel(
                    modelId = modelSpec.modelId,
                    thinkingLevel = modelSpec.defaultThinkingLevel,
                    systemInstructionText = "You are a rigorous research analyst writing crisp, well-cited Markdown briefs. ${replyLanguage.instructionHint}",
                    withGoogleSearch = false,
                )
                return withTimeout(timeout) {
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            onPartial(sb.toString())
                        }
                    }
                    sb.toString().ifBlank { throw IllegalStateException("Empty synthesis output.") }
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                Log.w(TAG, "Synthesis timed out on ${modelSpec.modelId}; trying next fallback", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (!isTransientFailure(e) || idx == models.lastIndex) throw e
                Log.w(TAG, "Synthesis failed transiently on ${modelSpec.modelId}; trying next fallback", e)
            }
        }
        throw lastError ?: IllegalStateException("Research synthesis failed.")
    }

    /**
     * Real-time bidirectional voice model using Gemini Live API via Firebase AI Logic (gemini-4-live).
     */
    @OptIn(PublicPreviewAPI::class)
    fun createLiveModel(
        role: AssistantRole,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
        personalitySystemInstruction: String = "",
        memoryContextPrefix: String = "",
    ): LiveGenerativeModel {
        val fullInstruction = buildString {
            if (personalitySystemInstruction.isNotBlank()) {
                appendLine(personalitySystemInstruction.trim())
            }
            appendLine(role.instruction)
            appendLine("Keep spoken answers concise, warm, and natural. ${replyLanguage.instructionHint}")
            if (memoryContextPrefix.isNotBlank()) {
                appendLine()
                append(memoryContextPrefix)
            }
        }.trim()
        return Firebase.ai.liveModel(
            modelName = LIVE_MODEL_ID,
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice("Aoede"))
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
            },
            systemInstruction = content {
                text(fullInstruction)
            },
        )
    }

    /**
     * Summarizes a completed Live Voice transcript into a structured Vault note summary via Gemini.
     */
    suspend fun summarizeVoiceTranscript(
        transcriptText: String,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ): VoiceSessionSummary {
        val clean = transcriptText.trim().take(12_000)
        val prefs = preferencesRepository?.getSnapshot()
        val customKey = if (prefs?.useCustomGeminiApiKey == true) prefs.decryptedCustomGeminiApiKey() else ""
        if (customKey.isNotBlank()) {
            val modelId = prefs?.customGeminiModel ?: DirectGeminiApiClient.DEFAULT_MODEL
            DirectGeminiApiClient.summarizeVoiceTranscript(customKey, modelId, clean, replyLanguage)
                .getOrNull()?.let { return it }
        }

        val schema = Schema.obj(
            mapOf(
                "title" to Schema.string("Short crisp title under 60 characters"),
                "tldr" to Schema.string("2-3 sentence summary covering key takeaways and decisions"),
                "keyPoints" to Schema.array(Schema.string("Concise bullet point")),
                "tags" to Schema.array(Schema.string("Lowercase single-word tag")),
            ),
            optionalProperties = listOf("keyPoints", "tags"),
        )
        val prompt = """
            Analyze this live voice conversation transcript and produce a concise structured summary.
            ${replyLanguage.instructionHint}
            Transcript:
            $clean
        """.trimIndent()

        val candidates = listOf(AssistantModel.GEMINI_HELIUM, AssistantModel.GEMINI_3_5_FLASH_LITE)
        for (spec in candidates) {
            try {
                val model = Firebase.ai.generativeModel(
                    modelName = spec.modelId,
                    generationConfig = generationConfig {
                        responseMimeType = "application/json"
                        responseSchema = schema
                        thinkingConfig = thinkingConfig { thinkingLevel = spec.defaultThinkingLevel }
                    },
                    systemInstruction = content {
                        text("You extract concise, accurate summaries and key takeaways from voice conversations.")
                    },
                )
                val raw = withTimeout(PRIMARY_TIMEOUT_MS) {
                    model.generateContent(prompt).text.orEmpty()
                }
                if (raw.isBlank()) continue
                val obj = JSONObject(raw)
                val title = obj.optString("title").trim().take(80)
                val tldr = obj.optString("tldr").trim().take(400)
                val kpArr = obj.optJSONArray("keyPoints")
                val keyPoints = (0 until (kpArr?.length() ?: 0)).mapNotNull { i ->
                    kpArr?.optString(i)?.trim()?.takeIf { it.isNotBlank() }
                }.take(6)
                val tagsArr = obj.optJSONArray("tags")
                val tags = (0 until (tagsArr?.length() ?: 0)).mapNotNull { i ->
                    tagsArr?.optString(i)?.trim()?.lowercase()?.replace(Regex("[^a-z0-9-]"), "")?.takeIf { it.isNotBlank() }
                }.take(2)
                if (title.isNotBlank() || tldr.isNotBlank()) {
                    return VoiceSessionSummary(
                        title = title.ifBlank { "Live Voice Session" },
                        tldr = tldr,
                        keyPoints = keyPoints,
                        tags = (listOf("live-voice") + tags).distinct().take(3),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Voice transcript summary attempt failed on ${spec.modelId}", e)
            }
        }
        val firstLine = clean.lineSequence().map { it.trim() }.firstOrNull { it.isNotBlank() }.orEmpty()
        return VoiceSessionSummary(
            title = "Live Voice Session",
            tldr = firstLine.take(220),
            keyPoints = emptyList(),
            tags = listOf("live-voice"),
        )
    }

    companion object {
        private const val TAG = "MaxAssistantRepo"
        const val LIVE_MODEL_ID = "gemini-4-live"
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

data class VoiceSessionSummary(
    val title: String,
    val tldr: String,
    val keyPoints: List<String>,
    val tags: List<String>,
)
