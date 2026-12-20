package com.example.domain.models

import androidx.compose.runtime.Immutable

enum class ProcessingState(val label: String) {
    PROCESSING("Processing"),
    NEEDS_NETWORK("Needs network"),
    FAILED("Failed"),
    AUDIO_ONLY("Audio-only"),
    COMPLETED("Ready");

    companion object {
        fun fromRaw(raw: String): ProcessingState =
            entries.firstOrNull { it.name == raw } ?: AUDIO_ONLY
    }
}

enum class ActionType(val label: String) {
    TASK("Task"),
    REMINDER("Reminder"),
    EVENT("Event");

    companion object {
        fun fromRaw(raw: String): ActionType =
            entries.firstOrNull { it.name == raw } ?: REMINDER
    }
}

enum class Priority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String): Priority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class RepeatRule(val label: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKLY("Weekly");

    companion object {
        fun fromRaw(raw: String): RepeatRule =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class DismissChallenge(val label: String) {
    TAP("Simple tap"),
    MATH("Quick math check"),
    CONFIRM_PHRASE("Type DONE");

    companion object {
        fun fromRaw(raw: String): DismissChallenge =
            entries.firstOrNull { it.name == raw } ?: TAP
    }
}

enum class SuggestionStatus { PENDING, ACCEPTED, DISMISSED }

@Immutable
data class TranscriptSegment(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val originalText: String = text,
)

@Immutable
data class BookmarkItem(
    val id: String,
    val noteId: String,
    val timestampMs: Long,
    val label: String,
)

@Immutable
data class KeyPointItem(
    val id: String,
    val noteId: String,
    val text: String,
    val timestampMs: Long,
)

@Immutable
data class AiSuggestionItem(
    val id: String,
    val noteId: String,
    val kind: ActionType,
    val title: String,
    val parsedDueAtMs: Long?,
    val timeExpression: String?,
    val sourceStartMs: Long,
    val sourceEndMs: Long,
    val status: SuggestionStatus,
    val createdActionId: String?,
)

@Immutable
data class VaultNote(
    val id: String,
    val title: String,
    val audioPath: String,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val state: ProcessingState,
    val processingError: String?,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val trashedAtMs: Long?,
    val tldr: String,
    val decisions: List<String>,
    val openQuestions: List<String>,
    val tags: List<String>,
    val originalSegments: List<TranscriptSegment>,
    val activeSegments: List<TranscriptSegment>, // Overlay if edited, else original ASR (V4, I1)
    val waveformSamples: List<Float>,
    val hasLinkedAction: Boolean,
    val launchRoute: String,
) {
    fun activeTranscriptText(): String =
        activeSegments.joinToString(" ") { it.text.trim() }.trim()
}

enum class ReminderAlertMode(val label: String) {
    DEFAULT("Use default"),
    SOUND("Custom sound"),
    SPEAK("Read aloud"),
    SOUND_AND_SPEAK("Sound + voice");

    companion object {
        fun fromRaw(raw: String): ReminderAlertMode =
            entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}

@Immutable
data class SubtaskItem(
    val id: String,
    val title: String,
    val isDone: Boolean = false,
)

@Immutable
data class ActionItem(
    val id: String,
    val type: ActionType,
    val title: String,
    val notes: String,
    val dueAtMs: Long?,
    val repeatRule: RepeatRule,
    val priority: Priority,
    val isAlarmGrade: Boolean,
    val dismissChallenge: DismissChallenge,
    val isCompleted: Boolean,
    val completedAtMs: Long?,
    val sourceNoteId: String?,
    val sourceNoteTitle: String?,
    val sourceStartMs: Long,
    val sourceEndMs: Long,
    val sourceNoteDeleted: Boolean,
    val alertMode: ReminderAlertMode = ReminderAlertMode.DEFAULT,
    val customSoundUri: String? = null,
    val customSoundTitle: String? = null,
    val spokenText: String = "",
    val subtasks: List<SubtaskItem> = emptyList(),
    val createdAtMs: Long,
)

@Immutable
data class AlarmHealthStatus(
    val notificationsGranted: Boolean,
    val exactAlarmsAllowed: Boolean,
    val microphoneGranted: Boolean,
    val batteryUnrestricted: Boolean,
    val fullScreenIntentAllowed: Boolean,
) {
    val allCriticalReady: Boolean
        get() = notificationsGranted && exactAlarmsAllowed
}

@Immutable
data class ValidatedAiNoteResult(
    val title: String,
    val tldr: String,
    val keyPoints: List<ValidatedKeyPoint>,
    val decisions: List<String>,
    val openQuestions: List<String>,
    val tags: List<String>,
    val segments: List<TranscriptSegment>,
    val suggestions: List<ValidatedSuggestion>,
)

@Immutable
data class ValidatedKeyPoint(
    val text: String,
    val timestampMs: Long,
)

@Immutable
data class ValidatedSuggestion(
    val kind: ActionType,
    val title: String,
    val timeExpression: String?,
    val parsedDueAtMs: Long?,
    val sourceStartMs: Long,
    val sourceEndMs: Long,
)
