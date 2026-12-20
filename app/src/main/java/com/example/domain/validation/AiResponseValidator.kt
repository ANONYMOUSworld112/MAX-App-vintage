package com.example.domain.validation

import com.example.domain.models.ActionType
import com.example.domain.models.TranscriptSegment
import com.example.domain.models.ValidatedAiNoteResult
import com.example.domain.models.ValidatedKeyPoint
import com.example.domain.models.ValidatedSuggestion
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object AiResponseValidator {
    private val isoFormats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mmXXX",
        "yyyy-MM-dd'T'HH:mm",
        "yyyy-MM-dd HH:mm",
        "yyyy-MM-dd",
    )

    fun parseAndValidate(
        rawJson: String,
        noteDurationMs: Long,
        fallbackTitle: String,
    ): Result<ValidatedAiNoteResult> {
        if (rawJson.isBlank()) {
            return Result.failure(IllegalArgumentException("AI returned an empty response."))
        }
        return runCatching {
            val root = JSONObject(rawJson)
            val safeDuration = noteDurationMs.coerceAtLeast(1_000L)

            val rawTitle = root.optString("title", "").trim()
            val title = if (rawTitle.isNotBlank()) rawTitle.take(120) else fallbackTitle

            val rawTldr = root.optString("tldr", "").trim()
            val tldr = rawTldr.take(400)

            // Up to 7 key points (spec V3)
            val keyPoints = mutableListOf<ValidatedKeyPoint>()
            val kpArr = root.optJSONArray("keyPoints")
            if (kpArr != null) {
                for (i in 0 until minOf(kpArr.length(), 7)) {
                    val obj = kpArr.optJSONObject(i) ?: continue
                    val text = obj.optString("text", "").trim()
                    if (text.isBlank()) continue
                    val ts = obj.optLong("timestampMs", 0L).coerceIn(0L, safeDuration)
                    keyPoints.add(ValidatedKeyPoint(text = text.take(260), timestampMs = ts))
                }
            }

            val decisions = parseStringArray(root.optJSONArray("decisions"), limit = 10)
            val openQuestions = parseStringArray(root.optJSONArray("openQuestions"), limit = 10)

            // Up to 3 tags (spec V3)
            val tags = parseStringArray(root.optJSONArray("tags"), limit = 3)
                .map { it.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9\\-_ ]"), "").trim() }
                .filter { it.isNotBlank() }
                .distinct()

            // Transcript segments
            val segments = mutableListOf<TranscriptSegment>()
            val segArr = root.optJSONArray("transcriptSegments")
            if (segArr != null) {
                for (i in 0 until segArr.length()) {
                    val obj = segArr.optJSONObject(i) ?: continue
                    val text = obj.optString("text", "").trim()
                    if (text.isBlank()) continue
                    val start = obj.optLong("startMs", 0L).coerceIn(0L, safeDuration)
                    val end = obj.optLong("endMs", start + 3_000L).coerceIn(start, safeDuration)
                    segments.add(
                        TranscriptSegment(
                            startMs = start,
                            endMs = end,
                            text = text,
                            originalText = text,
                        )
                    )
                }
            }

            // Suggested actions (Invariant I4: suggestions only, never auto-created)
            val suggestions = mutableListOf<ValidatedSuggestion>()
            val actArr = root.optJSONArray("suggestedActions")
            if (actArr != null) {
                for (i in 0 until minOf(actArr.length(), 10)) {
                    val obj = actArr.optJSONObject(i) ?: continue
                    val sTitle = obj.optString("title", "").trim()
                    if (sTitle.isBlank()) continue
                    val kindStr = obj.optString("kind", "REMINDER").uppercase(Locale.ROOT)
                    val kind = runCatching { ActionType.valueOf(kindStr) }.getOrDefault(ActionType.REMINDER)
                    val timeExpr = obj.optString("timeExpression", "").trim().ifBlank { null }
                    val isoDue = obj.optString("isoDueDateTime", "").trim().ifBlank { null }
                    val parsedDue = isoDue?.let { parseIsoDateTime(it) }
                    val startMs = obj.optLong("sourceStartMs", 0L).coerceIn(0L, safeDuration)
                    val endMs = obj.optLong("sourceEndMs", (startMs + 8_000L).coerceAtMost(safeDuration))
                        .coerceIn(startMs, safeDuration)

                    suggestions.add(
                        ValidatedSuggestion(
                            kind = kind,
                            title = sTitle.take(160),
                            timeExpression = timeExpr?.take(80),
                            parsedDueAtMs = parsedDue,
                            sourceStartMs = startMs,
                            sourceEndMs = endMs,
                        )
                    )
                }
            }

            ValidatedAiNoteResult(
                title = title,
                tldr = tldr,
                keyPoints = keyPoints,
                decisions = decisions,
                openQuestions = openQuestions,
                tags = tags,
                segments = segments,
                suggestions = suggestions,
            )
        }
    }

    private fun parseStringArray(arr: JSONArray?, limit: Int): List<String> {
        if (arr == null) return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until minOf(arr.length(), limit)) {
            val s = arr.optString(i, "").trim()
            if (s.isNotBlank()) result.add(s.take(240))
        }
        return result
    }

    fun parseIsoDateTime(value: String): Long? {
        for (pattern in isoFormats) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US)
                if (pattern.endsWith("'Z'")) {
                    fmt.timeZone = TimeZone.getTimeZone("UTC")
                }
                fmt.isLenient = false
                val date = fmt.parse(value) ?: continue
                return date.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return null
    }

    fun segmentsToJson(segments: List<TranscriptSegment>): String {
        val arr = JSONArray()
        for (seg in segments) {
            arr.put(
                JSONObject().apply {
                    put("startMs", seg.startMs)
                    put("endMs", seg.endMs)
                    put("text", seg.text)
                    put("originalText", seg.originalText)
                }
            )
        }
        return arr.toString()
    }

    fun segmentsFromJson(json: String?): List<TranscriptSegment> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val text = obj.optString("text", "")
                TranscriptSegment(
                    startMs = obj.optLong("startMs", 0L),
                    endMs = obj.optLong("endMs", 0L),
                    text = text,
                    originalText = obj.optString("originalText", text),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun stringListToJson(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    fun stringListFromJson(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                arr.optString(i, "").takeIf { it.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    fun floatsToJson(list: List<Float>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it.toDouble()) }
        return arr.toString()
    }

    fun floatsFromJson(json: String?): List<Float> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i -> arr.optDouble(i, 0.1).toFloat().coerceIn(0f, 1f) }
        }.getOrDefault(emptyList())
    }
}
