package com.example.data.repository

import android.util.Log
import com.example.core.datastore.ReplyLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class DirectApiTestResult(
    val ok: Boolean,
    val modelUsed: String,
    val message: String,
    val availableModels: List<String> = emptyList(),
)

data class DirectCommandResponse(
    val rawText: String,
    val reply: String,
    val commandsJson: JSONArray,
    val modelUsed: String,
)

/**
 * Direct HTTPS client for the user's own Gemini API key entered in Settings.
 *
 * Security safeguards:
 * - Only connects to `https://generativelanguage.googleapis.com/v1beta/...`
 * - Sends the API key strictly in the `x-goog-api-key` HTTP header (never in URL query strings).
 * - Never logs the API key and strips it from any surfaced error messages.
 */
object DirectGeminiApiClient {
    private const val TAG = "DirectGeminiApiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 45_000

    val SUGGESTED_MODELS = listOf(
        "gemini-2.5-flash",
        "gemini-2.5-flash-lite",
        "gemini-2.5-pro",
    )

    const val DEFAULT_MODEL = "gemini-2.5-flash"

    suspend fun testConnection(
        rawApiKey: String,
        preferredModel: String = DEFAULT_MODEL,
    ): DirectApiTestResult = withContext(Dispatchers.IO) {
        val apiKey = rawApiKey.trim()
        if (apiKey.isEmpty()) {
            return@withContext DirectApiTestResult(
                ok = false,
                modelUsed = preferredModel,
                message = "Enter a Gemini API key first.",
            )
        }
        try {
            val modelsUrl = "$BASE_URL/models?pageSize=50"
            val (code, body) = executeRequest(
                method = "GET",
                urlStr = modelsUrl,
                apiKey = apiKey,
                jsonBody = null,
            )
            if (code !in 200..299) {
                return@withContext DirectApiTestResult(
                    ok = false,
                    modelUsed = preferredModel,
                    message = formatHttpError(code, body, apiKey),
                )
            }

            val root = JSONObject(body)
            val arr = root.optJSONArray("models") ?: JSONArray()
            val usable = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
                    var supportsGen = false
                    for (m in 0 until methods.length()) {
                        if (methods.optString(m) == "generateContent") {
                            supportsGen = true
                            break
                        }
                    }
                    if (!supportsGen) continue
                    val id = obj.optString("name").removePrefix("models/").trim()
                    if (id.startsWith("gemini-") && !id.contains("embedding") && !id.contains("tts") && !id.contains("imagen")) {
                        add(id)
                    }
                }
            }.distinct()

            val chosenModel = when {
                preferredModel in usable -> preferredModel
                DEFAULT_MODEL in usable -> DEFAULT_MODEL
                usable.isNotEmpty() -> usable.first()
                else -> preferredModel
            }

            val sortedModels = (SUGGESTED_MODELS.filter { it in usable } + usable.filterNot { it in SUGGESTED_MODELS })
                .ifEmpty { SUGGESTED_MODELS }
                .take(12)

