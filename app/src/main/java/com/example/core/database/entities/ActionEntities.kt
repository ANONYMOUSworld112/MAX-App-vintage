package com.example.core.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Action Engine table (Track B).
 * IMPORTANT (Invariants I2 & I3): NO foreign-key cascade from notes!
 * Deleting a note leaves linked reminders active and marks source_note_deleted = true.
 */
@Entity(
    tableName = "action_items",
    indices = [
        Index(value = ["is_completed", "due_at_ms"]),
        Index(value = ["source_note_id"]),
        Index(value = ["item_type"]),
    ]
)
data class ActionItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "item_type") val itemType: String, // TASK, REMINDER, EVENT
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "due_at_ms") val dueAtMs: Long? = null,
    @ColumnInfo(name = "repeat_rule") val repeatRule: String = "NONE", // NONE, DAILY, WEEKDAYS, WEEKLY
    @ColumnInfo(name = "priority") val priority: String = "MEDIUM", // LOW, MEDIUM, HIGH
    @ColumnInfo(name = "is_alarm_grade") val isAlarmGrade: Boolean = false,
    @ColumnInfo(name = "dismiss_challenge") val dismissChallenge: String = "TAP", // TAP, CONFIRM_PHRASE, MATH
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean = false,
    @ColumnInfo(name = "completed_at_ms") val completedAtMs: Long? = null,
    // Optional one-way link back to Idea Vault clip (I2 & I3)
    @ColumnInfo(name = "source_note_id") val sourceNoteId: String? = null,
    @ColumnInfo(name = "source_note_title") val sourceNoteTitle: String? = null,
    @ColumnInfo(name = "source_start_ms") val sourceStartMs: Long = 0L,
    @ColumnInfo(name = "source_end_ms") val sourceEndMs: Long = 0L,
    @ColumnInfo(name = "source_note_deleted") val sourceNoteDeleted: Boolean = false,
    // Per-reminder alert delivery customization (falls back to global Settings when DEFAULT)
    @ColumnInfo(name = "alert_mode") val alertMode: String = "DEFAULT", // DEFAULT, SOUND, SPEAK, SOUND_AND_SPEAK
    @ColumnInfo(name = "custom_sound_uri") val customSoundUri: String? = null,
    @ColumnInfo(name = "custom_sound_title") val customSoundTitle: String? = null,
    @ColumnInfo(name = "spoken_text") val spokenText: String = "",
    @ColumnInfo(name = "subtasks_json") val subtasksJson: String = "[]",
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

/**
 * Single source-of-truth table for all scheduled alarms (Invariant I6).
 */
@Entity(
    tableName = "alarm_records",
    foreignKeys = [
        ForeignKey(
            entity = ActionItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["action_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["action_id"], unique = true),
        Index(value = ["status", "trigger_at_ms"]),
    ]
)
data class AlarmRecordEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "action_id") val actionId: String,
    @ColumnInfo(name = "request_code") val requestCode: Int,
    @ColumnInfo(name = "trigger_at_ms") val triggerAtMs: Long,
    @ColumnInfo(name = "status") val status: String, // SCHEDULED, RINGING, SNOOZED, COMPLETED, CANCELLED, MISSED
    @ColumnInfo(name = "snooze_count") val snoozeCount: Int = 0,
    @ColumnInfo(name = "is_exact") val isExact: Boolean = true,
    @ColumnInfo(name = "last_scheduled_at_ms") val lastScheduledAtMs: Long,
)

@Entity(
    tableName = "completion_history",
    indices = [Index(value = ["completed_at_ms"])]
)
data class CompletionHistoryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "action_id") val actionId: String,
    @ColumnInfo(name = "title_snapshot") val titleSnapshot: String,
    @ColumnInfo(name = "item_type") val itemType: String,
    @ColumnInfo(name = "had_source_note") val hadSourceNote: Boolean,
    @ColumnInfo(name = "completed_at_ms") val completedAtMs: Long,
)
