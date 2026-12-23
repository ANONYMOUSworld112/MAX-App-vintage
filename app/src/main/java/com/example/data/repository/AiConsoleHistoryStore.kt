package com.example.data.repository

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lightweight local JSON persistence for the Settings AI Command Console transcript.
 * Keeps up to the last 40 messages across app restarts. Never stores API keys.
 */
object AiConsoleHistoryStore {
    private const val FILE_NAME = "ai_command_console_history.json"
    private const val MAX_MESSAGES = 40

    data class StoredMessage(
        val isUser: Boolean,
        val text: String,
        val commands: List<ExecutedCommandResult> = emptyList(),
        val modelLabel: String = "",
        val isError: Boolean = false,
    )

    suspend fun load(context: Context): List<StoredMessage> = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val cmdsArr = obj.optJSONArray("commands") ?: JSONArray()
                    val cmds = buildList {
                        for (j in 0 until cmdsArr.length()) {
                            val c = cmdsArr.optJSONObject(j) ?: continue
                            add(
                                ExecutedCommandResult(
                                    tool = c.optString("tool"),
                                    summary = c.optString("summary"),
                                    ok = c.optBoolean("ok", true),
                                )
                            )
                        }
                    }
                    add(
                        StoredMessage(
                            isUser = obj.optBoolean("isUser", false),
                            text = obj.optString("text"),
                            commands = cmds,
                            modelLabel = obj.optString("modelLabel"),
                            isError = obj.optBoolean("isError", false),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun save(context: Context, messages: List<StoredMessage>) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.filesDir, FILE_NAME)
            val trimmed = messages.takeLast(MAX_MESSAGES)
            val arr = JSONArray()
            trimmed.forEach { m ->
                val cmdsArr = JSONArray()
                m.commands.forEach { c ->
                    cmdsArr.put(
                        JSONObject().apply {
                            put("tool", c.tool)
                            put("summary", c.summary)
                            put("ok", c.ok)
                        }
                    )
                }
                arr.put(
                    JSONObject().apply {
                        put("isUser", m.isUser)
                        put("text", m.text)
                        put("commands", cmdsArr)
                        put("modelLabel", m.modelLabel)
                        put("isError", m.isError)
                    }
                )
            }
            file.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.filesDir, FILE_NAME)
            if (file.exists()) file.delete()
        }
    }
}
