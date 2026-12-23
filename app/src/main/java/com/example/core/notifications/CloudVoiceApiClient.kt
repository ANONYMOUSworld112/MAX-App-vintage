package com.example.core.notifications

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

/**
 * Direct HTTPS client for natural cloud TTS providers:
 * - Gemini Voice TTS (using the user's saved Gemini API key via `x-goog-api-key`)
 * - ElevenLabs TTS (using the user's ElevenLabs API key via `xi-api-key`)
 * - OpenAI TTS (using the user's OpenAI API key via `Authorization: Bearer`)
 *
 * Security safeguards:
 * - Keys are sent strictly in HTTP headers (never query strings).
 * - Voice IDs are validated before inserting into URL paths to prevent path injection.
 * - API keys are never logged and are stripped from surfaced error strings.
 */
object CloudVoiceApiClient {
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 30_000

    private val ELEVENLABS_VOICE_ID_REGEX = Regex("^[A-Za-z0-9_-]{4,64}$")
    private val TOKEN_REDACT_REGEX = Regex("(AIza[0-9A-Za-z_-]{10,}|sk_[0-9A-Za-z_-]{10,}|sk-[0-9A-Za-z_-]{10,})")

    val GEMINI_VOICES = listOf("Kore", "Puck", "Charon", "Fenrir", "Aoede", "Zephyr")
    val ELEVENLABS_PRESETS = listOf(
        "21m00Tcm4TlvDq8ikWAM" to "Rachel",
        "JBFqnCBsd6RMkjVDRZzb" to "George",
        "pNInz6obpgDQGcFmaJgB" to "Adam",
        "EXAVITQu4vr4xnSDxMaL" to "Bella",
    )
    val OPENAI_VOICES = listOf("alloy", "echo", "fable", "onyx", "nova", "shimmer")

    private const val GEMINI_TTS_MODEL = "gemini-2.5-flash-preview-tts"
    private const val ELEVENLABS_MODEL = "eleven_multilingual_v2"
    private const val OPENAI_TTS_MODEL = "gpt-4o-mini-tts"