            // Confirm generateContent works for the selected model
            val pingPayload = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("parts", JSONArray().put(JSONObject().put("text", "Reply with OK.")))
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("maxOutputTokens", 16)
                    }
                )
            }
            val (genCode, genBody) = executeRequest(
                method = "POST",
                urlStr = "$BASE_URL/models/$chosenModel:generateContent",
                apiKey = apiKey,
                jsonBody = pingPayload.toString(),
            )
            if (genCode !in 200..299) {
                return@withContext DirectApiTestResult(
                    ok = false,
                    modelUsed = chosenModel,
                    message = formatHttpError(genCode, genBody, apiKey),
                    availableModels = sortedModels,
                )
            }

            DirectApiTestResult(
                ok = true,
                modelUsed = chosenModel,
                message = "Connected to $chosenModel (${usable.size} Gemini models available).",
                availableModels = sortedModels,
            )
        } catch (e: Exception) {
            Log.e(TAG, "API key connection test failed")
            DirectApiTestResult(
                ok = false,
                modelUsed = preferredModel,
                message = sanitizeError(e.localizedMessage ?: "Network error while verifying key.", apiKey),
            )
        }
    }

    suspend fun sendCommandChat(
        rawApiKey: String,
        modelId: String,
        systemInstruction: String,
        history: List<AssistantChatTurn>,
        userMessage: String,
    ): Result<DirectCommandResponse> = withContext(Dispatchers.IO) {
        val apiKey = rawApiKey.trim()
        val safeModel = sanitizeModelId(modelId)
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("No custom Gemini API key configured."))
        }
        try {
            val contents = JSONArray()
            history.takeLast(14).forEach { turn ->
                contents.put(
                    JSONObject().apply {
                        put("role", if (turn.role == "model") "model" else "user")
                        put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
                    }
                )
            }
            contents.put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
                }
            )

            val payload = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
                )
                put("contents", contents)
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("responseMimeType", "application/json")
                        put("maxOutputTokens", 4096)
                        put("temperature", 0.35)
                    }
                )
            }

            val (code, body) = executeRequest(
                method = "POST",
                urlStr = "$BASE_URL/models/$safeModel:generateContent",
                apiKey = apiKey,
                jsonBody = payload.toString(),
            )
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException(formatHttpError(code, body, apiKey)))
            }

            val text = extractCandidateText(body)
            if (text.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Gemini returned an empty response."))
            }
            val parsed = parseCommandJson(text)
            Result.success(
                DirectCommandResponse(
                    rawText = text,
                    reply = parsed.first,
                    commandsJson = parsed.second,
                    modelUsed = safeModel,
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Direct Gemini command call failed")
            Result.failure(Exception(sanitizeError(e.localizedMessage ?: "Direct Gemini call failed.", apiKey)))
        }
    }

    suspend fun generatePlainText(
        rawApiKey: String,
        modelId: String,
        systemInstruction: String,
        history: List<AssistantChatTurn>,
        userMessage: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = rawApiKey.trim()
        val safeModel = sanitizeModelId(modelId)
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("No custom Gemini API key configured."))
        }
        try {
            val contents = JSONArray()
            history.takeLast(14).forEach { turn ->
                contents.put(
                    JSONObject().apply {
                        put("role", if (turn.role == "model") "model" else "user")
                        put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
                    }
                )
            }
            contents.put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
                }
            )
            val payload = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
                )
                put("contents", contents)
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("maxOutputTokens", 4096)
                    }
                )
            }
            val (code, body) = executeRequest(
                method = "POST",
                urlStr = "$BASE_URL/models/$safeModel:generateContent",
                apiKey = apiKey,
                jsonBody = payload.toString(),
            )
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException(formatHttpError(code, body, apiKey)))
            }
            val text = extractCandidateText(body)
            if (text.isBlank()) {
                Result.failure(IllegalStateException("Gemini returned an empty response."))
            } else {
                Result.success(text)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Direct Gemini text call failed")
            Result.failure(Exception(sanitizeError(e.localizedMessage ?: "Direct Gemini request failed.", apiKey)))
        }
    }

    suspend fun generateStructuredJson(
        rawApiKey: String,
        modelId: String,
        systemInstruction: String,
        promptText: String,
        inlineBase64Audio: String? = null,
        audioMimeType: String = "audio/aac",
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = rawApiKey.trim()
        val safeModel = sanitizeModelId(modelId)
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("No custom Gemini API key configured."))
        }
        try {
            val parts = JSONArray().put(JSONObject().put("text", promptText))
            if (!inlineBase64Audio.isNullOrBlank()) {
                parts.put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject().apply {
                            put("mime_type", audioMimeType)
                            put("data", inlineBase64Audio)
                        }
                    )
                )
            }
            val payload = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
                )
                put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("responseMimeType", "application/json")
                        put("maxOutputTokens", 8192)
                    }
                )
            }
            val (code, body) = executeRequest(
                method = "POST",
                urlStr = "$BASE_URL/models/$safeModel:generateContent",
                apiKey = apiKey,
                jsonBody = payload.toString(),
            )
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException(formatHttpError(code, body, apiKey)))
            }
            val text = extractCandidateText(body)
            if (text.isBlank()) {
                Result.failure(IllegalStateException("Gemini returned an empty response."))
            } else {
                Result.success(stripJsonFence(text))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Direct Gemini structured call failed")
            Result.failure(Exception(sanitizeError(e.localizedMessage ?: "Direct Gemini call failed.", apiKey)))
        }
    }

    suspend fun summarizeVoiceTranscript(
        rawApiKey: String,
        modelId: String,
        transcriptText: String,
        replyLanguage: ReplyLanguage,
    ): Result<VoiceSessionSummary> = withContext(Dispatchers.IO) {
        val prompt = """
            Analyze this live voice transcript and return JSON with keys:
            "title" (string, <=60 chars), "tldr" (string, 2-3 sentences),
            "keyPoints" (string array, <=6 items), "tags" (string array, <=2 lowercase words).
            ${replyLanguage.instructionHint}
            Transcript:
            ${transcriptText.trim().take(12_000)}
        """.trimIndent()
        generateStructuredJson(
            rawApiKey = rawApiKey,
            modelId = modelId,
            systemInstruction = "Extract accurate summaries and takeaways from voice transcripts as JSON.",
            promptText = prompt,
        ).map { raw ->
            val obj = JSONObject(raw)
            val title = obj.optString("title").trim().take(80).ifBlank { "Live Voice Session" }
            val tldr = obj.optString("tldr").trim().take(400)
            val kpArr = obj.optJSONArray("keyPoints")
            val keyPoints = (0 until (kpArr?.length() ?: 0)).mapNotNull { i ->
                kpArr?.optString(i)?.trim()?.takeIf { it.isNotBlank() }
            }.take(6)
            val tagsArr = obj.optJSONArray("tags")
            val tags = (0 until (tagsArr?.length() ?: 0)).mapNotNull { i ->
                tagsArr?.optString(i)?.trim()?.lowercase()?.replace(Regex("[^a-z0-9-]"), "")?.takeIf { it.isNotBlank() }
            }.take(2)
            VoiceSessionSummary(
                title = title,
                tldr = tldr,
                keyPoints = keyPoints,
                tags = (listOf("live-voice") + tags).distinct().take(3),
            )
        }
    }

    fun parseCommandJson(rawText: String): Pair<String, JSONArray> {
        val cleaned = stripJsonFence(rawText.trim())
        return runCatching {
            val obj = JSONObject(cleaned)
            val reply = obj.optString("reply").trim().ifBlank {
                obj.optString("message").trim()
            }.ifBlank { "Done." }
            val cmds = obj.optJSONArray("commands") ?: JSONArray()
            reply to cmds
        }.getOrElse {
            rawText.trim() to JSONArray()
        }
    }

    private fun stripJsonFence(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val withoutStart = if (firstNewline >= 0) trimmed.substring(firstNewline + 1) else trimmed.removePrefix("```")
        return withoutStart.removeSuffix("```").trim()
    }

    private fun sanitizeModelId(modelId: String): String {
        val clean = modelId.trim().removePrefix("models/")
        return if (clean.matches(Regex("[a-zA-Z0-9._-]{3,64}"))) clean else DEFAULT_MODEL
    }

    private fun extractCandidateText(responseBody: String): String {
        val root = JSONObject(responseBody)
        val candidates = root.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val parts = candidates.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            // Skip internal thought-only parts when emitting final text
            if (part.optBoolean("thought", false)) continue
            val t = part.optString("text", "")
            if (t.isNotEmpty()) sb.append(t)
        }
        return sb.toString().trim()
    }

    private fun executeRequest(
        method: String,
        urlStr: String,
        apiKey: String,
        jsonBody: String?,
    ): Pair<Int, String> {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("x-goog-api-key", apiKey)
            setRequestProperty("Accept", "application/json")
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }
        try {
            if (jsonBody != null) {
                conn.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(jsonBody)
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).readText()
            }.orEmpty()
            return code to body
        } finally {
            conn.disconnect()
        }
    }

    private fun formatHttpError(code: Int, body: String, apiKey: String): String {
        val serverMsg = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        val clean = sanitizeError(serverMsg.ifBlank { body.take(220) }, apiKey)
        return when (code) {
            400 -> if ("api key" in clean.lowercase()) "Invalid API key (HTTP 400): $clean" else "Bad request (HTTP 400): $clean"
            401, 403 -> "API key rejected or lacks permission (HTTP $code): $clean"
            404 -> "Selected model was not found (HTTP 404). Try testing connection to pick an available model."
            429 -> "Rate limit or quota exceeded (HTTP 429): $clean"
            else -> "Gemini API error (HTTP $code): $clean"
        }
    }

    private fun sanitizeError(message: String, apiKey: String): String {
        val masked = if (apiKey.length >= 6) message.replace(apiKey, "[REDACTED_KEY]") else message
        return masked.replace(Regex("AIza[0-9A-Za-z_-]{10,}"), "[REDACTED_KEY]").trim()
    }
}
