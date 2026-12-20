package com.example.data.repository

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.core.audio.AudioStorageManager
import com.example.core.common.MaxConstants
import com.example.core.common.TimeFormatters
import com.example.core.database.dao.ActionDao
import com.example.core.database.dao.NoteDao
import com.example.core.database.entities.AiSuggestionEntity
import com.example.core.database.entities.NoteBookmarkEntity
import com.example.core.database.entities.NoteEntity
import com.example.core.database.entities.NoteKeyPointEntity
import com.example.domain.models.ActionType
import com.example.domain.models.AiSuggestionItem
import com.example.domain.models.BookmarkItem
import com.example.domain.models.KeyPointItem
import com.example.domain.models.ProcessingState
import com.example.domain.models.SuggestionStatus
import com.example.domain.models.TranscriptSegment
import com.example.domain.models.ValidatedAiNoteResult
import com.example.domain.models.VaultNote
import com.example.domain.validation.AiResponseValidator
import com.example.services.ai_processing.MaxAiProcessingWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

class NoteRepository(
    private val context: Context,
    private val noteDao: NoteDao,
    private val actionDao: ActionDao,
    private val storageManager: AudioStorageManager,
) {
    fun observeActiveNotes(limit: Int = 200): Flow<List<VaultNote>> =
        noteDao.observeActiveNotes(limit).map { list -> list.map { it.toDomain() } }

    fun searchActiveNotes(rawQuery: String, limit: Int = 150): Flow<List<VaultNote>> {
        val fts = buildFtsQuery(rawQuery)
        return if (fts.isBlank()) {
            observeActiveNotes(limit)
        } else {
            noteDao.searchActiveNotesFts(fts, limit).map { list -> list.map { it.toDomain() } }
        }
    }

    suspend fun searchNotesFtsOnce(rawQuery: String, limit: Int = 150): List<VaultNote> =
        withContext(Dispatchers.IO) {
            val fts = buildFtsQuery(rawQuery)
            if (fts.isBlank()) emptyList()
            else noteDao.searchNotesFtsOnce(fts, limit).map { it.toDomain() }
        }

    fun observeArchivedNotes(): Flow<List<VaultNote>> =
        noteDao.observeArchivedNotes().map { list -> list.map { it.toDomain() } }

    fun observeTrashedNotes(): Flow<List<VaultNote>> =
        noteDao.observeTrashedNotes().map { list -> list.map { it.toDomain() } }

    fun observeNoteById(noteId: String): Flow<VaultNote?> =
        noteDao.observeNoteById(noteId).map { it?.toDomain() }

    suspend fun getNoteById(noteId: String): VaultNote? = withContext(Dispatchers.IO) {
        noteDao.getNoteById(noteId)?.toDomain()
    }

    suspend fun getNoteEntity(noteId: String): NoteEntity? = withContext(Dispatchers.IO) {
        noteDao.getNoteById(noteId)
    }

    fun observeActiveNoteCount(): Flow<Int> = noteDao.observeActiveNoteCount()
    fun observeUnprocessedCount(): Flow<Int> = noteDao.observeUnprocessedCount()
    fun observePendingSuggestionsCount(): Flow<Int> = noteDao.observePendingSuggestionsCount()
    fun observeTotalAudioBytes(): Flow<Long> = noteDao.observeTotalAudioBytes()

    fun observeAllTags(): Flow<List<String>> = noteDao.observeAllTagsCsv().map { rows ->
        rows.flatMap { csv -> csv.split(',').map { it.trim() } }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    fun observeBookmarks(noteId: String): Flow<List<BookmarkItem>> =
        noteDao.observeBookmarks(noteId).map { list ->
            list.map { BookmarkItem(it.id, it.noteId, it.timestampMs, it.label) }
        }

    fun observeKeyPoints(noteId: String): Flow<List<KeyPointItem>> =
        noteDao.observeKeyPoints(noteId).map { list ->
            list.map { KeyPointItem(it.id, it.noteId, it.text, it.timestampMs) }
        }

    fun observeSuggestions(noteId: String): Flow<List<AiSuggestionItem>> =
        noteDao.observeSuggestions(noteId).map { list ->
            list.map {
                AiSuggestionItem(
                    id = it.id,
                    noteId = it.noteId,
                    kind = ActionType.fromRaw(it.kind),
                    title = it.title,
                    parsedDueAtMs = it.parsedDueAtMs,
                    timeExpression = it.timeExpression,
                    sourceStartMs = it.sourceStartMs,
                    sourceEndMs = it.sourceEndMs,
                    status = runCatching { SuggestionStatus.valueOf(it.status) }
                        .getOrDefault(SuggestionStatus.PENDING),
                    createdActionId = it.createdActionId,
                )
            }
        }

    /**
     * Immediate save after Stop (spec C8 & C9). Never blocks on network/AI.
     */
    suspend fun saveRecordedNote(
        audioFile: File,
        durationMs: Long,
        waveformSamples: List<Float>,
        bookmarkTimestampsMs: List<Long>,
        launchRoute: String,
        initialState: ProcessingState,
    ): String = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val title = "Voice note · ${TimeFormatters.formatDateTime(nowMs)}"
        val entity = NoteEntity(
            id = id,
            title = title,
            audioPath = audioFile.absolutePath,
            durationMs = durationMs,
            fileSizeBytes = audioFile.length(),
            createdAtMs = nowMs,
            updatedAtMs = nowMs,
            processingState = initialState.name,
            waveformJson = AiResponseValidator.floatsToJson(waveformSamples.takeLast(80)),
            launchRoute = launchRoute,
        )
        noteDao.insertNote(entity)

        if (bookmarkTimestampsMs.isNotEmpty()) {
            val bookmarks = bookmarkTimestampsMs.mapIndexed { idx, ts ->
                NoteBookmarkEntity(
                    id = UUID.randomUUID().toString(),
                    noteId = id,
                    timestampMs = ts.coerceIn(0L, durationMs),
                    label = "Moment ${idx + 1}",
                    createdAtMs = nowMs,
                )
            }
            noteDao.insertBookmarks(bookmarks)
        }

        if (initialState == ProcessingState.PROCESSING || initialState == ProcessingState.NEEDS_NETWORK) {
            enqueueAiProcessing(id, forceRegenerate = false)
        }
        id
    }

    /**
     * Saves a synthesized Deep Research report directly into the Idea Vault (searchable via FTS4).
     */
    suspend fun saveResearchNote(
        title: String,
        tldr: String,
        bodyText: String,
        tags: List<String> = listOf("research"),
    ): String = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val entity = NoteEntity(
            id = id,
            title = title.trim().ifBlank { "Research Brief" }.take(120),
            audioPath = "",
            durationMs = 0L,
            fileSizeBytes = 0L,
            createdAtMs = nowMs,
            updatedAtMs = nowMs,
            processingState = ProcessingState.COMPLETED.name,
            tldr = tldr.trim().take(360),
            transcriptPlain = bodyText.trim(),
            tagsCsv = tags.take(3).joinToString(","),
            launchRoute = "AI_RESEARCH",
        )
        noteDao.insertNote(entity)
        id
    }

    /**
     * Saves an extracted Live Voice conversation transcript alongside its structured summary.
     */
    suspend fun saveVoiceSessionNote(
        title: String,
        tldr: String,
        segments: List<TranscriptSegment>,
        keyPoints: List<String>,
        tags: List<String> = listOf("live-voice"),
    ): String = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val plainText = segments.joinToString("\n") { it.text }
        val entity = NoteEntity(
            id = id,
            title = title.trim().ifBlank { "Live Voice · ${TimeFormatters.formatDateTime(nowMs)}" }.take(120),
            audioPath = "",
            durationMs = 0L,
            fileSizeBytes = 0L,
            createdAtMs = nowMs,
            updatedAtMs = nowMs,
            processingState = ProcessingState.COMPLETED.name,
            tldr = tldr.trim().take(400),
            originalAsrJson = AiResponseValidator.segmentsToJson(segments),
            transcriptPlain = plainText,
            tagsCsv = tags.distinct().take(3).joinToString(","),
            launchRoute = "LIVE_VOICE",
        )
        val kpEntities = keyPoints.mapIndexed { idx, text ->
            NoteKeyPointEntity(
                id = UUID.randomUUID().toString(),
                noteId = id,
                text = text.trim(),
                timestampMs = 0L,
                sortOrder = idx,
            )
        }
        noteDao.insertNote(entity)
        if (kpEntities.isNotEmpty()) {
            noteDao.applyAiResult(entity, kpEntities, emptyList())
        }
        id
    }

    fun enqueueAiProcessing(noteId: String, forceRegenerate: Boolean = false) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<MaxAiProcessingWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    MaxAiProcessingWorker.KEY_NOTE_ID to noteId,
                    MaxAiProcessingWorker.KEY_FORCE_REGENERATE to forceRegenerate,
                )
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("ai_note_$noteId", ExistingWorkPolicy.REPLACE, request)
    }

    suspend fun applyAiResult(noteId: String, result: ValidatedAiNoteResult) =
        withContext(Dispatchers.IO) {
            val current = noteDao.getNoteById(noteId) ?: return@withContext
            val nowMs = System.currentTimeMillis()
            val plainTranscript = result.segments.joinToString(" ") { it.text }
            val updated = current.copy(
                title = result.title,
                tldr = result.tldr,
                decisionsJson = AiResponseValidator.stringListToJson(result.decisions),
                openQuestionsJson = AiResponseValidator.stringListToJson(result.openQuestions),
                tagsCsv = result.tags.take(3).joinToString(","),
                // Original ASR ground truth is stored separately (Invariant I1)
                originalAsrJson = AiResponseValidator.segmentsToJson(result.segments),
                transcriptPlain = plainTranscript,
                processingState = ProcessingState.COMPLETED.name,
                processingError = null,
                updatedAtMs = nowMs,
            )

            val keyPoints = result.keyPoints.mapIndexed { idx, kp ->
                NoteKeyPointEntity(
                    id = UUID.randomUUID().toString(),
                    noteId = noteId,
                    text = kp.text,
                    timestampMs = kp.timestampMs,
                    sortOrder = idx,
                )
            }

            val suggestions = result.suggestions.map { sug ->
                AiSuggestionEntity(
                    id = UUID.randomUUID().toString(),
                    noteId = noteId,
                    kind = sug.kind.name,
                    title = sug.title,
                    parsedDueAtMs = sug.parsedDueAtMs,
                    timeExpression = sug.timeExpression,
                    sourceStartMs = sug.sourceStartMs,
                    sourceEndMs = sug.sourceEndMs,
                    status = SuggestionStatus.PENDING.name,
                    createdAtMs = nowMs,
                )
            }

            noteDao.applyAiResult(updated, keyPoints, suggestions)
        }

    suspend fun updateProcessingState(noteId: String, state: ProcessingState, error: String? = null) =
        withContext(Dispatchers.IO) {
            noteDao.updateProcessingState(noteId, state.name, error, System.currentTimeMillis())
        }

    suspend fun setPinned(noteId: String, pinned: Boolean) = withContext(Dispatchers.IO) {
        noteDao.setPinned(noteId, pinned, System.currentTimeMillis())
    }

    suspend fun setArchived(noteId: String, archived: Boolean) = withContext(Dispatchers.IO) {
        noteDao.setArchived(noteId, archived, System.currentTimeMillis())
    }

    suspend fun moveToTrash(noteId: String) = withContext(Dispatchers.IO) {
        noteDao.setTrashedAt(noteId, System.currentTimeMillis(), System.currentTimeMillis())
    }

    suspend fun restoreFromTrash(noteId: String) = withContext(Dispatchers.IO) {
        noteDao.setTrashedAt(noteId, null, System.currentTimeMillis())
    }

    /**
     * Permanently deletes local audio, transcript, summary, and suggestions.
     * Invariant I3: Linked reminders KEEP working and display "Original deleted".
     */
    suspend fun deleteNotePermanently(noteId: String) = withContext(Dispatchers.IO) {
        val note = noteDao.getNoteById(noteId) ?: return@withContext
        val nowMs = System.currentTimeMillis()
        actionDao.markSourceNoteDeleted(noteId, nowMs)
        noteDao.deleteNoteById(noteId)
        storageManager.deleteFileSafely(note.audioPath)
    }

    suspend fun purgeExpiredTrash() = withContext(Dispatchers.IO) {
        val cutoffMs = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(MaxConstants.TRASH_RETENTION_DAYS)
        val expired = noteDao.getExpiredTrashedNotes(cutoffMs)
        for (note in expired) {
            deleteNotePermanently(note.id)
        }
    }

    suspend fun updateSummaryOverlay(noteId: String, title: String, tldr: String, tags: List<String>) =
        withContext(Dispatchers.IO) {
            val cleanTags = tags.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(3)
            noteDao.updateSummaryOverlay(
                noteId = noteId,
                title = title.trim().ifBlank { "Untitled note" },
                tldr = tldr.trim(),
                tagsCsv = cleanTags.joinToString(","),
                nowMs = System.currentTimeMillis(),
            )
        }

    /**
     * Saves user transcript edit as an overlay while preserving original_asr_json (Invariant I1, V4).
     */
    suspend fun editTranscriptSegment(noteId: String, segmentIndex: Int, newText: String) =
        withContext(Dispatchers.IO) {
            val entity = noteDao.getNoteById(noteId) ?: return@withContext
            val baseSegments = AiResponseValidator.segmentsFromJson(
                entity.editedTranscriptJson ?: entity.originalAsrJson
            ).toMutableList()
            if (segmentIndex !in baseSegments.indices) return@withContext
            val original = baseSegments[segmentIndex]
            baseSegments[segmentIndex] = original.copy(text = newText.trim())
            val plain = baseSegments.joinToString(" ") { it.text }
            noteDao.updateTranscriptOverlay(
                noteId = noteId,
                editedJson = AiResponseValidator.segmentsToJson(baseSegments),
                plainText = plain,
                nowMs = System.currentTimeMillis(),
            )
        }

    suspend fun addBookmark(noteId: String, timestampMs: Long, label: String = "Bookmark") =
        withContext(Dispatchers.IO) {
            noteDao.insertBookmark(
                NoteBookmarkEntity(
                    id = UUID.randomUUID().toString(),
                    noteId = noteId,
                    timestampMs = timestampMs.coerceAtLeast(0L),
                    label = label.trim().ifBlank { "Bookmark" },
                    createdAtMs = System.currentTimeMillis(),
                )
            )
        }

    suspend fun markSuggestionStatus(suggestionId: String, status: SuggestionStatus, actionId: String? = null) =
        withContext(Dispatchers.IO) {
            noteDao.updateSuggestionStatus(suggestionId, status.name, actionId)
        }

    suspend fun recoverOrphanedAudioFiles() = withContext(Dispatchers.IO) {
        val active = noteDao.getPendingAiNotes().map { it.audioPath }.toMutableSet()
        // Query a broad set safely by checking known files via storage
        // Only recover files older than 30s so active recordings are untouched
        val thresholdMs = System.currentTimeMillis() - 30_000L
        val orphans = storageManager.findOrphanedRecordings(active).filter { it.lastModified() < thresholdMs }
        for (file in orphans) {
            // Rough duration estimate for 32 kbps CBR ADTS (4000 bytes/sec)
            val estDurationMs = (file.length() * 1_000L / 4_000L).coerceAtLeast(1_500L)
            val id = UUID.randomUUID().toString()
            noteDao.insertNote(
                NoteEntity(
                    id = id,
                    title = "Recovered recording",
                    audioPath = file.absolutePath,
                    durationMs = estDurationMs,
                    fileSizeBytes = file.length(),
                    createdAtMs = file.lastModified(),
                    updatedAtMs = System.currentTimeMillis(),
                    processingState = ProcessingState.NEEDS_NETWORK.name,
                    launchRoute = "RECOVERY",
                )
            )
            active.add(file.absolutePath)
        }
    }

    private fun buildFtsQuery(raw: String): String {
        val tokens = raw.trim()
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        return tokens.joinToString(" ") { "$it*" }
    }

    private fun NoteEntity.toDomain(): VaultNote {
        val original = AiResponseValidator.segmentsFromJson(originalAsrJson)
        val active = if (!editedTranscriptJson.isNullOrBlank()) {
            AiResponseValidator.segmentsFromJson(editedTranscriptJson)
        } else {
            original
        }
        return VaultNote(
            id = id,
            title = title,
            audioPath = audioPath,
            durationMs = durationMs,
            fileSizeBytes = fileSizeBytes,
            createdAtMs = createdAtMs,
            updatedAtMs = updatedAtMs,
            state = ProcessingState.fromRaw(processingState),
            processingError = processingError,
            isPinned = isPinned,
            isArchived = isArchived,
            trashedAtMs = trashedAtMs,
            tldr = tldr,
            decisions = AiResponseValidator.stringListFromJson(decisionsJson),
            openQuestions = AiResponseValidator.stringListFromJson(openQuestionsJson),
            tags = tagsCsv.split(',').map { it.trim() }.filter { it.isNotBlank() },
            originalSegments = original,
            activeSegments = active,
            waveformSamples = AiResponseValidator.floatsFromJson(waveformJson),
            hasLinkedAction = hasLinkedAction,
            launchRoute = launchRoute,
        )
    }
}
