package com.example.core.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notes",
    indices = [
        Index(value = ["created_at_ms"]),
        Index(value = ["is_pinned", "created_at_ms"]),
        Index(value = ["is_archived", "trashed_at_ms"]),
        Index(value = ["processing_state"]),
    ]
)
data class NoteEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "audio_path") val audioPath: String, // Immutable original recording path (I1)
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
    @ColumnInfo(name = "file_size_bytes") val fileSizeBytes: Long,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
    @ColumnInfo(name = "processing_state") val processingState: String, // PROCESSING, NEEDS_NETWORK, FAILED, AUDIO_ONLY, COMPLETED
    @ColumnInfo(name = "processing_error") val processingError: String? = null,
    @ColumnInfo(name = "is_pinned") val isPinned: Boolean = false,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean = false,
    @ColumnInfo(name = "trashed_at_ms") val trashedAtMs: Long? = null,
    @ColumnInfo(name = "tldr") val tldr: String = "",
    @ColumnInfo(name = "decisions_json") val decisionsJson: String = "[]",
    @ColumnInfo(name = "open_questions_json") val openQuestionsJson: String = "[]",
    @ColumnInfo(name = "tags_csv") val tagsCsv: String = "",
    @ColumnInfo(name = "original_asr_json") val originalAsrJson: String = "[]", // Immutable ASR ground truth (I1)
    @ColumnInfo(name = "edited_transcript_json") val editedTranscriptJson: String? = null, // User overlay (V4)
    @ColumnInfo(name = "transcript_plain") val transcriptPlain: String = "",
    @ColumnInfo(name = "waveform_json") val waveformJson: String = "[]",
    @ColumnInfo(name = "launch_route") val launchRoute: String = "IN_APP",
    @ColumnInfo(name = "has_linked_action") val hasLinkedAction: Boolean = false,
    @ColumnInfo(name = "ai_attempts") val aiAttempts: Int = 0,
    @ColumnInfo(name = "language_hint") val languageHint: String = "en",
)

@Fts4(contentEntity = NoteEntity::class)
@Entity(tableName = "notes_fts")
data class NoteFtsEntity(
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "tldr") val tldr: String,
    @ColumnInfo(name = "tags_csv") val tagsCsv: String,
    @ColumnInfo(name = "transcript_plain") val transcriptPlain: String,
)

@Entity(
    tableName = "note_bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["note_id"])]
)
data class NoteBookmarkEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "note_id") val noteId: String,
    @ColumnInfo(name = "timestamp_ms") val timestampMs: Long,
    @ColumnInfo(name = "label") val label: String = "Bookmark",
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
)

@Entity(
    tableName = "note_key_points",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["note_id"])]
)
data class NoteKeyPointEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "note_id") val noteId: String,
    @ColumnInfo(name = "text") val text: String,
    @ColumnInfo(name = "timestamp_ms") val timestampMs: Long,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
)

@Entity(
    tableName = "ai_suggestions",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["note_id", "status"])]
)
data class AiSuggestionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "note_id") val noteId: String,
    @ColumnInfo(name = "kind") val kind: String, // TASK, REMINDER, EVENT
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "parsed_due_at_ms") val parsedDueAtMs: Long? = null,
    @ColumnInfo(name = "time_expression") val timeExpression: String? = null,
    @ColumnInfo(name = "source_start_ms") val sourceStartMs: Long = 0L,
    @ColumnInfo(name = "source_end_ms") val sourceEndMs: Long = 0L,
    @ColumnInfo(name = "status") val status: String = "PENDING", // PENDING, ACCEPTED, DISMISSED
    @ColumnInfo(name = "created_action_id") val createdActionId: String? = null,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
)
