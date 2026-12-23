package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.util.Base64
import com.example.core.database.MaxDatabase
import com.example.core.datastore.MaxPreferencesRepository
import com.example.core.datastore.NotificationAlertMode
import com.example.core.datastore.ReplyLanguage
import com.example.core.datastore.ThemeMode
import com.example.core.datastore.WorkspaceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupSummary(
    val notesCount: Int,
    val actionsCount: Int,
    val memoriesCount: Int,
    val studyCount: Int,
    val clientsCount: Int,
    val focusCount: Int,
    val exportedAtMs: Long,
)

/**
 * Full on-device JSON backup and restore for all MAX tables and non-sensitive preferences.
 * Uses Android's zero-permission Storage Access Framework URIs (CreateDocument / OpenDocument).
 */
class BackupRepository(
    private val context: Context,
    private val database: MaxDatabase,
    private val preferencesRepository: MaxPreferencesRepository,
) {
    private val backedUpTables = listOf(
        "notes",
        "note_bookmarks",
        "note_key_points",
        "ai_suggestions",
        "action_items",
        "alarm_records",
        "completion_history",
        "memory_items",
        "study_items",
        "projects",
        "client_records",
        "focus_sessions",
        "memory_profiles",
        "profile_memories",
        "profile_memory_revisions",
        "profile_preferences",
        "chat_threads",
        "chat_messages",
    )

    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "max_backup_$stamp.json"
    }

    suspend fun exportToUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val db = database.openHelper.readableDatabase
            val nowMs = System.currentTimeMillis()
            val tablesJson = JSONObject()
            val counts = mutableMapOf<String, Int>()

            backedUpTables.forEach { table ->
                val rows = JSONArray()
                val cursor = db.query("SELECT * FROM `$table`")
                cursor.use { c ->
                    val colCount = c.columnCount
                    val colNames = Array(colCount) { c.getColumnName(it) }
                    while (c.moveToNext()) {
                        val row = JSONObject()
                        for (i in 0 until colCount) {
                            val name = colNames[i]
                            when (c.getType(i)) {
                                Cursor.FIELD_TYPE_NULL -> row.put(name, JSONObject.NULL)
                                Cursor.FIELD_TYPE_INTEGER -> row.put(name, c.getLong(i))
                                Cursor.FIELD_TYPE_FLOAT -> row.put(name, c.getDouble(i))
                                Cursor.FIELD_TYPE_STRING -> row.put(name, c.getString(i))
                                Cursor.FIELD_TYPE_BLOB -> {
                                    val encoded = Base64.encodeToString(c.getBlob(i), Base64.NO_WRAP)
                                    row.put(name, JSONObject().put("__blob__", encoded))
                                }
                            }
                        }
                        rows.put(row)
                    }
                }
                tablesJson.put(table, rows)
                counts[table] = rows.length()
            }

            val prefs = preferencesRepository.getSnapshot()
            val prefsJson = JSONObject().apply {
                put("themeMode", prefs.themeMode.name)
                put("themePaletteId", prefs.themePaletteId)
                put("autoPersonalityAccent", prefs.autoPersonalityAccent)
                put("activeWorkspace", prefs.activeWorkspace.name)
                put("activeProfileId", prefs.activeProfileId)
                put("memoryPaused", prefs.memoryPaused)
                put("replyLanguage", prefs.replyLanguage.name)
                put("aiProcessingEnabled", prefs.aiProcessingEnabled)
                put("morningBriefingEnabled", prefs.morningBriefingEnabled)
                put("morningBriefingHour", prefs.morningBriefingHour)
                put("morningBriefingMinute", prefs.morningBriefingMinute)
                put("eveningShutdownEnabled", prefs.eveningShutdownEnabled)
                put("eveningShutdownHour", prefs.eveningShutdownHour)
                put("eveningShutdownMinute", prefs.eveningShutdownMinute)
                put("defaultAlertMode", prefs.defaultAlertMode.name)
                put("readBriefingsAloud", prefs.readBriefingsAloud)
                put("ttsSpeechRate", prefs.ttsSpeechRate.toDouble())
                put("dailyFocusGoalMinutes", prefs.dailyFocusGoalMinutes)
                put("pomodoroEnabled", prefs.pomodoroEnabled)
                put("pomodoroShortBreakMinutes", prefs.pomodoroShortBreakMinutes)
                put("pomodoroLongBreakMinutes", prefs.pomodoroLongBreakMinutes)
            }

            val root = JSONObject().apply {
                put("format", "max_backup")
                put("version", BACKUP_VERSION)
                put("exportedAtMs", nowMs)
                put("preferences", prefsJson)
                put("tables", tablesJson)
            }

            val output = context.contentResolver.openOutputStream(uri)
                ?: error("Could not open backup destination.")
            output.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(root.toString())
            }

            BackupSummary(
                notesCount = counts["notes"] ?: 0,
                actionsCount = counts["action_items"] ?: 0,
                memoriesCount = (counts["profile_memories"] ?: 0) + (counts["memory_items"] ?: 0),
                studyCount = counts["study_items"] ?: 0,
                clientsCount = counts["client_records"] ?: 0,
                focusCount = counts["focus_sessions"] ?: 0,
                exportedAtMs = nowMs,
            )
        }
    }

    suspend fun importFromUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Could not open backup file.")
            val rawJson = input.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            }
            val root = JSONObject(rawJson)
            require(root.optString("format") == "max_backup") {
                "Selected file is not a valid MAX backup."
            }
            val tablesJson = root.optJSONObject("tables")
                ?: error("Backup file is missing data tables.")

            val db = database.openHelper.writableDatabase
            val counts = mutableMapOf<String, Int>()
            db.execSQL("PRAGMA foreign_keys = OFF")
            db.beginTransaction()
            try {
                backedUpTables.forEach { table ->
                    val rows = tablesJson.optJSONArray(table) ?: return@forEach
                    val validCols = getTableColumns(db, table)
                    if (validCols.isEmpty()) return@forEach

                    var restored = 0
                    for (i in 0 until rows.length()) {
                        val row = rows.optJSONObject(i) ?: continue
                        val values = ContentValues()
                        val keys = row.keys()
                        while (keys.hasNext()) {
                            val col = keys.next()
                            if (col !in validCols) continue
                            if (row.isNull(col)) {
                                values.putNull(col)
                            } else {
                                when (val v = row.get(col)) {
                                    is JSONObject -> {
                                        if (v.has("__blob__")) {
                                            values.put(col, Base64.decode(v.getString("__blob__"), Base64.NO_WRAP))
                                        }
                                    }
                                    is Boolean -> values.put(col, if (v) 1 else 0)
                                    is Int -> values.put(col, v)
                                    is Long -> values.put(col, v)
                                    is Double -> values.put(col, v)
                                    is String -> values.put(col, v)
                                    else -> values.put(col, v.toString())
                                }
                            }
                        }
                        if (values.size() > 0) {
                            db.insert(table, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE, values)
                            restored++
                        }
                    }
                    counts[table] = restored
                }

                // Rebuild FTS indexes after restoring notes & isolated memories
                runCatching { db.execSQL("INSERT INTO `notes_fts`(`notes_fts`) VALUES('rebuild')") }
                runCatching { db.execSQL("INSERT INTO `profile_memories_fts`(`profile_memories_fts`) VALUES('rebuild')") }

                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
                db.execSQL("PRAGMA foreign_keys = ON")
            }

            // Restore non-sensitive preferences if present
            root.optJSONObject("preferences")?.let { p ->
                p.optString("themeMode").takeIf { it.isNotBlank() }?.let {
                    runCatching { ThemeMode.valueOf(it) }.getOrNull()?.let { m ->
                        preferencesRepository.setThemeMode(m)
                    }
                }
                p.optString("themePaletteId").takeIf { it.isNotBlank() }?.let {
                    preferencesRepository.setThemePaletteId(it)
                }
                if (p.has("autoPersonalityAccent")) {
                    preferencesRepository.setAutoPersonalityAccent(p.optBoolean("autoPersonalityAccent", true))
                }
                p.optString("activeWorkspace").takeIf { it.isNotBlank() }?.let {
                    runCatching { WorkspaceMode.valueOf(it) }.getOrNull()?.let { ws ->
                        preferencesRepository.setActiveWorkspace(ws)
                    }
                }
                p.optString("activeProfileId").takeIf { it.isNotBlank() }?.let {
                    preferencesRepository.setActiveProfileId(it)
                }
                if (p.has("memoryPaused")) {
                    preferencesRepository.setMemoryPaused(p.optBoolean("memoryPaused", false))
                }
                p.optString("replyLanguage").takeIf { it.isNotBlank() }?.let {
                    runCatching { ReplyLanguage.valueOf(it) }.getOrNull()?.let { lang ->
                        preferencesRepository.setReplyLanguage(lang)
                    }
                }
                if (p.has("aiProcessingEnabled")) {
                    preferencesRepository.setAiProcessingEnabled(p.optBoolean("aiProcessingEnabled", true))
                }
                if (p.has("morningBriefingEnabled")) {
                    preferencesRepository.setMorningBriefingEnabled(p.optBoolean("morningBriefingEnabled", false))
                }
                if (p.has("morningBriefingHour") && p.has("morningBriefingMinute")) {
                    preferencesRepository.setMorningBriefingTime(
                        p.optInt("morningBriefingHour", 8),
                        p.optInt("morningBriefingMinute", 0),
                    )
                }
                if (p.has("eveningShutdownEnabled")) {
                    preferencesRepository.setEveningShutdownEnabled(p.optBoolean("eveningShutdownEnabled", false))
                }
                if (p.has("eveningShutdownHour") && p.has("eveningShutdownMinute")) {
                    preferencesRepository.setEveningShutdownTime(
                        p.optInt("eveningShutdownHour", 21),
                        p.optInt("eveningShutdownMinute", 0),
                    )
                }
                p.optString("defaultAlertMode").takeIf { it.isNotBlank() }?.let {
                    runCatching { NotificationAlertMode.valueOf(it) }.getOrNull()?.let { mode ->
                        preferencesRepository.setDefaultAlertMode(mode)
                    }
                }
                if (p.has("readBriefingsAloud")) {
                    preferencesRepository.setReadBriefingsAloud(p.optBoolean("readBriefingsAloud", false))
                }
                if (p.has("ttsSpeechRate")) {
                    preferencesRepository.setTtsSpeechRate(p.optDouble("ttsSpeechRate", 1.0).toFloat())
                }
                if (p.has("dailyFocusGoalMinutes")) {
                    preferencesRepository.setDailyFocusGoalMinutes(p.optInt("dailyFocusGoalMinutes", 60))
                }
                if (p.has("pomodoroEnabled")) {
                    preferencesRepository.setPomodoroEnabled(p.optBoolean("pomodoroEnabled", true))
                }
                if (p.has("pomodoroShortBreakMinutes") && p.has("pomodoroLongBreakMinutes")) {
                    preferencesRepository.setPomodoroBreakLengths(
                        p.optInt("pomodoroShortBreakMinutes", 5),
                        p.optInt("pomodoroLongBreakMinutes", 15),
                    )
                }
            }

            BackupSummary(
                notesCount = counts["notes"] ?: 0,
                actionsCount = counts["action_items"] ?: 0,
                memoriesCount = (counts["profile_memories"] ?: 0) + (counts["memory_items"] ?: 0),
                studyCount = counts["study_items"] ?: 0,
                clientsCount = counts["client_records"] ?: 0,
                focusCount = counts["focus_sessions"] ?: 0,
                exportedAtMs = root.optLong("exportedAtMs", System.currentTimeMillis()),
            )
        }
    }

    private fun getTableColumns(
        db: androidx.sqlite.db.SupportSQLiteDatabase,
        table: String,
    ): Set<String> {
        val cols = mutableSetOf<String>()
        val cursor = db.query("PRAGMA table_info(`$table`)")
        cursor.use { c ->
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) {
                if (nameIdx >= 0) cols.add(c.getString(nameIdx))
            }
        }
        return cols
    }

    companion object {
        const val BACKUP_VERSION = 1
    }
}
