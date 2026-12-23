package com.example.data.repository

import com.example.core.common.TimeFormatters
import com.example.core.datastore.MaxPreferencesRepository
import com.example.core.datastore.ReplyLanguage
import com.example.core.datastore.ThemeMode
import com.example.core.memory.MaxMemoryEngine
import com.example.core.memory.SaveMemoryResult
import com.example.domain.models.ActionItem
import com.example.domain.models.ActionType
import com.example.domain.models.Priority
import com.example.domain.models.RepeatRule
import com.example.domain.models.SubtaskItem
import com.example.domain.models.VaultNote
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class ExecutedCommandResult(
    val tool: String,
    val summary: String,
    val ok: Boolean,
)

data class PendingCommandConfirmation(
    val id: String = UUID.randomUUID().toString(),
    val tool: String,
    val label: String,
    val rawJson: String,
)

data class AppCommandChatOutcome(
    val reply: String,
    val executedCommands: List<ExecutedCommandResult>,
    val modelLabel: String,
    val usedCustomKey: Boolean,
    val pendingConfirmations: List<PendingCommandConfirmation> = emptyList(),
)

/**
 * Gives MAX full read/write visibility over the entire app (tasks, reminders, alarms,
 * Idea Vault notes, focus sessions, isolated personality memories, and preferences)
 * and safely executes validated commands returned by Gemini — supporting both the user's
 * custom Gemini API key (DirectGeminiApiClient) and built-in Firebase AI Logic.
 */
