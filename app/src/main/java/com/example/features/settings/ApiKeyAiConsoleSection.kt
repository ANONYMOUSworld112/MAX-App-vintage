package com.example.features.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.datastore.MaxUserPreferences
import com.example.core.design.MaxCard
import com.example.core.notifications.MaxAlertTtsPlayer
import com.example.core.voice.VoiceCommandRecognizer
import com.example.data.repository.AiConsoleHistoryStore
import com.example.data.repository.AppCommandChatOutcome
import com.example.data.repository.AssistantChatTurn
import com.example.data.repository.DirectApiTestResult
import com.example.data.repository.DirectGeminiApiClient
import com.example.data.repository.ExecutedCommandResult
import com.example.data.repository.PendingCommandConfirmation
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults
import kotlinx.coroutines.launch

data class SettingsAiMessage(
    val isUser: Boolean,
    val text: String,
    val commands: List<ExecutedCommandResult> = emptyList(),
    val pendingConfirmations: List<PendingCommandConfirmation> = emptyList(),
    val modelLabel: String = "",
    val isError: Boolean = false,
)

@Composable
fun ApiKeyAiConsoleSection(
    prefs: MaxUserPreferences,
    onSaveApiKey: suspend (String) -> Unit,
    onClearApiKey: suspend () -> Unit,
    onToggleUseCustomKey: (Boolean) -> Unit,
    onSelectCustomModel: (String) -> Unit,
    onTestConnection: suspend (rawKeyOrEmpty: String, modelId: String) -> DirectApiTestResult,
    onSendCommand: suspend (history: List<AssistantChatTurn>, prompt: String, draftKeyOrEmpty: String) -> Result<AppCommandChatOutcome>,
    lastUndoDescription: String? = null,
    onUndoLastCommand: suspend () -> Result<String> = { Result.failure(IllegalStateException("Nothing to undo.")) },
    onConfirmPendingCommands: suspend (List<PendingCommandConfirmation>) -> List<ExecutedCommandResult> = { emptyList() },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors
    val scope = rememberCoroutineScope()

    var keyDraft by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf<DirectApiTestResult?>(null) }
    var availableModels by remember { mutableStateOf(DirectGeminiApiClient.SUGGESTED_MODELS) }
    var saveNotice by remember { mutableStateOf<String?>(null) }

    var commandDraft by remember { mutableStateOf("") }
    var isRunningCommand by remember { mutableStateOf(false) }
    var isListeningMic by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }
    var consoleNotice by remember { mutableStateOf<String?>(null) }
    val consoleMessages = remember { mutableStateListOf<SettingsAiMessage>() }

    fun persistMessages() {
        val snapshot = consoleMessages.map {
            AiConsoleHistoryStore.StoredMessage(
                isUser = it.isUser,
                text = it.text,
                commands = it.commands,
                modelLabel = it.modelLabel,
                isError = it.isError,
            )
        }
        scope.launch { AiConsoleHistoryStore.save(context, snapshot) }
    }

    LaunchedEffect(Unit) {
        val loaded = AiConsoleHistoryStore.load(context)
        if (loaded.isNotEmpty() && consoleMessages.isEmpty()) {
            loaded.forEach { m ->
                consoleMessages.add(
                    SettingsAiMessage(
                        isUser = m.isUser,
                        text = m.text,
                        commands = m.commands,
                        modelLabel = m.modelLabel,
                        isError = m.isError,
                    )
                )
            }
        }
    }

    fun executeConsolePrompt(prompt: String, speakReply: Boolean) {
        val clean = prompt.trim()
        if (clean.isEmpty() || isRunningCommand) return
        commandDraft = ""
        voiceStatus = null
        consoleNotice = null
        val historySnapshot = consoleMessages.filterNot { it.isError }.map {
            AssistantChatTurn(role = if (it.isUser) "user" else "model", text = it.text)
        }
        consoleMessages.add(SettingsAiMessage(isUser = true, text = clean))
        persistMessages()
        isRunningCommand = true
        scope.launch {
            onSendCommand(historySnapshot, clean, keyDraft.trim())
                .onSuccess { outcome ->
                    consoleMessages.add(
                        SettingsAiMessage(
                            isUser = false,
                            text = outcome.reply,
                            commands = outcome.executedCommands,
                            pendingConfirmations = outcome.pendingConfirmations,
                            modelLabel = outcome.modelLabel,
                        )
                    )
                    persistMessages()
                    if (speakReply && outcome.reply.isNotBlank()) {
                        MaxAlertTtsPlayer.speakOnce(
                            context = context,
                            text = outcome.reply,
                            language = prefs.replyLanguage,
                            speechRate = prefs.ttsSpeechRate,
                            usageAlarm = false,
                        )
                    }
                }
                .onFailure { err ->
                    consoleMessages.add(
                        SettingsAiMessage(
                            isUser = false,
                            text = err.localizedMessage ?: "Command failed.",
                            modelLabel = "Error",
                            isError = true,
                        )
                    )
                    persistMessages()
                }
            isRunningCommand = false
        }
    }

    val latestExecutePrompt by rememberUpdatedState<(String, Boolean) -> Unit> { prompt, speakReply ->
        executeConsolePrompt(prompt, speakReply)
    }
    val voiceRecognizer = remember(context) {
        VoiceCommandRecognizer(
            context = context,
            onPartialResult = { partial -> commandDraft = partial },
            onFinalResult = { spoken -> latestExecutePrompt(spoken, true) },
            onError = { msg -> voiceStatus = msg },
            onStateChanged = { listening -> isListeningMic = listening },
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            MaxAlertTtsPlayer.stopTts()
            voiceStatus = "Listening — speak your command…"
            voiceRecognizer.startListening(MaxAlertTtsPlayer.localeForLanguage(prefs.replyLanguage).toLanguageTag())
        } else {
            voiceStatus = "Microphone permission required for voice commands."
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceRecognizer.destroy() }
    }

    val maskedStored = remember(prefs.encryptedCustomGeminiApiKey) {
        prefs.maskedCustomGeminiApiKey()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. API Key Configuration Card
        MaxCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = cs.primary)
                        Column {
                            Text("Custom Gemini API key", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = when {
                                    prefs.useCustomGeminiApiKey && prefs.hasCustomGeminiApiKey ->
                                        "Active · ${prefs.customGeminiModel}"
                                    prefs.hasCustomGeminiApiKey ->
                                        "Saved ($maskedStored) · using built-in AI"
                                    else ->
                                        "Optional — routes AI directly with your key"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (prefs.useCustomGeminiApiKey && prefs.hasCustomGeminiApiKey) cs.primary else cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Switch(
                        checked = prefs.useCustomGeminiApiKey && prefs.hasCustomGeminiApiKey,
                        enabled = prefs.hasCustomGeminiApiKey,
                        onCheckedChange = onToggleUseCustomKey,
                        modifier = Modifier.testTag("settings_use_custom_key_switch"),
                    )
                }

                if (prefs.hasCustomGeminiApiKey) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = cs.surfaceContainerHigh,
                        border = BorderStroke(1.dp, sem.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SAVED KEY (ENCRYPTED)", style = MaxMonoLabel, color = cs.onSurfaceVariant)
                                Text(maskedStored, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                            }
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        onClearApiKey()
                                        keyDraft = ""
                                        testStatus = null
                                        saveNotice = "API key removed from this device."
                                    }
                                },
                                modifier = Modifier.testTag("settings_remove_api_key_button"),
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, null, tint = cs.error, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Remove", color = cs.error)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = {
                        keyDraft = it
                        saveNotice = null
                    },
                    label = {
                        Text(if (prefs.hasCustomGeminiApiKey) "Replace Gemini API key" else "Enter Gemini API key")
                    },
                    placeholder = { Text("Paste key from Google AI Studio") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { showKey = !showKey },
                            modifier = Modifier.testTag("settings_api_key_visibility_toggle"),
                        ) {
                            Icon(
                                imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showKey) "Hide API key" else "Show API key",
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = sem.border,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_api_key_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val trimmed = keyDraft.trim()
                            if (trimmed.isNotEmpty()) {
                                scope.launch {
                                    onSaveApiKey(trimmed)
                                    keyDraft = ""
                                    showKey = false
                                    saveNotice = "Encrypted and saved. Custom key mode enabled."
                                    // Automatically run connection test right after saving
                                    isTesting = true
                                    val result = onTestConnection(trimmed, prefs.customGeminiModel)
                                    testStatus = result
                                    if (result.availableModels.isNotEmpty()) {
                                        availableModels = result.availableModels
                                    }
                                    if (result.ok && result.modelUsed != prefs.customGeminiModel) {
                                        onSelectCustomModel(result.modelUsed)
                                    }
                                    isTesting = false
                                }
                            }
                        },
                        enabled = keyDraft.trim().isNotEmpty() && !isTesting,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_save_api_key_button"),
                    ) {
                        Text("Save & verify")
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isTesting = true
                                saveNotice = null
                                val result = onTestConnection(keyDraft.trim(), prefs.customGeminiModel)
                                testStatus = result
                                if (result.availableModels.isNotEmpty()) {
                                    availableModels = result.availableModels
                                }
                                if (result.ok && result.modelUsed != prefs.customGeminiModel) {
                                    onSelectCustomModel(result.modelUsed)
                                }
                                isTesting = false
                            }
                        },
                        enabled = !isTesting && (keyDraft.trim().isNotEmpty() || prefs.hasCustomGeminiApiKey),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_test_api_key_button"),
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Testing…")
                        } else {
                            Text("Test key")
                        }
                    }
                }

                saveNotice?.let { msg ->
                    Text(msg, style = MaxMonoLabel, color = cs.primary)
                }

                testStatus?.let { status ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (status.ok) sem.successContainer else cs.errorContainer,
                        border = BorderStroke(
                            1.dp,
                            if (status.ok) sem.success.copy(alpha = 0.5f) else cs.error.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (status.ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (status.ok) sem.success else cs.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = status.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (status.ok) cs.onSurface else cs.onErrorContainer,
                            )
                        }
                    }
                }

                // Model selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("DIRECT API MODEL", style = MaxMonoLabel, color = cs.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        availableModels.forEach { modelId ->
                            FilterChip(
                                selected = prefs.customGeminiModel == modelId,
                                onClick = { onSelectCustomModel(modelId) },
                                label = { Text(modelId, maxLines = 1) },
                                modifier = Modifier.testTag("settings_model_$modelId"),
                            )
                        }
                    }
                }

                Text(
                    text = "Stored encrypted locally via Android Keystore, sent only to generativelanguage.googleapis.com in an HTTP header, and never included in backups or logs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        // 2. Direct Full-App AI Command Console
        MaxCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = cs.primary)
                        Column {
                            Text("AI Command Console", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Sees all tasks, notes, focus stats & settings — give commands directly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                    if (consoleMessages.isNotEmpty()) {
                        TextButton(onClick = {
                            consoleMessages.clear()
                            consoleNotice = null
                            scope.launch { AiConsoleHistoryStore.clear(context) }
                        }) {
                            Text("Clear")
                        }
                    }
                }

                if (!lastUndoDescription.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = cs.surfaceContainerHigh,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = lastUndoDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        onUndoLastCommand()
                                            .onSuccess { msg -> consoleNotice = msg }
                                            .onFailure { err -> consoleNotice = err.message ?: "Nothing to undo." }
                                    }
                                },
                                modifier = Modifier.testTag("settings_ai_undo_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Undo")
                            }
                        }
                    }
                }
                consoleNotice?.let { n ->
                    Text(n, style = MaxMonoLabel, color = cs.primary)
                }
                voiceStatus?.let { v ->
                    Text(v, style = MaxMonoLabel, color = cs.primary)
                }

                val quickPrompts = listOf(
                    "Summarize my day",
                    "What's overdue?",
                    "Show focus stats",
                    "Add task: Review notes tomorrow 9am",
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    quickPrompts.forEach { suggestion ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                if (!isRunningCommand) {
                                    commandDraft = suggestion
                                }
                            },
                            label = { Text(suggestion, maxLines = 1) },
                        )
                    }
                }

                if (consoleMessages.isNotEmpty()) {
                    HorizontalDivider(color = sem.border)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        consoleMessages.takeLast(12).forEachIndexed { visibleIdx, msg ->
                            val realIdx = (consoleMessages.size - minOf(12, consoleMessages.size)) + visibleIdx
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (!msg.isUser && msg.modelLabel.isNotBlank()) {
                                    Text(msg.modelLabel.uppercase(), style = MaxMonoLabel, color = if (msg.isError) cs.error else cs.primary)
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = when {
                                        msg.isUser -> cs.primary
                                        msg.isError -> cs.errorContainer
                                        else -> cs.surfaceContainerHigh
                                    },
                                    border = if (msg.isUser) null else BorderStroke(1.dp, if (msg.isError) cs.error.copy(alpha = 0.4f) else sem.border),
                                ) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = when {
                                            msg.isUser -> cs.onPrimary
                                            msg.isError -> cs.onErrorContainer
                                            else -> cs.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                                if (msg.commands.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        msg.commands.forEach { cmd ->
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = if (cmd.ok) sem.successContainer else cs.errorContainer,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (cmd.ok) sem.success.copy(alpha = 0.45f) else cs.error.copy(alpha = 0.45f),
                                                ),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = if (cmd.ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                                        contentDescription = null,
                                                        tint = if (cmd.ok) sem.success else cs.error,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        text = cmd.summary,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = if (cmd.ok) cs.onSurface else cs.onErrorContainer,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (msg.pendingConfirmations.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        msg.pendingConfirmations.forEach { pending ->
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = cs.errorContainer,
                                                border = BorderStroke(1.dp, cs.error.copy(alpha = 0.5f)),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = "Confirm: ${pending.label}",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = cs.onErrorContainer,
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Button(
                                                            onClick = {
                                                                scope.launch {
                                                                    val res = onConfirmPendingCommands(listOf(pending))
                                                                    if (realIdx in consoleMessages.indices) {
                                                                        val cur = consoleMessages[realIdx]
                                                                        consoleMessages[realIdx] = cur.copy(
                                                                            commands = cur.commands + res,
                                                                            pendingConfirmations = cur.pendingConfirmations.filterNot { it.id == pending.id },
                                                                        )
                                                                        persistMessages()
                                                                    }
                                                                    consoleNotice = res.firstOrNull()?.summary
                                                                }
                                                            },
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = cs.error,
                                                                contentColor = cs.onError,
                                                            ),
                                                            modifier = Modifier.height(48.dp),
                                                        ) { Text("Confirm") }
                                                        TextButton(
                                                            onClick = {
                                                                if (realIdx in consoleMessages.indices) {
                                                                    val cur = consoleMessages[realIdx]
                                                                    consoleMessages[realIdx] = cur.copy(
                                                                        pendingConfirmations = cur.pendingConfirmations.filterNot { it.id == pending.id },
                                                                    )
                                                                }
                                                                consoleNotice = "Cancelled: ${pending.label}"
                                                            },
                                                            modifier = Modifier.height(48.dp),
                                                        ) { Text("Cancel", color = cs.onErrorContainer) }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = sem.border)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = commandDraft,
                        onValueChange = { commandDraft = it },
                        placeholder = { Text("Command MAX (e.g. 'Complete Gym' or 'Plan my day')", fontSize = 13.sp) },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = cs.primary,
                            unfocusedBorderColor = sem.border,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_ai_command_input"),
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isListeningMic) cs.error else cs.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (isListeningMic) cs.error else sem.border),
                        onClick = {
                            if (isListeningMic) {
                                voiceRecognizer.stopListening()
                                voiceStatus = null
                            } else if (!isRunningCommand) {
                                val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                    PackageManager.PERMISSION_GRANTED
                                if (hasMic) {
                                    MaxAlertTtsPlayer.stopTts()
                                    voiceStatus = "Listening — speak your command…"
                                    voiceRecognizer.startListening(MaxAlertTtsPlayer.localeForLanguage(prefs.replyLanguage).toLanguageTag())
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("settings_ai_mic_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isListeningMic) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = if (isListeningMic) "Stop listening" else "Speak AI command",
                                tint = if (isListeningMic) cs.onError else cs.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (commandDraft.isNotBlank() && !isRunningCommand) cs.primary else cs.surfaceContainerHigh,
                        onClick = {
                            executeConsolePrompt(commandDraft, speakReply = false)
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("settings_ai_command_send"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isRunningCommand) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = cs.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send command",
                                    tint = if (commandDraft.isNotBlank()) cs.onPrimary else sem.textDisabled,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
