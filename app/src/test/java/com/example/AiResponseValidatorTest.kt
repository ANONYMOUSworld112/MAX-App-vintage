package com.example

import com.example.domain.models.ActionType
import com.example.domain.validation.AiResponseValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiResponseValidatorTest {
    @Test
    fun parseAndValidate_clampsTimestampsAndEnforcesLimits() {
        val rawJson = """
            {
              "title": "Exam Prep Plan",
              "tldr": "Focus on algorithms tomorrow. Review graph traversal tonight.",
              "keyPoints": [
                {"text": "Point 1", "timestampMs": -500},
                {"text": "Point 2", "timestampMs": 999999},
                {"text": "Point 3", "timestampMs": 5000},
                {"text": "Point 4", "timestampMs": 6000},
                {"text": "Point 5", "timestampMs": 7000},
                {"text": "Point 6", "timestampMs": 8000},
                {"text": "Point 7", "timestampMs": 9000},
                {"text": "Point 8 overflow", "timestampMs": 9500}
              ],
              "decisions": ["Use spaced repetition"],
              "openQuestions": ["Which textbook chapter?"],
              "tags": ["Exams", "CS101", "Planning", "ExtraTag"],
              "transcriptSegments": [
                {"startMs": 0, "endMs": 4500, "text": "Focus on algorithms tomorrow."}
              ],
              "suggestedActions": [
                {
                  "kind": "REMINDER",
                  "title": "Review graph traversal",
                  "timeExpression": "tomorrow at 9 AM",
                  "isoDueDateTime": "2026-12-21T09:00",
                  "sourceStartMs": 1000,
                  "sourceEndMs": 90000
                }
              ]
            }
        """.trimIndent()

        val result = AiResponseValidator.parseAndValidate(
            rawJson = rawJson,
            noteDurationMs = 10_000L,
            fallbackTitle = "Fallback",
        )
        assertTrue(result.isSuccess)
        val parsed = result.getOrThrow()

        assertEquals("Exam Prep Plan", parsed.title)
        assertEquals(7, parsed.keyPoints.size)
        assertEquals(0L, parsed.keyPoints[0].timestampMs)
        assertEquals(10_000L, parsed.keyPoints[1].timestampMs)
        assertEquals(3, parsed.tags.size)
        assertEquals(listOf("exams", "cs101", "planning"), parsed.tags)
        assertEquals(1, parsed.suggestions.size)
        assertEquals(ActionType.REMINDER, parsed.suggestions[0].kind)
        assertEquals(10_000L, parsed.suggestions[0].sourceEndMs)
        assertNotNull(parsed.suggestions[0].parsedDueAtMs)
    }

    @Test
    fun parseAndValidate_rejectsBlankInput() {
        val result = AiResponseValidator.parseAndValidate("   ", 5_000L, "Fallback")
        assertTrue(result.isFailure)
    }

    @Test
    fun parseAndValidate_usesFallbackTitleWhenMissing() {
        val json = """{"title":"","tldr":"Quick thought."}"""
        val parsed = AiResponseValidator.parseAndValidate(json, 5_000L, "Voice note fallback").getOrThrow()
        assertEquals("Voice note fallback", parsed.title)
    }
}
