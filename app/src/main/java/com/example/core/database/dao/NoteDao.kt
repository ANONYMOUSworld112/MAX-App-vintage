package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.core.database.entities.AiSuggestionEntity
import com.example.core.database.entities.NoteBookmarkEntity
import com.example.core.database.entities.NoteEntity
import com.example.core.database.entities.NoteKeyPointEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query(
        """
        SELECT * FROM notes
        WHERE is_archived = 0 AND trashed_at_ms IS NULL
        ORDER BY is_pinned DESC, created_at_ms DESC
        LIMIT :limit
        """
    )
    fun observeActiveNotes(limit: Int = 200): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT notes.* FROM notes
        JOIN notes_fts ON notes.rowid = notes_fts.rowid
        WHERE notes_fts MATCH :ftsQuery
          AND notes.is_archived = 0
          AND notes.trashed_at_ms IS NULL
        ORDER BY notes.is_pinned DESC, notes.created_at_ms DESC
        LIMIT :limit
        """
    )
    fun searchActiveNotesFts(ftsQuery: String, limit: Int = 150): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT notes.* FROM notes
        JOIN notes_fts ON notes.rowid = notes_fts.rowid
        WHERE notes_fts MATCH :ftsQuery
          AND notes.is_archived = 0
          AND notes.trashed_at_ms IS NULL
        ORDER BY notes.is_pinned DESC, notes.created_at_ms DESC
        LIMIT :limit
        """
    )
    suspend fun searchNotesFtsOnce(ftsQuery: String, limit: Int = 150): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE is_archived = 1 AND trashed_at_ms IS NULL ORDER BY updated_at_ms DESC")
    fun observeArchivedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE trashed_at_ms IS NOT NULL ORDER BY trashed_at_ms DESC")
    fun observeTrashedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    fun observeNoteById(noteId: String): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getNoteById(noteId: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE processing_state IN ('PROCESSING', 'NEEDS_NETWORK') AND trashed_at_ms IS NULL ORDER BY created_at_ms ASC")
    suspend fun getPendingAiNotes(): List<NoteEntity>

    @Query("SELECT COUNT(*) FROM notes WHERE is_archived = 0 AND trashed_at_ms IS NULL")
    fun observeActiveNoteCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notes WHERE processing_state IN ('PROCESSING', 'NEEDS_NETWORK', 'FAILED') AND trashed_at_ms IS NULL")
    fun observeUnprocessedCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(file_size_bytes), 0) FROM notes")
    fun observeTotalAudioBytes(): Flow<Long>

    @Query("SELECT tags_csv FROM notes WHERE trashed_at_ms IS NULL AND tags_csv != ''")
    fun observeAllTagsCsv(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNote(note: NoteEntity)

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("UPDATE notes SET is_pinned = :pinned, updated_at_ms = :nowMs WHERE id = :noteId")
    suspend fun setPinned(noteId: String, pinned: Boolean, nowMs: Long)

    @Query("UPDATE notes SET is_archived = :archived, updated_at_ms = :nowMs WHERE id = :noteId")
    suspend fun setArchived(noteId: String, archived: Boolean, nowMs: Long)

    @Query("UPDATE notes SET trashed_at_ms = :trashedAtMs, updated_at_ms = :nowMs WHERE id = :noteId")
    suspend fun setTrashedAt(noteId: String, trashedAtMs: Long?, nowMs: Long)

    @Query("UPDATE notes SET title = :title, tldr = :tldr, tags_csv = :tagsCsv, updated_at_ms = :nowMs WHERE id = :noteId")
    suspend fun updateSummaryOverlay(noteId: String, title: String, tldr: String, tagsCsv: String, nowMs: Long)

    @Query("UPDATE notes SET edited_transcript_json = :editedJson, transcript_plain = :plainText, updated_at_ms = :nowMs WHERE id = :noteId")
    suspend fun updateTranscriptOverlay(noteId: String, editedJson: String, plainText: String, nowMs: Long)

    @Query("UPDATE notes SET has_linked_action = :hasLink, updated_at_ms = :nowMs WHERE id = :noteId")
    suspend fun setHasLinkedAction(noteId: String, hasLink: Boolean, nowMs: Long)

    @Query("UPDATE notes SET processing_state = :state, processing_error = :error, updated_at_ms = :nowMs WHERE id = :noteId")
    suspend fun updateProcessingState(noteId: String, state: String, error: String?, nowMs: Long)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: String)

    @Query("SELECT * FROM notes WHERE trashed_at_ms IS NOT NULL AND trashed_at_ms < :cutoffMs")
    suspend fun getExpiredTrashedNotes(cutoffMs: Long): List<NoteEntity>

    // Bookmarks
    @Query("SELECT * FROM note_bookmarks WHERE note_id = :noteId ORDER BY timestamp_ms ASC")
    fun observeBookmarks(noteId: String): Flow<List<NoteBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarks(bookmarks: List<NoteBookmarkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: NoteBookmarkEntity)

    @Query("DELETE FROM note_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    // Key Points
    @Query("SELECT * FROM note_key_points WHERE note_id = :noteId ORDER BY sort_order ASC")
    fun observeKeyPoints(noteId: String): Flow<List<NoteKeyPointEntity>>

    @Query("DELETE FROM note_key_points WHERE note_id = :noteId")
    suspend fun deleteKeyPointsForNote(noteId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKeyPoints(points: List<NoteKeyPointEntity>)

    // AI Suggestions Inbox (Invariant I4: nothing created until accepted)
    @Query("SELECT * FROM ai_suggestions WHERE note_id = :noteId ORDER BY created_at_ms ASC")
    fun observeSuggestions(noteId: String): Flow<List<AiSuggestionEntity>>

    @Query("SELECT COUNT(*) FROM ai_suggestions WHERE status = 'PENDING'")
    fun observePendingSuggestionsCount(): Flow<Int>

    @Query("DELETE FROM ai_suggestions WHERE note_id = :noteId AND status = 'PENDING'")
    suspend fun deletePendingSuggestionsForNote(noteId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSuggestions(suggestions: List<AiSuggestionEntity>)

    @Query("UPDATE ai_suggestions SET status = :status, created_action_id = :actionId WHERE id = :id")
    suspend fun updateSuggestionStatus(id: String, status: String, actionId: String? = null)

    @Transaction
    suspend fun applyAiResult(
        note: NoteEntity,
        keyPoints: List<NoteKeyPointEntity>,
        suggestions: List<AiSuggestionEntity>,
    ) {
        updateNote(note)
        deleteKeyPointsForNote(note.id)
        if (keyPoints.isNotEmpty()) insertKeyPoints(keyPoints)
        deletePendingSuggestionsForNote(note.id)
        if (suggestions.isNotEmpty()) insertSuggestions(suggestions)
    }

    // Batch insert helper for tests/benchmarks
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotesBatch(notes: List<NoteEntity>)
}