class MaxAppCommandEngine(
    private val actionRepository: ActionRepository,
    private val noteRepository: NoteRepository,
    private val focusRepository: FocusRepository,
    private val memoryEngine: MaxMemoryEngine,
    private val preferencesRepository: MaxPreferencesRepository,
) {
    private val undoOpsLock = Any()
    private var lastUndoSteps: List<suspend () -> Unit> = emptyList()
    private val _lastUndoDescription = MutableStateFlow<String?>(null)
    val lastUndoDescription: StateFlow<String?> = _lastUndoDescription.asStateFlow()

    suspend fun undoLastTurn(): Result<String> = withContext(Dispatchers.IO) {
        val steps: List<suspend () -> Unit>
        val label: String?
        synchronized(undoOpsLock) {
            steps = lastUndoSteps
            label = _lastUndoDescription.value
            lastUndoSteps = emptyList()
            _lastUndoDescription.value = null
        }
        if (steps.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Nothing to undo."))
        }
        runCatching {
            steps.asReversed().forEach { it.invoke() }
            "Undid: ${label ?: "last AI action"}"
        }
    }

    suspend fun confirmPendingCommands(
        items: List<PendingCommandConfirmation>,
        activeProfileId: String,
    ): List<ExecutedCommandResult> = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext emptyList()
        val allActions = actionRepository.observeAllActions().first()
        val allNotes = noteRepository.observeActiveNotes(200).first() +
            noteRepository.observeArchivedNotes().first() +
            noteRepository.observeTrashedNotes().first()
        val results = mutableListOf<ExecutedCommandResult>()
        val undoSteps = mutableListOf<suspend () -> Unit>()
        for (item in items) {
            val obj = runCatching { JSONObject(item.rawJson) }.getOrNull() ?: continue
            val result = runCatching {
                executeSingleCommand(
                    action = item.tool,
                    cmd = obj,
                    allActions = allActions,
                    allNotes = allNotes,
                    activeProfileId = activeProfileId,
                    undoCollector = undoSteps,
                )
            }.getOrElse { e ->
                ExecutedCommandResult(item.tool, "Failed (${item.tool}): ${e.localizedMessage ?: "error"}", false)
            }
            results.add(result)
        }
        if (undoSteps.isNotEmpty()) {
            synchronized(undoOpsLock) {
                lastUndoSteps = undoSteps
                _lastUndoDescription.value = results.firstOrNull { it.ok }?.summary ?: "confirmed action"
            }
        }
        results
    }

    suspend fun draftMorningAgenda(
        activeProfileId: String,
        replyLanguage: ReplyLanguage,
        isEvening: Boolean,
    ): Result<String> = withContext(Dispatchers.IO) {
        val kind = if (isEvening) "evening shutdown wrap-up and tomorrow's starter plan" else "morning briefing and prioritized time-blocked agenda"
        val prompt = "Draft a crisp, actionable $kind using my real open tasks, overdue items, focus goal, and recent notes. Keep it under 180 words with clear time suggestions and zero fluff. Do not modify any tasks."
        runCommandTurn(
            history = emptyList(),
            userMessage = prompt,
            activeProfileId = activeProfileId,
            replyLanguage = replyLanguage,
        ).map { it.reply }
    }

    suspend fun runCommandTurn(
        history: List<AssistantChatTurn>,
        userMessage: String,
        activeProfileId: String,
        replyLanguage: ReplyLanguage,
        overrideCustomKey: String? = null,
        overrideModelId: String? = null,
    ): Result<AppCommandChatOutcome> = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.getSnapshot()
        val storedKey = prefs.decryptedCustomGeminiApiKey()
        val activeKey = overrideCustomKey?.trim()?.takeIf { it.isNotBlank() }
            ?: if (prefs.useCustomGeminiApiKey) storedKey else ""
        val useCustom = activeKey.isNotBlank()
        val modelId = overrideModelId?.trim()?.takeIf { it.isNotBlank() } ?: prefs.customGeminiModel

        val snapshot = buildFullAppContextSnapshot(activeProfileId)
        val systemPrompt = buildCommandSystemInstruction(
            appSnapshot = snapshot,
            activeProfileId = activeProfileId,
            replyLanguage = replyLanguage,
        )

        if (useCustom) {
            val res = DirectGeminiApiClient.sendCommandChat(
                rawApiKey = activeKey,
                modelId = modelId,
                systemInstruction = systemPrompt,
                history = history,
                userMessage = userMessage,
            )
            return@withContext res.map { parsed ->
                val (executed, pending) = executeCommands(parsed.commandsJson, activeProfileId)
                AppCommandChatOutcome(
                    reply = parsed.reply,
                    executedCommands = executed,
                    modelLabel = "${parsed.modelUsed} (API Key)",
                    usedCustomKey = true,
                    pendingConfirmations = pending,
                )
            }
        }

        // Built-in Firebase AI Logic fallback when no custom API key is active
        return@withContext try {
            val primary = Firebase.ai.generativeModel(
                modelName = "gemini-4-hydrogen",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    maxOutputTokens = 4096
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                },
                systemInstruction = content { text(systemPrompt) },
            )
            val fallback = Firebase.ai.generativeModel(
                modelName = "gemini-3.5-flash-lite",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    maxOutputTokens = 4096
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                },
                systemInstruction = content { text(systemPrompt) },
            )
            val histContents = history.takeLast(12).map { turn ->
                content(role = if (turn.role == "model") "model" else "user") { text(turn.text) }
            }
            val (rawText, usedLabel) = try {
                val out = withTimeout(25_000L) {
                    val chat = primary.startChat(history = histContents)
                    val sb = StringBuilder()
                    chat.sendMessageStream(userMessage).collect { chunk ->
                        chunk.text?.let(sb::append)
                    }
                    sb.toString()
                }
                out to "MAX Command"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val out = withTimeout(35_000L) {
                    val chat = fallback.startChat(history = histContents)
                    val sb = StringBuilder()
                    chat.sendMessageStream(userMessage).collect { chunk ->
                        chunk.text?.let(sb::append)
                    }
                    sb.toString()
                }
                out to "Flash-Lite Command"
            }

            if (rawText.isBlank()) {
                Result.failure(IllegalStateException("AI returned an empty response."))
            } else {
                val (reply, cmds) = DirectGeminiApiClient.parseCommandJson(rawText)
                val (executed, pending) = executeCommands(cmds, activeProfileId)
                Result.success(
                    AppCommandChatOutcome(
                        reply = reply,
                        executedCommands = executed,
                        modelLabel = usedLabel,
                        usedCustomKey = false,
                        pendingConfirmations = pending,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                Exception(
                    e.localizedMessage ?: "Firebase AI failed. Save your own Gemini API key in Settings to connect directly."
                )
            )
        }
    }

    suspend fun buildFullAppContextSnapshot(activeProfileId: String): String = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val nowFmt = SimpleDateFormat("yyyy-MM-dd HH:mm (EEEE)", Locale.US).format(Date(nowMs))
        val tz = TimeZone.getDefault().id
        val prefs = preferencesRepository.getSnapshot()
        val allActions = actionRepository.observeAllActions().first()
        val openActions = allActions.filter { !it.isCompleted }
        val completedRecent = allActions.filter { it.isCompleted }.sortedByDescending { it.completedAtMs ?: 0L }.take(10)
        val activeNotes = noteRepository.observeActiveNotes(30).first()
        val archivedCount = noteRepository.observeArchivedNotes().first().size
        val trashedCount = noteRepository.observeTrashedNotes().first().size
        val weekSessions = focusRepository.observeSessionsLast7Days(nowMs).first()
        val focusStats = FocusRepository.computeWeeklyStats(
            sessions = weekSessions,
            tasksCompletedThisWeek = completedRecent.size,
            studyReviewsThisWeek = prefs.studyReviewsToday,
            nowMs = nowMs,
            dailyGoalMinutes = prefs.dailyFocusGoalMinutes,
        )
        val memories = runCatching {
            memoryEngine.getPage(activeProfileId, limit = 20, offset = 0)
        }.getOrDefault(emptyList())

        buildString {
            appendLine("=== MAX LIVE APP SNAPSHOT ===")
            appendLine("Current local time: $nowFmt | Timezone: $tz")
            appendLine("Active personality/profile: $activeProfileId | Theme: ${prefs.themeMode.name} | Reply language: ${prefs.replyLanguage.label}")
            appendLine("Daily focus goal: ${prefs.dailyFocusGoalMinutes} min | Today focus: ${focusStats.todayFocusMinutes} min | 7-day total: ${focusStats.totalFocusMinutes} min | Focus streak: ${focusStats.focusStreakDays} days")
            appendLine("Pomodoro enabled: ${prefs.pomodoroEnabled} (short=${prefs.pomodoroShortBreakMinutes}m, long=${prefs.pomodoroLongBreakMinutes}m)")
            appendLine("Briefings: morning=${prefs.morningBriefingEnabled} (${"%02d:%02d".format(prefs.morningBriefingHour, prefs.morningBriefingMinute)}), evening=${prefs.eveningShutdownEnabled} (${"%02d:%02d".format(prefs.eveningShutdownHour, prefs.eveningShutdownMinute)})")
            appendLine("Vault counts: active=${activeNotes.size}, archived=$archivedCount, trashed=$trashedCount")

            appendLine()
            appendLine("--- OPEN ACTIONS (${openActions.size}) ---")
            if (openActions.isEmpty()) {
                appendLine("(none)")
            } else {
                openActions.take(40).forEach { a ->
                    val dueStr = a.dueAtMs?.let {
                        val overdue = if (it < nowMs) " OVERDUE" else ""
                        " | due=${formatIsoLocal(it)}$overdue"
                    } ?: " | due=none"
                    val subStr = if (a.subtasks.isNotEmpty()) {
                        " | subtasks=" + a.subtasks.joinToString(", ") { "[${if (it.isDone) "x" else " "}:${it.id.take(8)}] ${it.title}" }
                    } else ""
                    val alarmStr = if (a.isAlarmGrade) " | ALARM" else ""
                    appendLine("- id=${a.id.take(8)} | ${a.type.name} | ${a.priority.name}$alarmStr | repeat=${a.repeatRule.name} | \"${a.title}\"$dueStr$subStr")
                }
            }

            appendLine()
            appendLine("--- RECENTLY COMPLETED (${completedRecent.size}) ---")
            if (completedRecent.isEmpty()) {
                appendLine("(none)")
            } else {
                completedRecent.forEach { a ->
                    appendLine("- id=${a.id.take(8)} | ${a.type.name} | \"${a.title}\"")
                }
            }

            appendLine()
            appendLine("--- IDEA VAULT NOTES (showing ${activeNotes.take(25).size}) ---")
            if (activeNotes.isEmpty()) {
                appendLine("(none)")
            } else {
                activeNotes.take(25).forEach { n ->
                    val flags = buildList {
                        if (n.isPinned) add("PINNED")
                        if (n.hasLinkedAction) add("LINKED")
                    }.joinToString(",")
                    val tagStr = if (n.tags.isNotEmpty()) " #${n.tags.joinToString(" #")}" else ""
                    val tldr = n.tldr.replace("\n", " ").take(120)
                    appendLine("- id=${n.id.take(8)} | \"${n.title}\"${if (flags.isNotBlank()) " [$flags]" else ""}$tagStr | $tldr")
                }
            }

            appendLine()
            appendLine("--- ACTIVE PROFILE MEMORIES (${memories.size}) ---")
            if (memories.isEmpty()) {
                appendLine("(none)")
            } else {
                memories.forEach { m ->
                    appendLine("- id=${m.id.take(8)} | [${m.category}] ${m.content.replace("\n", " ").take(140)}")
                }
            }
        }.trim()
    }

    private fun buildCommandSystemInstruction(
        appSnapshot: String,
        activeProfileId: String,
        replyLanguage: ReplyLanguage,
    ): String {
        return """
You are MAX, an intelligent executive assistant with full visibility and direct command control over the user's MAX Android app.
${replyLanguage.instructionHint}

$appSnapshot

You MUST respond ONLY with a single raw JSON object (no markdown fences) matching:
{
  "reply": "Friendly, concise answer explaining what you checked or changed.",
  "commands": [
    {
      "action": "<action_name>",
      ...fields...
    }
  ]
}

If the user is only asking a question or wants a summary, return "commands": [].
Only emit commands that the user clearly asked you to execute (up to 10 commands per turn).
Use existing id prefixes from the snapshot above (or exact title match) when targeting existing items.

Supported commands:
1. "create_action": { "action":"create_action", "type":"TASK|REMINDER|EVENT", "title":"...", "notes":"optional", "dueIso":"yyyy-MM-dd'T'HH:mm or empty", "priority":"LOW|MEDIUM|HIGH", "isAlarmGrade":true|false, "repeatRule":"NONE|DAILY|WEEKDAYS|WEEKLY", "subtasks":["..."] }
2. "complete_action": { "action":"complete_action", "id":"idPrefix", "title":"fallback exact/partial title" }
3. "reopen_action": { "action":"reopen_action", "id":"idPrefix", "title":"..." }
4. "update_action": { "action":"update_action", "id":"idPrefix", "title":"optional new title", "matchTitle":"existing title if no id", "notes":"optional", "dueIso":"yyyy-MM-dd'T'HH:mm or empty", "priority":"LOW|MEDIUM|HIGH", "isAlarmGrade":true|false, "repeatRule":"NONE|DAILY|WEEKDAYS|WEEKLY" }
5. "reschedule_tomorrow": { "action":"reschedule_tomorrow", "id":"idPrefix", "title":"..." }
6. "delete_action": { "action":"delete_action", "id":"idPrefix", "title":"..." }
7. "toggle_subtask": { "action":"toggle_subtask", "actionId":"idPrefix", "subtaskId":"subIdPrefix or title" }
8. "create_note": { "action":"create_note", "title":"...", "tldr":"1-2 sentences", "body":"full note text", "tags":["tag1","tag2"] }
9. "pin_note": { "action":"pin_note", "id":"idPrefix", "title":"...", "pinned":true|false }
10. "archive_note": { "action":"archive_note", "id":"idPrefix", "title":"...", "archived":true|false }
11. "trash_note": { "action":"trash_note", "id":"idPrefix", "title":"..." }
12. "restore_note": { "action":"restore_note", "id":"idPrefix", "title":"..." }
13. "save_memory": { "action":"save_memory", "category":"GOAL|PREFERENCE|COMMITMENT|CONTEXT", "content":"...", "profileId":"optional (default $activeProfileId)" }
14. "delete_memory": { "action":"delete_memory", "id":"idPrefix" }
15. "log_focus_session": { "action":"log_focus_session", "title":"...", "durationMinutes":25 }
16. "update_setting": { "action":"update_setting", "key":"themeMode|replyLanguage|dailyFocusGoalMinutes|pomodoroEnabled|morningBriefingEnabled|eveningShutdownEnabled|activeProfileId", "value":"..." }
        """.trimIndent()
    }

    private suspend fun executeCommands(
        commandsJson: JSONArray,
        activeProfileId: String,
    ): Pair<List<ExecutedCommandResult>, List<PendingCommandConfirmation>> {
        if (commandsJson.length() == 0) return emptyList<ExecutedCommandResult>() to emptyList()
        val allActions = actionRepository.observeAllActions().first()
        val activeNotes = noteRepository.observeActiveNotes(200).first()
        val archivedNotes = noteRepository.observeArchivedNotes().first()
        val trashedNotes = noteRepository.observeTrashedNotes().first()
        val allNotes = activeNotes + archivedNotes + trashedNotes

        val results = mutableListOf<ExecutedCommandResult>()
        val pending = mutableListOf<PendingCommandConfirmation>()
        val undoSteps = mutableListOf<suspend () -> Unit>()
        val count = commandsJson.length().coerceAtMost(MAX_COMMANDS_PER_TURN)
        for (i in 0 until count) {
            val cmd = commandsJson.optJSONObject(i) ?: continue
            val action = cmd.optString("action").trim().lowercase()
            if (action.isBlank()) continue
            if (action in DESTRUCTIVE_COMMANDS) {
                val label = describePendingDestructive(action, cmd, allActions, allNotes)
                pending.add(
                    PendingCommandConfirmation(
                        tool = action,
                        label = label,
                        rawJson = cmd.toString(),
                    )
                )
                continue
            }
            val result = runCatching {
                executeSingleCommand(action, cmd, allActions, allNotes, activeProfileId, undoSteps)
            }.getOrElse { e ->
                ExecutedCommandResult(action, "Failed ($action): ${e.localizedMessage ?: "error"}", false)
            }
            results.add(result)
        }
        if (undoSteps.isNotEmpty()) {
            synchronized(undoOpsLock) {
                lastUndoSteps = undoSteps
                _lastUndoDescription.value = when (val okCount = results.count { it.ok }) {
                    1 -> results.first { it.ok }.summary
                    else -> "$okCount AI changes"
                }
            }
        }
        return results to pending
    }

    private fun describePendingDestructive(
        action: String,
        cmd: JSONObject,
        allActions: List<ActionItem>,
        allNotes: List<VaultNote>,
    ): String = when (action) {
        "delete_action" -> {
            val target = findAction(allActions, cmd.optString("id"), cmd.optString("title"))
            "Delete ${target?.type?.name?.lowercase() ?: "task"}: ${target?.title ?: cmd.optString("title").ifBlank { cmd.optString("id") }}"
        }
        "trash_note" -> {
            val target = findNote(allNotes, cmd.optString("id"), cmd.optString("title"))
            "Move note to trash: ${target?.title ?: cmd.optString("title").ifBlank { cmd.optString("id") }}"
        }
        "delete_memory" -> "Delete memory (${cmd.optString("id").take(8)})"
        else -> "Confirm $action"
    }

    private suspend fun executeSingleCommand(
        action: String,
        cmd: JSONObject,
        allActions: List<ActionItem>,
        allNotes: List<VaultNote>,
        activeProfileId: String,
        undoCollector: MutableList<suspend () -> Unit>,
    ): ExecutedCommandResult = when (action) {
        "create_action" -> {
            val title = cmd.optString("title").trim()
            if (title.isBlank()) return ExecutedCommandResult(action, "Skipped empty task title", false)
            val type = ActionType.fromRaw(cmd.optString("type", "TASK"))
            val priority = Priority.fromRaw(cmd.optString("priority", "MEDIUM"))
            val repeat = RepeatRule.fromRaw(cmd.optString("repeatRule", "NONE"))
            val dueMs = parseIsoLocalMs(cmd.optString("dueIso"))
            val alarm = cmd.optBoolean("isAlarmGrade", type == ActionType.REMINDER && dueMs != null)
            val subsArr = cmd.optJSONArray("subtasks")
            val subs = if (subsArr != null && subsArr.length() > 0) {
                (0 until subsArr.length()).mapNotNull { idx ->
                    val s = subsArr.optString(idx).trim()
                    if (s.isBlank()) null else SubtaskItem(UUID.randomUUID().toString(), s, false)
                }
            } else emptyList()
            val newId = actionRepository.createOrUpdateAction(
                type = type,
                title = title,
                notes = cmd.optString("notes").trim(),
                dueAtMs = dueMs,
                repeatRule = repeat,
                priority = priority,
                isAlarmGrade = alarm,
                subtasks = subs,
            )
            undoCollector.add { actionRepository.deleteAction(newId) }
            val dueLabel = dueMs?.let { " (${TimeFormatters.formatDateTime(it)})" } ?: ""
            ExecutedCommandResult(action, "Created ${type.name.lowercase()}: $title$dueLabel", true)
        }

        "complete_action" -> {
            val target = findAction(allActions, cmd.optString("id"), cmd.optString("title"))
                ?: return ExecutedCommandResult(action, "Task not found to complete", false)
            val prevCompleted = target.isCompleted
            actionRepository.setCompleted(target.id, true)
            undoCollector.add { actionRepository.setCompleted(target.id, prevCompleted) }
            ExecutedCommandResult(action, "Completed: ${target.title}", true)
        }

        "reopen_action" -> {
            val target = findAction(allActions, cmd.optString("id"), cmd.optString("title"))
                ?: return ExecutedCommandResult(action, "Task not found to reopen", false)
            val prevCompleted = target.isCompleted
            actionRepository.setCompleted(target.id, false)
            undoCollector.add { actionRepository.setCompleted(target.id, prevCompleted) }
            ExecutedCommandResult(action, "Reopened: ${target.title}", true)
        }

        "update_action" -> {
            val target = findAction(allActions, cmd.optString("id"), cmd.optString("matchTitle").ifBlank { cmd.optString("title") })
                ?: return ExecutedCommandResult(action, "Task not found to update", false)
            val newTitle = cmd.optString("title").trim().takeIf { it.isNotBlank() && cmd.has("id") || cmd.has("matchTitle") } ?: target.title
            val newDue = if (cmd.has("dueIso")) {
                val raw = cmd.optString("dueIso").trim()
                if (raw.isBlank()) target.dueAtMs else parseIsoLocalMs(raw) ?: target.dueAtMs
            } else target.dueAtMs
            val newPriority = if (cmd.has("priority")) Priority.fromRaw(cmd.optString("priority")) else target.priority
            val newRepeat = if (cmd.has("repeatRule")) RepeatRule.fromRaw(cmd.optString("repeatRule")) else target.repeatRule
            val newAlarm = if (cmd.has("isAlarmGrade")) cmd.optBoolean("isAlarmGrade") else target.isAlarmGrade
            val newNotes = if (cmd.has("notes")) cmd.optString("notes") else target.notes
            actionRepository.createOrUpdateAction(
                id = target.id,
                type = target.type,
                title = newTitle,
                notes = newNotes,
                dueAtMs = newDue,
                repeatRule = newRepeat,
                priority = newPriority,
                isAlarmGrade = newAlarm,
                dismissChallenge = target.dismissChallenge,
                sourceNoteId = target.sourceNoteId,
                sourceNoteTitle = target.sourceNoteTitle,
                sourceStartMs = target.sourceStartMs,
                sourceEndMs = target.sourceEndMs,
                alertMode = target.alertMode,
                customSoundUri = target.customSoundUri,
                customSoundTitle = target.customSoundTitle,
                spokenText = target.spokenText,
                subtasks = target.subtasks,
            )
            undoCollector.add {
                actionRepository.createOrUpdateAction(
                    id = target.id,
                    type = target.type,
                    title = target.title,
                    notes = target.notes,
                    dueAtMs = target.dueAtMs,
                    repeatRule = target.repeatRule,
                    priority = target.priority,
                    isAlarmGrade = target.isAlarmGrade,
                    dismissChallenge = target.dismissChallenge,
                    sourceNoteId = target.sourceNoteId,
                    sourceNoteTitle = target.sourceNoteTitle,
                    sourceStartMs = target.sourceStartMs,
                    sourceEndMs = target.sourceEndMs,
                    alertMode = target.alertMode,
                    customSoundUri = target.customSoundUri,
                    customSoundTitle = target.customSoundTitle,
                    spokenText = target.spokenText,
                    subtasks = target.subtasks,
                )
            }
            ExecutedCommandResult(action, "Updated: $newTitle", true)
        }

        "reschedule_tomorrow" -> {
            val target = findAction(allActions, cmd.optString("id"), cmd.optString("title"))
                ?: return ExecutedCommandResult(action, "Task not found to reschedule", false)
            actionRepository.rescheduleToTomorrow(target.id)
            undoCollector.add {
                actionRepository.createOrUpdateAction(
                    id = target.id,
                    type = target.type,
                    title = target.title,
                    notes = target.notes,
                    dueAtMs = target.dueAtMs,
                    repeatRule = target.repeatRule,
                    priority = target.priority,
                    isAlarmGrade = target.isAlarmGrade,
                    dismissChallenge = target.dismissChallenge,
                    sourceNoteId = target.sourceNoteId,
                    sourceNoteTitle = target.sourceNoteTitle,
                    sourceStartMs = target.sourceStartMs,
                    sourceEndMs = target.sourceEndMs,
                    alertMode = target.alertMode,
                    customSoundUri = target.customSoundUri,
                    customSoundTitle = target.customSoundTitle,
                    spokenText = target.spokenText,
                    subtasks = target.subtasks,
                )
            }
            ExecutedCommandResult(action, "Moved to tomorrow: ${target.title}", true)
        }

        "delete_action" -> {
            val target = findAction(allActions, cmd.optString("id"), cmd.optString("title"))
                ?: return ExecutedCommandResult(action, "Task not found to delete", false)
            actionRepository.deleteAction(target.id)
            undoCollector.add {
                actionRepository.createOrUpdateAction(
                    id = target.id,
                    type = target.type,
                    title = target.title,
                    notes = target.notes,
                    dueAtMs = target.dueAtMs,
                    repeatRule = target.repeatRule,
                    priority = target.priority,
                    isAlarmGrade = target.isAlarmGrade,
                    dismissChallenge = target.dismissChallenge,
                    sourceNoteId = target.sourceNoteId,
                    sourceNoteTitle = target.sourceNoteTitle,
                    sourceStartMs = target.sourceStartMs,
                    sourceEndMs = target.sourceEndMs,
                    alertMode = target.alertMode,
                    customSoundUri = target.customSoundUri,
                    customSoundTitle = target.customSoundTitle,
                    spokenText = target.spokenText,
                    subtasks = target.subtasks,
                )
            }
            ExecutedCommandResult(action, "Deleted: ${target.title}", true)
        }

        "toggle_subtask" -> {
            val target = findAction(allActions, cmd.optString("actionId").ifBlank { cmd.optString("id") }, cmd.optString("title"))
                ?: return ExecutedCommandResult(action, "Parent task not found", false)
            val subQuery = cmd.optString("subtaskId").trim().lowercase()
            val sub = target.subtasks.firstOrNull {
                it.id.startsWith(subQuery, ignoreCase = true) || it.title.contains(subQuery, ignoreCase = true)
            } ?: return ExecutedCommandResult(action, "Subtask not found on ${target.title}", false)
            actionRepository.toggleSubtask(target.id, sub.id)
            undoCollector.add { actionRepository.toggleSubtask(target.id, sub.id) }
            ExecutedCommandResult(action, "Toggled subtask: ${sub.title}", true)
        }

        "create_note" -> {
            val title = cmd.optString("title").trim().ifBlank { "AI Note" }
            val tldr = cmd.optString("tldr").trim()
            val body = cmd.optString("body").trim().ifBlank { tldr }
            val tagsArr = cmd.optJSONArray("tags")
            val tags = (0 until (tagsArr?.length() ?: 0)).mapNotNull { idx ->
                tagsArr?.optString(idx)?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            }.ifEmpty { listOf("ai-note") }
            val newId = noteRepository.saveResearchNote(
                title = title,
                tldr = tldr.ifBlank { body.take(180) },
                bodyText = body,
                tags = tags,
            )
            undoCollector.add { noteRepository.moveToTrash(newId) }
            ExecutedCommandResult(action, "Created note: $title", true)
        }

        "pin_note" -> {
            val note = findNote(allNotes, cmd.optString("id"), cmd.optString("title"))
                ?: return ExecutedCommandResult(action, "Note not found", false)
            val pinned = cmd.optBoolean("pinned", true)
            val prevPinned = note.isPinned
            noteRepository.setPinned(note.id, pinned)
            undoCollector.add { noteRepository.setPinned(note.id, prevPinned) }
            ExecutedCommandResult(action, "${if (pinned) "Pinned" else "Unpinned"} note: ${note.title}", true)
        }

        "archive_note" -> {
            val note = findNote(allNotes, cmd.optString("id"), cmd.optString("title"))
                ?: return ExecutedCommandResult(action, "Note not found", false)
            val archived = cmd.optBoolean("archived", true)
            val prevArchived = note.isArchived
            noteRepository.setArchived(note.id, archived)
            undoCollector.add { noteRepository.setArchived(note.id, prevArchived) }
            ExecutedCommandResult(action, "${if (archived) "Archived" else "Unarchived"} note: ${note.title}", true)
        }

        "trash_note" -> {
            val note = findNote(allNotes, cmd.optString("id"), cmd.optString("title"))
                ?: return ExecutedCommandResult(action, "Note not found", false)
            noteRepository.moveToTrash(note.id)
            undoCollector.add { noteRepository.restoreFromTrash(note.id) }
            ExecutedCommandResult(action, "Moved to trash: ${note.title}", true)
        }

        "restore_note" -> {
            val note = findNote(allNotes, cmd.optString("id"), cmd.optString("title"))
                ?: return ExecutedCommandResult(action, "Note not found", false)
            noteRepository.restoreFromTrash(note.id)
            undoCollector.add { noteRepository.moveToTrash(note.id) }
            ExecutedCommandResult(action, "Restored note: ${note.title}", true)
        }

        "save_memory" -> {
            val content = cmd.optString("content").trim()
            if (content.isBlank()) return ExecutedCommandResult(action, "Empty memory skipped", false)
            val category = cmd.optString("category", "CONTEXT").trim().uppercase()
            val targetProfile = cmd.optString("profileId").trim().ifBlank { activeProfileId }
            when (val res = memoryEngine.saveMemory(
                profileId = targetProfile,
                category = category,
                content = content,
                sourceType = "CHAT",
            )) {
                is SaveMemoryResult.Saved -> {
                    undoCollector.add { memoryEngine.deleteMemory(targetProfile, res.memory.id) }
                    ExecutedCommandResult(action, "Saved memory to $targetProfile", true)
                }
                is SaveMemoryResult.DuplicateDetected -> ExecutedCommandResult(action, "Memory already exists", true)
                is SaveMemoryResult.Rejected -> ExecutedCommandResult(action, res.reason, false)
            }
        }

        "delete_memory" -> {
            val idPrefix = cmd.optString("id").trim()
            if (idPrefix.isBlank()) return ExecutedCommandResult(action, "Missing memory id", false)
            val mems = memoryEngine.getPage(activeProfileId, limit = 100, offset = 0)
            val target = mems.firstOrNull { it.id.startsWith(idPrefix, ignoreCase = true) }
                ?: return ExecutedCommandResult(action, "Memory not found", false)
            memoryEngine.deleteMemory(activeProfileId, target.id)
            undoCollector.add {
                memoryEngine.saveMemory(
                    profileId = activeProfileId,
                    category = target.category,
                    content = target.content,
                    sourceType = "CHAT",
                )
            }
            ExecutedCommandResult(action, "Deleted memory", true)
        }

        "log_focus_session" -> {
            val title = cmd.optString("title").trim().ifBlank { "Focus session" }
            val mins = cmd.optInt("durationMinutes", 25).coerceIn(1, 240)
            val ws = preferencesRepository.getSnapshot().activeWorkspace
            focusRepository.recordSession(
                title = title,
                linkedType = FocusRepository.LINK_STANDALONE,
                linkedId = null,
                workspaceMode = ws,
                durationMinutes = mins,
                actualSeconds = mins * 60,
                wasCompleted = true,
            )
            ExecutedCommandResult(action, "Logged ${mins}m focus: $title", true)
        }

        "update_setting" -> {
            val key = cmd.optString("key").trim()
            val value = cmd.optString("value").trim()
            val prevPrefs = preferencesRepository.getSnapshot()
            when (key) {
                "themeMode" -> {
                    val mode = runCatching { ThemeMode.valueOf(value.uppercase()) }.getOrNull()
                        ?: return ExecutedCommandResult(action, "Invalid themeMode: $value", false)
                    preferencesRepository.setThemeMode(mode)
                    undoCollector.add { preferencesRepository.setThemeMode(prevPrefs.themeMode) }
                    ExecutedCommandResult(action, "Theme set to ${mode.name}", true)
                }
                "replyLanguage" -> {
                    val lang = runCatching { ReplyLanguage.valueOf(value.uppercase()) }.getOrNull()
                        ?: return ExecutedCommandResult(action, "Invalid replyLanguage: $value", false)
                    preferencesRepository.setReplyLanguage(lang)
                    undoCollector.add { preferencesRepository.setReplyLanguage(prevPrefs.replyLanguage) }
                    ExecutedCommandResult(action, "Language set to ${lang.label}", true)
                }
                "dailyFocusGoalMinutes" -> {
                    val mins = value.toIntOrNull()?.coerceIn(15, 480)
                        ?: return ExecutedCommandResult(action, "Invalid goal minutes: $value", false)
                    preferencesRepository.setDailyFocusGoalMinutes(mins)
                    undoCollector.add { preferencesRepository.setDailyFocusGoalMinutes(prevPrefs.dailyFocusGoalMinutes) }
                    ExecutedCommandResult(action, "Daily focus goal set to ${mins}m", true)
                }
                "pomodoroEnabled" -> {
                    val on = value.equals("true", ignoreCase = true) || value == "1"
                    preferencesRepository.setPomodoroEnabled(on)
                    undoCollector.add { preferencesRepository.setPomodoroEnabled(prevPrefs.pomodoroEnabled) }
                    ExecutedCommandResult(action, "Pomodoro ${if (on) "enabled" else "disabled"}", true)
                }
                "morningBriefingEnabled" -> {
                    val on = value.equals("true", ignoreCase = true) || value == "1"
                    preferencesRepository.setMorningBriefingEnabled(on)
                    undoCollector.add { preferencesRepository.setMorningBriefingEnabled(prevPrefs.morningBriefingEnabled) }
                    ExecutedCommandResult(action, "Morning briefing ${if (on) "enabled" else "disabled"}", true)
                }
                "eveningShutdownEnabled" -> {
                    val on = value.equals("true", ignoreCase = true) || value == "1"
                    preferencesRepository.setEveningShutdownEnabled(on)
                    undoCollector.add { preferencesRepository.setEveningShutdownEnabled(prevPrefs.eveningShutdownEnabled) }
                    ExecutedCommandResult(action, "Evening shutdown ${if (on) "enabled" else "disabled"}", true)
                }
                "activeProfileId" -> {
                    val target = value.uppercase()
                    preferencesRepository.setActiveProfileId(target)
                    undoCollector.add { preferencesRepository.setActiveProfileId(prevPrefs.activeProfileId) }
                    ExecutedCommandResult(action, "Switched personality to $target", true)
                }
                else -> ExecutedCommandResult(action, "Unsupported setting: $key", false)
            }
        }

        else -> ExecutedCommandResult(action, "Unknown command: $action", false)
    }

    private fun findAction(actions: List<ActionItem>, idPrefix: String, titleQuery: String): ActionItem? {
        val cleanId = idPrefix.trim()
        if (cleanId.isNotEmpty()) {
            actions.firstOrNull { it.id.equals(cleanId, ignoreCase = true) }?.let { return it }
            actions.firstOrNull { it.id.startsWith(cleanId, ignoreCase = true) }?.let { return it }
        }
        val cleanTitle = titleQuery.trim()
        if (cleanTitle.isNotEmpty()) {
            actions.firstOrNull { it.title.equals(cleanTitle, ignoreCase = true) }?.let { return it }
            actions.firstOrNull { it.title.contains(cleanTitle, ignoreCase = true) }?.let { return it }
        }
        return null
    }

    private fun findNote(notes: List<VaultNote>, idPrefix: String, titleQuery: String): VaultNote? {
        val cleanId = idPrefix.trim()
        if (cleanId.isNotEmpty()) {
            notes.firstOrNull { it.id.equals(cleanId, ignoreCase = true) }?.let { return it }
            notes.firstOrNull { it.id.startsWith(cleanId, ignoreCase = true) }?.let { return it }
        }
        val cleanTitle = titleQuery.trim()
        if (cleanTitle.isNotEmpty()) {
            notes.firstOrNull { it.title.equals(cleanTitle, ignoreCase = true) }?.let { return it }
            notes.firstOrNull { it.title.contains(cleanTitle, ignoreCase = true) }?.let { return it }
        }
        return null
    }

    private fun formatIsoLocal(ms: Long): String {
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).format(Date(ms))
    }

    private fun parseIsoLocalMs(raw: String): Long? {
        val clean = raw.trim()
        if (clean.isBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd",
        )
        for (pattern in patterns) {
            runCatching {
                val fmt = SimpleDateFormat(pattern, Locale.US)
                fmt.isLenient = false
                fmt.parse(clean)?.time
            }.getOrNull()?.let { return it }
        }
        return null
    }

    companion object {
        private const val MAX_COMMANDS_PER_TURN = 10
        private val DESTRUCTIVE_COMMANDS = setOf("delete_action", "trash_note", "delete_memory")
    }
}
