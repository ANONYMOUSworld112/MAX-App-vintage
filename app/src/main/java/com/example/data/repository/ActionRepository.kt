package com.example.data.repository

import com.example.core.database.dao.ActionDao
import com.example.core.database.dao.NoteDao
import com.example.core.database.entities.ActionItemEntity
import com.example.core.database.entities.CompletionHistoryEntity
import com.example.domain.models.ActionItem
import com.example.domain.models.ActionType
import com.example.domain.models.DismissChallenge
import com.example.domain.models.Priority
import com.example.domain.models.ReminderAlertMode
import com.example.domain.models.RepeatRule
import com.example.domain.models.SubtaskItem
import com.example.services.alarm_scheduler.AlarmScheduler
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.TimeUnit

class ActionRepository(
    private val actionDao: ActionDao,
    private val noteDao: NoteDao,
    private val alarmScheduler: AlarmScheduler,
) {
    fun observeAllActions(): Flow<List<ActionItem>> =
        actionDao.observeAllActions().map { list -> list.map { it.toDomain() } }

    fun observeOpenActions(): Flow<List<ActionItem>> =
        actionDao.observeOpenActions().map { list -> list.map { it.toDomain() } }

    fun observeActionsForNote(noteId: String): Flow<List<ActionItem>> =
        actionDao.observeActionsForNote(noteId).map { list -> list.map { it.toDomain() } }

    fun observeActionsInRange(startMs: Long, endMs: Long): Flow<List<ActionItem>> =
        actionDao.observeActionsInRange(startMs, endMs).map { list -> list.map { it.toDomain() } }

    fun observeCompletionHistory(): Flow<List<CompletionHistoryEntity>> =
        actionDao.observeCompletionHistory()

    fun observeCompletedCountInRange(startMs: Long, endMs: Long): Flow<Int> =
        actionDao.observeCompletedCountInRange(startMs, endMs)

    suspend fun getActionById(id: String): ActionItem? = withContext(Dispatchers.IO) {
        actionDao.getActionById(id)?.toDomain()
    }

    suspend fun createOrUpdateAction(
        id: String? = null,
        type: ActionType,
        title: String,
        notes: String = "",
        dueAtMs: Long? = null,
        repeatRule: RepeatRule = RepeatRule.NONE,
        priority: Priority = Priority.MEDIUM,
        isAlarmGrade: Boolean = false,
        dismissChallenge: DismissChallenge = DismissChallenge.TAP,
        sourceNoteId: String? = null,
        sourceNoteTitle: String? = null,
        sourceStartMs: Long = 0L,
        sourceEndMs: Long = 0L,
        alertMode: ReminderAlertMode = ReminderAlertMode.DEFAULT,
        customSoundUri: String? = null,
        customSoundTitle: String? = null,
        spokenText: String = "",
        subtasks: List<SubtaskItem>? = null,
    ): String = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val actionId = id ?: UUID.randomUUID().toString()
        val existing = id?.let { actionDao.getActionById(it) }

        val entity = ActionItemEntity(
            id = actionId,
            itemType = type.name,
            title = title.trim().ifBlank { "Untitled action" },
            notes = notes.trim(),
            dueAtMs = dueAtMs,
            repeatRule = repeatRule.name,
            priority = priority.name,
            isAlarmGrade = isAlarmGrade,
            dismissChallenge = dismissChallenge.name,
            isCompleted = existing?.isCompleted ?: false,
            completedAtMs = existing?.completedAtMs,
            sourceNoteId = sourceNoteId ?: existing?.sourceNoteId,
            sourceNoteTitle = sourceNoteTitle ?: existing?.sourceNoteTitle,
            sourceStartMs = if (sourceNoteId != null) sourceStartMs else (existing?.sourceStartMs ?: 0L),
            sourceEndMs = if (sourceNoteId != null) sourceEndMs else (existing?.sourceEndMs ?: 0L),
            sourceNoteDeleted = existing?.sourceNoteDeleted ?: false,
            alertMode = alertMode.name,
            customSoundUri = customSoundUri?.takeIf { it.isNotBlank() },
            customSoundTitle = customSoundTitle?.takeIf { it.isNotBlank() },
            spokenText = spokenText.trim(),
            subtasksJson = subtasks?.let(::encodeSubtasks) ?: existing?.subtasksJson ?: "[]",
            createdAtMs = existing?.createdAtMs ?: nowMs,
            updatedAtMs = nowMs,
        )
        actionDao.insertAction(entity)

        if (entity.sourceNoteId != null && !entity.sourceNoteDeleted) {
            noteDao.setHasLinkedAction(entity.sourceNoteId, true, nowMs)
        }

        // Route ALL alarms exclusively through centralized AlarmScheduler (Invariant I6)
        if (entity.isAlarmGrade && !entity.isCompleted && entity.dueAtMs != null && entity.dueAtMs > nowMs) {
            alarmScheduler.scheduleForAction(entity.id, entity.dueAtMs)
        } else {
            alarmScheduler.cancelForAction(entity.id)
        }

        actionId
    }

    /**
     * Completes or reopens an action item.
     * Invariant I2: Never modifies or deletes its linked Idea Vault note!
     */
    suspend fun setCompleted(actionId: String, completed: Boolean) = withContext(Dispatchers.IO) {
        val entity = actionDao.getActionById(actionId) ?: return@withContext
        val nowMs = System.currentTimeMillis()
        val updated = entity.copy(
            isCompleted = completed,
            completedAtMs = if (completed) nowMs else null,
            updatedAtMs = nowMs,
        )
        actionDao.updateAction(updated)

        if (completed) {
            alarmScheduler.markCompleted(actionId)
            actionDao.insertCompletionHistory(
                CompletionHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    actionId = actionId,
                    titleSnapshot = entity.title,
                    itemType = entity.itemType,
                    hadSourceNote = entity.sourceNoteId != null,
                    completedAtMs = nowMs,
                )
            )
            // Handle recurring items cleanly
            val repeat = RepeatRule.fromRaw(entity.repeatRule)
            val due = entity.dueAtMs
            if (repeat != RepeatRule.NONE && due != null) {
                val nextDue = computeNextOccurrence(due, repeat, nowMs)
                createOrUpdateAction(
                    type = ActionType.fromRaw(entity.itemType),
                    title = entity.title,
                    notes = entity.notes,
                    dueAtMs = nextDue,
                    repeatRule = repeat,
                    priority = Priority.fromRaw(entity.priority),
                    isAlarmGrade = entity.isAlarmGrade,
                    dismissChallenge = DismissChallenge.fromRaw(entity.dismissChallenge),
                    sourceNoteId = if (entity.sourceNoteDeleted) null else entity.sourceNoteId,
                    sourceNoteTitle = entity.sourceNoteTitle,
                    sourceStartMs = entity.sourceStartMs,
                    sourceEndMs = entity.sourceEndMs,
                    alertMode = ReminderAlertMode.fromRaw(entity.alertMode),
                    customSoundUri = entity.customSoundUri,
                    customSoundTitle = entity.customSoundTitle,
                    spokenText = entity.spokenText,
                    subtasks = decodeSubtasks(entity.subtasksJson).map { it.copy(isDone = false) },
                )
            }
        } else if (updated.isAlarmGrade && updated.dueAtMs != null && updated.dueAtMs > nowMs) {
            alarmScheduler.scheduleForAction(updated.id, updated.dueAtMs)
        }
    }

    suspend fun toggleSubtask(actionId: String, subtaskId: String) = withContext(Dispatchers.IO) {
        val entity = actionDao.getActionById(actionId) ?: return@withContext
        val updatedList = decodeSubtasks(entity.subtasksJson).map { sub ->
            if (sub.id == subtaskId) sub.copy(isDone = !sub.isDone) else sub
        }
        actionDao.updateAction(
            entity.copy(
                subtasksJson = encodeSubtasks(updatedList),
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun rescheduleToTomorrow(actionId: String) = withContext(Dispatchers.IO) {
        val entity = actionDao.getActionById(actionId) ?: return@withContext
        val base = entity.dueAtMs ?: System.currentTimeMillis()
        val newDue = maxOf(base + TimeUnit.DAYS.toMillis(1), System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1))
        val nowMs = System.currentTimeMillis()
        actionDao.updateDueAt(actionId, newDue, nowMs)
        if (entity.isAlarmGrade && !entity.isCompleted) {
            alarmScheduler.scheduleForAction(actionId, newDue)
        }
    }

    /**
     * Deletes an action item. Invariant I2: Source Vault note remains completely untouched.
     */
    suspend fun deleteAction(actionId: String) = withContext(Dispatchers.IO) {
        val entity = actionDao.getActionById(actionId) ?: return@withContext
        alarmScheduler.cancelForAction(actionId)
        actionDao.deleteActionById(actionId)
        if (entity.sourceNoteId != null && actionDao.countActionsForNote(entity.sourceNoteId) == 0) {
            noteDao.setHasLinkedAction(entity.sourceNoteId, false, System.currentTimeMillis())
        }
    }

    private fun computeNextOccurrence(baseDueMs: Long, rule: RepeatRule, nowMs: Long): Long {
        var next = baseDueMs
        val stepDays = when (rule) {
            RepeatRule.DAILY -> 1L
            RepeatRule.WEEKDAYS -> 1L
            RepeatRule.WEEKLY -> 7L
            RepeatRule.NONE -> 0L
        }
        if (stepDays == 0L) return baseDueMs
        while (next <= nowMs) {
            next += TimeUnit.DAYS.toMillis(stepDays)
        }
        if (rule == RepeatRule.WEEKDAYS) {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = next }
            while (cal.get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.SATURDAY ||
                cal.get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.SUNDAY
            ) {
                cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
            }
            next = cal.timeInMillis
        }
        return next
    }

    private fun ActionItemEntity.toDomain() = ActionItem(
        id = id,
        type = ActionType.fromRaw(itemType),
        title = title,
        notes = notes,
        dueAtMs = dueAtMs,
        repeatRule = RepeatRule.fromRaw(repeatRule),
        priority = Priority.fromRaw(priority),
        isAlarmGrade = isAlarmGrade,
        dismissChallenge = DismissChallenge.fromRaw(dismissChallenge),
        isCompleted = isCompleted,
        completedAtMs = completedAtMs,
        sourceNoteId = sourceNoteId,
        sourceNoteTitle = sourceNoteTitle,
        sourceStartMs = sourceStartMs,
        sourceEndMs = sourceEndMs,
        sourceNoteDeleted = sourceNoteDeleted,
        alertMode = ReminderAlertMode.fromRaw(alertMode),
        customSoundUri = customSoundUri,
        customSoundTitle = customSoundTitle,
        spokenText = spokenText,
        subtasks = decodeSubtasks(subtasksJson),
        createdAtMs = createdAtMs,
    )

    companion object {
        fun encodeSubtasks(subtasks: List<SubtaskItem>): String {
            val arr = JSONArray()
            subtasks
                .map { it.copy(title = it.title.trim()) }
                .filter { it.title.isNotEmpty() }
                .forEach { item ->
                    val obj = JSONObject()
                    obj.put("id", item.id.ifBlank { UUID.randomUUID().toString() })
                    obj.put("title", item.title)
                    obj.put("isDone", item.isDone)
                    arr.put(obj)
                }
            return arr.toString()
        }

        fun decodeSubtasks(json: String?): List<SubtaskItem> {
            if (json.isNullOrBlank() || json == "[]") return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val title = obj.optString("title").trim()
                        if (title.isEmpty()) continue
                        add(
                            SubtaskItem(
                                id = obj.optString("id").ifBlank { "sub_$i" },
                                title = title,
                                isDone = obj.optBoolean("isDone", false),
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