    suspend fun synthesizeGeminiTtsToFile(
        context: Context,
        apiKey: String,
        text: String,
        voiceName: String = "Kore",
    ): Result<File> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Save a Gemini API key first."))
        }
        val safeVoice = voiceName.trim().ifBlank { "Kore" }
        val cleanText = text.trim().take(1_200)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter text to speak."))
        }
        try {
            val payload = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("parts", JSONArray().put(JSONObject().apply { put("text", cleanText) }))
                        }
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("responseModalities", JSONArray().put("AUDIO"))
                        put(
                            "speechConfig",
                            JSONObject().apply {
                                put(
                                    "voiceConfig",
                                    JSONObject().apply {
                                        put("prebuiltVoiceConfig", JSONObject().apply { put("voiceName", safeVoice) })
                                    }
                                )
                            }
                        )
                    }
                )
            }
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_TTS_MODEL:generateContent")
            val (code, bytes) = executePost(
                url = url,
                headers = mapOf(
                    "Content-Type" to "application/json",
                    "x-goog-api-key" to cleanKey,
                ),
                bodyBytes = payload.toString().toByteArray(Charsets.UTF_8),
            )
            val bodyStr = bytes.toString(Charsets.UTF_8)
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException(sanitizeError("Gemini TTS ($code)", bodyStr, cleanKey)))
            }
            val root = JSONObject(bodyStr)
            val parts = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
            var inline: JSONObject? = null
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val candidate = parts.optJSONObject(i)?.optJSONObject("inlineData")
                    if (candidate != null) {
                        inline = candidate
                        break
                    }
                }
            }
            if (inline == null) {
                return@withContext Result.failure(IllegalStateException("Gemini TTS returned no audio data."))
            }
            val b64 = inline.optString("data").ifBlank {
                return@withContext Result.failure(IllegalStateException("Gemini TTS audio payload was empty."))
            }
            val mime = inline.optString("mimeType", "audio/L16;codec=pcm;rate=24000")
            val sampleRate = Regex("rate=(\\d+)").find(mime)?.groupValues?.get(1)?.toIntOrNull() ?: 24_000
            val pcmBytes = Base64.decode(b64, Base64.DEFAULT)
            val wavBytes = if (mime.contains("wav", ignoreCase = true)) pcmBytes else pcmToWav(pcmBytes, sampleRate)
            val outFile = writeTempAudio(context, "max_cloud_tts_gemini.wav", wavBytes)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(sanitizeError("Gemini TTS error", e.message.orEmpty(), cleanKey)))
        }
    }

    suspend fun synthesizeElevenLabsToFile(
        context: Context,
        apiKey: String,
        text: String,
        voiceId: String,
    ): Result<File> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Save an ElevenLabs API key first."))
        }
        val safeVoiceId = voiceId.trim().ifBlank { "21m00Tcm4TlvDq8ikWAM" }
        if (!ELEVENLABS_VOICE_ID_REGEX.matches(safeVoiceId)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid ElevenLabs Voice ID format."))
        }
        val cleanText = text.trim().take(1_200)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter text to speak."))
        }
        try {
            val payload = JSONObject().apply {
                put("text", cleanText)
                put("model_id", ELEVENLABS_MODEL)
                put(
                    "voice_settings",
                    JSONObject().apply {
                        put("stability", 0.5)
                        put("similarity_boost", 0.75)
                    }
                )
            }
            val url = URL("https://api.elevenlabs.io/v1/text-to-speech/$safeVoiceId?output_format=mp3_44100_128")
            val (code, bytes) = executePost(
                url = url,
                headers = mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "audio/mpeg",
                    "xi-api-key" to cleanKey,
                ),
                bodyBytes = payload.toString().toByteArray(Charsets.UTF_8),
            )
            if (code !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException(sanitizeError("ElevenLabs ($code)", bytes.toString(Charsets.UTF_8), cleanKey))
                )
            }
            if (bytes.size < 128) {
                return@withContext Result.failure(IllegalStateException("ElevenLabs returned empty audio."))
            }
            val outFile = writeTempAudio(context, "max_cloud_tts_eleven.mp3", bytes)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(sanitizeError("ElevenLabs error", e.message.orEmpty(), cleanKey)))
        }
    }

    suspend fun synthesizeOpenAiToFile(
        context: Context,
        apiKey: String,
        text: String,
        voice: String = "alloy",
    ): Result<File> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Save an OpenAI API key first."))
        }
        val safeVoice = voice.trim().lowercase().takeIf { it in OPENAI_VOICES } ?: "alloy"
        val cleanText = text.trim().take(1_200)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter text to speak."))
        }
        try {
            val payload = JSONObject().apply {
                put("model", OPENAI_TTS_MODEL)
                put("input", cleanText)
                put("voice", safeVoice)
                put("response_format", "mp3")
            }
            val url = URL("https://api.openai.com/v1/audio/speech")
            val (code, bytes) = executePost(
                url = url,
                headers = mapOf(
                    "Content-Type" to "application/json",
                    "Authorization" to "Bearer $cleanKey",
                ),
                bodyBytes = payload.toString().toByteArray(Charsets.UTF_8),
            )
            if (code !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException(sanitizeError("OpenAI TTS ($code)", bytes.toString(Charsets.UTF_8), cleanKey))
                )
            }
            if (bytes.size < 128) {
                return@withContext Result.failure(IllegalStateException("OpenAI TTS returned empty audio."))
            }
            val outFile = writeTempAudio(context, "max_cloud_tts_openai.mp3", bytes)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(sanitizeError("OpenAI TTS error", e.message.orEmpty(), cleanKey)))
        }
    }

    private fun executePost(
        url: URL,
        headers: Map<String, String>,
        bodyBytes: ByteArray,
    ): Pair<Int, ByteArray> {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            conn.outputStream.use { it.write(bodyBytes) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val out = ByteArrayOutputStream()
            stream?.use { input ->
                val buf = ByteArray(8192)
                var read = input.read(buf)
                while (read != -1) {
                    out.write(buf, 0, read)
                    read = input.read(buf)
                }
            }
            return code to out.toByteArray()
        } finally {
            conn.disconnect()
        }
    }

    private fun writeTempAudio(context: Context, fileName: String, bytes: ByteArray): File {
        val file = File(context.cacheDir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        return file
    }

    private const val ALARM_TTS_CACHE_DIR = "cached_alarm_tts"
    private const val MAX_CACHED_ALARM_FILES = 40

    fun alarmCacheKey(provider: String, voice: String, text: String): String {
        val raw = "${provider.trim()}|${voice.trim()}|${text.trim()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    fun getCachedAlarmAudioFile(context: Context, provider: String, voice: String, text: String): File? {
        val dir = File(context.filesDir, ALARM_TTS_CACHE_DIR)
        if (!dir.exists()) return null
        val key = alarmCacheKey(provider, voice, text)
        val ext = if (provider.equals("GEMINI_TTS", ignoreCase = true)) "wav" else "mp3"
        val file = File(dir, "$key.$ext")
        return if (file.exists() && file.length() > 128L) {
            runCatching { file.setLastModified(System.currentTimeMillis()) }
            file
        } else null
    }

    fun saveAlarmAudioToCache(context: Context, provider: String, voice: String, text: String, sourceFile: File): File? {
        return runCatching {
            val dir = File(context.filesDir, ALARM_TTS_CACHE_DIR).apply { mkdirs() }
            val key = alarmCacheKey(provider, voice, text)
            val ext = if (provider.equals("GEMINI_TTS", ignoreCase = true)) "wav" else "mp3"
            val dest = File(dir, "$key.$ext")
            sourceFile.copyTo(dest, overwrite = true)
            dest.setLastModified(System.currentTimeMillis())
            pruneAlarmCache(dir)
            dest
        }.getOrNull()
    }

    private fun pruneAlarmCache(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile } ?: return
        if (files.size <= MAX_CACHED_ALARM_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_CACHED_ALARM_FILES)
            .forEach { runCatching { it.delete() } }
    }

    private fun pcmToWav(pcmData: ByteArray, sampleRate: Int, channels: Int = 1, bitsPerSample: Int = 16): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1.toShort()) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()
        return header + pcmData
    }

    private fun sanitizeError(prefix: String, raw: String, apiKey: String): String {
        val cleaned = runCatching {
            val obj = JSONObject(raw)
            obj.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: obj.optJSONObject("detail")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: obj.optString("detail").takeIf { it.isNotBlank() }
                ?: raw
        }.getOrDefault(raw)
        val noKey = if (apiKey.isNotBlank()) cleaned.replace(apiKey, "[REDACTED]") else cleaned
        val redacted = TOKEN_REDACT_REGEX.replace(noKey, "[REDACTED]")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(220)
        return if (redacted.isNotBlank()) "$prefix: $redacted" else "$prefix: Request failed."
    }
}
