package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.database.entities.ActionItemEntity
import com.example.core.database.entities.AlarmRecordEntity
import com.example.core.database.entities.CompletionHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActionDao {
    @Query("SELECT * FROM action_items WHERE id != 'max_diagnostic_test_alarm' ORDER BY is_completed ASC, COALESCE(due_at_ms, 9223372036854775807) ASC, created_at_ms DESC")
    fun observeAllActions(): Flow<List<ActionItemEntity>>

    @Query("SELECT * FROM action_items WHERE is_completed = 0 AND id != 'max_diagnostic_test_alarm' ORDER BY COALESCE(due_at_ms, 9223372036854775807) ASC")
    fun observeOpenActions(): Flow<List<ActionItemEntity>>

    @Query("SELECT * FROM action_items WHERE source_note_id = :noteId ORDER BY created_at_ms DESC")
    fun observeActionsForNote(noteId: String): Flow<List<ActionItemEntity>>

    @Query("SELECT * FROM action_items WHERE id = :id LIMIT 1")
    fun observeActionById(id: String): Flow<ActionItemEntity?>

    @Query("SELECT * FROM action_items WHERE id = :id LIMIT 1")
    suspend fun getActionById(id: String): ActionItemEntity?

    @Query("SELECT COUNT(*) FROM action_items WHERE source_note_id = :noteId")
    suspend fun countActionsForNote(noteId: String): Int

    @Query("SELECT * FROM action_items WHERE due_at_ms BETWEEN :startMs AND :endMs AND id != 'max_diagnostic_test_alarm' ORDER BY due_at_ms ASC")
    fun observeActionsInRange(startMs: Long, endMs: Long): Flow<List<ActionItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAction(action: ActionItemEntity)

    @Update
    suspend fun updateAction(action: ActionItemEntity)

    @Query("DELETE FROM action_items WHERE id = :id")
    suspend fun deleteActionById(id: String)

    // Invariant I3: Mark linked reminders as Original deleted instead of cascading delete
    @Query("UPDATE action_items SET source_note_deleted = 1, updated_at_ms = :nowMs WHERE source_note_id = :noteId")
    suspend fun markSourceNoteDeleted(noteId: String, nowMs: Long)

    @Query("UPDATE action_items SET due_at_ms = :newDueAtMs, updated_at_ms = :nowMs WHERE id = :id")
    suspend fun updateDueAt(id: String, newDueAtMs: Long, nowMs: Long)

    // Alarm single source-of-truth (Invariant I6)
    @Query("SELECT * FROM alarm_records WHERE action_id = :actionId LIMIT 1")
    suspend fun getAlarmByActionId(actionId: String): AlarmRecordEntity?

    @Query("SELECT * FROM alarm_records WHERE id = :alarmId LIMIT 1")
    suspend fun getAlarmById(alarmId: String): AlarmRecordEntity?

    @Query("SELECT * FROM alarm_records WHERE status IN ('SCHEDULED', 'SNOOZED') ORDER BY trigger_at_ms ASC")
    suspend fun getActiveAlarms(): List<AlarmRecordEntity>

    @Query("SELECT * FROM alarm_records WHERE status IN ('SCHEDULED', 'SNOOZED') ORDER BY trigger_at_ms ASC")
    fun observeActiveAlarms(): Flow<List<AlarmRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(alarm: AlarmRecordEntity)

    @Query("UPDATE alarm_records SET status = :status WHERE id = :alarmId")
    suspend fun updateAlarmStatus(alarmId: String, status: String)

    @Query("DELETE FROM alarm_records WHERE action_id = :actionId")
    suspend fun deleteAlarmByActionId(actionId: String)

    // Completion history
    @Query("SELECT * FROM completion_history ORDER BY completed_at_ms DESC LIMIT 200")
    fun observeCompletionHistory(): Flow<List<CompletionHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletionHistory(entry: CompletionHistoryEntity)

    @Query("SELECT COUNT(*) FROM completion_history WHERE completed_at_ms BETWEEN :startMs AND :endMs")
    fun observeCompletedCountInRange(startMs: Long, endMs: Long): Flow<Int>
}
