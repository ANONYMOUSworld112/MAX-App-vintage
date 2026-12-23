package com.example.features.settings

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.net.toUri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.core.common.DeviceManufacturerHelper
import com.example.core.common.TimeFormatters
import com.example.core.datastore.MaxUserPreferences
import com.example.core.datastore.NotificationAlertMode
import com.example.core.datastore.ReplyLanguage
import com.example.core.datastore.ThemeMode
import com.example.core.datastore.VoiceProvider
import com.example.core.design.MaxCard
import com.example.core.notifications.MaxAlertTtsPlayer
import com.example.domain.models.AlarmHealthStatus
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults
import androidx.compose.material3.OutlinedTextField

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Storage
import com.example.core.design.MaxPrimaryButton
import com.example.core.design.MaxSecondaryButton
import com.example.data.repository.AppCommandChatOutcome
import com.example.data.repository.AssistantChatTurn
import com.example.data.repository.DirectApiTestResult
import com.example.data.repository.ExecutedCommandResult
import com.example.data.repository.PendingCommandConfirmation
import com.example.features.alarm.AlarmActivity
import com.example.core.common.MaxConstants
import com.example.ui.theme.MaxColorPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: MaxUserPreferences,
    alarmHealth: AlarmHealthStatus,
    totalAudioBytes: Long,
    onThemeModeChange: (ThemeMode) -> Unit,
    onReplyLanguageChange: (ReplyLanguage) -> Unit,
    onMorningBriefingEnabledChange: (Boolean) -> Unit,
    onMorningBriefingTimeChange: (Int, Int) -> Unit,
    onEveningShutdownEnabledChange: (Boolean) -> Unit,
    onEveningShutdownTimeChange: (Int, Int) -> Unit,
    onDefaultAlertModeChange: (NotificationAlertMode) -> Unit,
    onDefaultNotificationSoundChange: (String?, String) -> Unit,
    onReadBriefingsAloudChange: (Boolean) -> Unit,
    onTtsSpeechRateChange: (Float) -> Unit,
    onAiEnabledChange: (Boolean) -> Unit,
    onPersistentNotifChange: (Boolean) -> Unit,
    onScheduleTestAlarm: () -> Unit,
    onRefreshHealth: () -> Unit,
    onOpenAppearance: () -> Unit = {},
    onOpenMemoryManager: () -> Unit = {},
    onDailyFocusGoalChange: (Int) -> Unit = {},
    onPomodoroEnabledChange: (Boolean) -> Unit = {},
    onPomodoroBreakLengthsChange: (shortMin: Int, longMin: Int) -> Unit = { _, _ -> },
    onBiometricAppLockChange: (Boolean) -> Unit = {},
    onAutoPersonalityAccentChange: (Boolean) -> Unit = {},
    suggestedBackupFileName: String = "max_backup.json",
    backupStatusText: String? = null,
    isBackupBusy: Boolean = false,
    onExportBackup: (Uri) -> Unit = {},
    onImportBackup: (Uri) -> Unit = {},
    onSaveCustomApiKey: suspend (String) -> Unit = {},
    onClearCustomApiKey: suspend () -> Unit = {},
    onToggleUseCustomApiKey: (Boolean) -> Unit = {},
    onSelectCustomModel: (String) -> Unit = {},
    onTestCustomApiKey: suspend (String, String) -> DirectApiTestResult = { _, m -> DirectApiTestResult(false, m, "Unavailable") },
    onRunAiCommand: suspend (List<AssistantChatTurn>, String, String) -> Result<AppCommandChatOutcome> = { _, _, _ ->
        Result.failure(IllegalStateException("AI command engine unavailable"))
    },
    lastUndoDescription: String? = null,
    onUndoLastAiCommand: suspend () -> Result<String> = { Result.failure(IllegalStateException("Nothing to undo.")) },
    onConfirmPendingAiCommands: suspend (List<PendingCommandConfirmation>) -> List<ExecutedCommandResult> = { emptyList() },
    onDefaultSnoozeMinutesChange: (Int) -> Unit = {},
    onSelectVoiceProvider: (VoiceProvider) -> Unit = {},
    onSelectGeminiVoice: (String) -> Unit = {},
    onSaveElevenLabsKey: suspend (String) -> Unit = {},
    onClearElevenLabsKey: suspend () -> Unit = {},
    onSaveElevenLabsVoiceId: (String) -> Unit = {},
    onSaveOpenAiKey: suspend (String) -> Unit = {},
    onClearOpenAiKey: suspend () -> Unit = {},
    onSelectOpenAiVoice: (String) -> Unit = {},
    onLockAppNow: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val activePalette = if (prefs.autoPersonalityAccent) {
        MaxColorPalette.forProfile(prefs.activeProfileId, prefs.themePaletteId)
    } else {
        MaxColorPalette.fromId(prefs.themePaletteId)
    }
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val oem = remember { DeviceManufacturerHelper.getGuidance() }
    var testAlarmMessage by remember { mutableStateOf<String?>(null) }
    var editingTimeFor by remember { mutableStateOf<String?>(null) } // "morning" or "evening"
    var previewText by remember { mutableStateOf("Time for your MAX reminder.") }
    var isPreviewPlaying by remember { mutableStateOf(false) }
    val semantics = MaxThemeDefaults.semanticColors
    val cs = MaterialTheme.colorScheme

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val pickedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (pickedUri == null) {
                onDefaultNotificationSoundChange(null, "System default")
            } else {
                val title = MaxAlertTtsPlayer.resolveSoundTitle(context, pickedUri)
                onDefaultNotificationSoundChange(pickedUri.toString(), title)
            }
        }
    }

    val audioFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { pickedUri ->
        if (pickedUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    pickedUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val title = MaxAlertTtsPlayer.resolveSoundTitle(context, pickedUri)
            onDefaultNotificationSoundChange(pickedUri.toString(), title)
        }
    }

    if (onBack != null) {
        BackHandler {
            MaxAlertTtsPlayer.stopAll()
            onBack()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onRefreshHealth()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            MaxAlertTtsPlayer.stopAll()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "settings_title") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = androidx.compose.ui.unit.TextUnit(40f, androidx.compose.ui.unit.TextUnitType.Sp),
                                lineHeight = androidx.compose.ui.unit.TextUnit(41f, androidx.compose.ui.unit.TextUnitType.Sp),
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                letterSpacing = androidx.compose.ui.unit.TextUnit(-1.2f, androidx.compose.ui.unit.TextUnitType.Sp),
                            ),
                            color = cs.onSurface,
                        )
                        if (onBack != null) {
                            androidx.compose.material3.Surface(
                                shape = MaterialTheme.shapes.small,
                                color = cs.background,
                                border = androidx.compose.foundation.BorderStroke(1.dp, cs.onSurface),
                                onClick = onBack,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("settings_back_button"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                ) {
                                    Text(
                                        text = "Done",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = cs.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    androidx.compose.material3.HorizontalDivider(thickness = 1.dp, color = cs.onSurface)
                }
            }

            // 1. Appearance & Themes
            item(key = "sec_appearance") { SettingsGroupLabel("APPEARANCE & THEMES") }
            item(key = "theme") {
                MaxCard(onClick = onOpenAppearance) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Theme & accent palette", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${activePalette.displayName}${if (prefs.autoPersonalityAccent) " · Auto" else ""} · ${prefs.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                    style = MaxMonoLabel,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary,
                                MaterialTheme.colorScheme.tertiary,
                            ).forEach { swatch ->
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(swatch, CircleShape)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open appearance picker",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    val modes = ThemeMode.entries
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                                selected = prefs.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}"),
                            ) {
                                Text(mode.name.lowercase().replaceFirstChar { it.uppercase() })
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    MaxSecondaryButton(
                        text = "Customize themes (10 palettes)",
                        onClick = onOpenAppearance,
                        icon = Icons.Rounded.Palette,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_appearance"),
                    )
                }
            }

            // 2. Language
            item(key = "sec_language") { SettingsGroupLabel("LANGUAGE") }
            item(key = "reply_language") {
                MaxCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Translate, null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("AI reply language", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "App UI stays in English; Gemini replies use your chosen language.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReplyLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = prefs.replyLanguage == lang,
                                onClick = { onReplyLanguageChange(lang) },
                                label = { Text(lang.label) },
                                modifier = Modifier.testTag("settings_lang_${lang.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // 3. Daily Rhythm
            item(key = "sec_daily_rhythm") { SettingsGroupLabel("DAILY RHYTHM") }
            item(key = "daily_rhythm") {
                MaxCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Schedule, null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Daily rhythm notifications", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Opt-in local digest summaries for tasks, revisions, and client follow-ups.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Morning briefing", style = MaterialTheme.typography.titleSmall)
                            TextButton(
                                onClick = { editingTimeFor = "morning" },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.testTag("settings_morning_time_button"),
                            ) {
                                Text(
                                    text = "Time: ${TimeFormatters.formatHourMinute(prefs.morningBriefingHour, prefs.morningBriefingMinute)}",
                                    style = MaxMonoLabel,
                                )
                            }
                        }
                        Switch(
                            checked = prefs.morningBriefingEnabled,
                            onCheckedChange = onMorningBriefingEnabledChange,
                            modifier = Modifier.testTag("settings_morning_switch"),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Evening shutdown", style = MaterialTheme.typography.titleSmall)
                            TextButton(
                                onClick = { editingTimeFor = "evening" },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.testTag("settings_evening_time_button"),
                            ) {
                                Text(
                                    text = "Time: ${TimeFormatters.formatHourMinute(prefs.eveningShutdownHour, prefs.eveningShutdownMinute)}",
                                    style = MaxMonoLabel,
                                )
                            }
                        }
                        Switch(
                            checked = prefs.eveningShutdownEnabled,
                            onCheckedChange = onEveningShutdownEnabledChange,
                            modifier = Modifier.testTag("settings_evening_switch"),
                        )
                    }
                }
            }

            // 4. Notifications
            item(key = "sec_notifications") { SettingsGroupLabel("NOTIFICATIONS") }
            item(key = "alert_delivery") {
                MaxCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Notification & reminder alerts", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Play a custom sound or have MAX read your reminder text aloud.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val alertModes = NotificationAlertMode.entries
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        alertModes.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(idx, alertModes.size),
                                selected = prefs.defaultAlertMode == mode,
                                onClick = { onDefaultAlertModeChange(mode) },
                                modifier = Modifier.testTag("settings_alert_mode_${mode.name.lowercase()}"),
                            ) {
                                Text(mode.label, maxLines = 1)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Default sound", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = prefs.defaultNotificationSoundTitle,
                                style = MaxMonoLabel,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (!prefs.defaultNotificationSoundUri.isNullOrBlank()) {
                            TextButton(
                                onClick = { onDefaultNotificationSoundChange(null, "System default") },
                                modifier = Modifier.testTag("settings_sound_reset_button"),
                            ) { Text("Reset") }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val existingUri = prefs.defaultNotificationSoundUri?.let { runCatching { it.toUri() }.getOrNull() }
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION or RingtoneManager.TYPE_ALARM)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose MAX alert sound")
                                    if (existingUri != null) {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
                                    }
                                }
                                runCatching { ringtonePickerLauncher.launch(intent) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_pick_ringtone_button"),
                        ) {
                            Icon(Icons.Rounded.MusicNote, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ringtone", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching { audioFilePickerLauncher.launch(arrayOf("audio/*")) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_pick_audio_button"),
                        ) {
                            Icon(Icons.Rounded.AudioFile, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Audio file", maxLines = 1)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Voice speed (uses ${prefs.replyLanguage.label})", style = MaxMonoLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.85f to "Slow", 1.0f to "Normal", 1.2f to "Fast").forEach { (rate, label) ->
                            val selected = kotlin.math.abs(prefs.ttsSpeechRate - rate) < 0.05f
                            FilterChip(
                                selected = selected,
                                onClick = { onTtsSpeechRateChange(rate) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("settings_tts_rate_$label"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Read daily briefings aloud", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Opt-in voice announcement for morning and evening digests.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.readBriefingsAloud,
                            onCheckedChange = onReadBriefingsAloudChange,
                            modifier = Modifier.testTag("settings_briefing_tts_switch"),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = previewText,
                        onValueChange = { previewText = it },
                        label = { Text("Preview spoken text") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (isPreviewPlaying) {
                                MaxAlertTtsPlayer.stopAll()
                                isPreviewPlaying = false
                            } else {
                                isPreviewPlaying = true
                                val soundUri = MaxAlertTtsPlayer.resolveSoundUri(
                                    reminderSoundUri = null,
                                    globalDefaultSoundUri = prefs.defaultNotificationSoundUri,
                                    fallbackRingtoneType = RingtoneManager.TYPE_NOTIFICATION,
                                )
                                when (prefs.defaultAlertMode) {
                                    NotificationAlertMode.SOUND -> {
                                        MaxAlertTtsPlayer.playSoundOnce(
                                            context = context,
                                            soundUri = soundUri,
                                            fallbackType = RingtoneManager.TYPE_NOTIFICATION,
                                            usageAlarm = false,
                                            onComplete = { isPreviewPlaying = false },
                                        )
                                    }
                                    NotificationAlertMode.SPEAK -> {
                                        MaxAlertTtsPlayer.speakOnce(
                                            context = context,
                                            text = previewText.ifBlank { "Time for your MAX reminder." },
                                            language = prefs.replyLanguage,
                                            speechRate = prefs.ttsSpeechRate,
                                            usageAlarm = false,
                                            onComplete = { isPreviewPlaying = false },
                                        )
                                    }
                                    NotificationAlertMode.SOUND_AND_SPEAK -> {
                                        MaxAlertTtsPlayer.playSoundOnce(
                                            context = context,
                                            soundUri = soundUri,
                                            fallbackType = RingtoneManager.TYPE_NOTIFICATION,
                                            usageAlarm = false,
                                            onComplete = {
                                                MaxAlertTtsPlayer.speakOnce(
                                                    context = context,
                                                    text = previewText.ifBlank { "Time for your MAX reminder." },
                                                    language = prefs.replyLanguage,
                                                    speechRate = prefs.ttsSpeechRate,
                                                    usageAlarm = false,
                                                    onComplete = { isPreviewPlaying = false },
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_preview_alert_button"),
                    ) {
                        Icon(
                            imageVector = if (isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPreviewPlaying) "Stop preview" else "Test ${prefs.defaultAlertMode.label.lowercase()}")
                    }
                }
            }

            // 5. AI & Personalities
            item(key = "sec_ai") { SettingsGroupLabel("AI & PERSONALITIES") }
            item(key = "ai_gateway") {
                MaxCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Gemini AI processing", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (prefs.useCustomGeminiApiKey && prefs.hasCustomGeminiApiKey) {
                                        "Custom Gemini API Key (${prefs.customGeminiModel})"
                                    } else {
                                        "Firebase AI Logic · App Check attested"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (prefs.useCustomGeminiApiKey && prefs.hasCustomGeminiApiKey) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                        Switch(
                            checked = prefs.aiProcessingEnabled,
                            onCheckedChange = onAiEnabledChange,
                            modifier = Modifier.testTag("settings_ai_switch"),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    val ratio = (prefs.aiUsageCount.toFloat() / prefs.aiMonthlyLimit.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Monthly quota (${prefs.aiUsageMonthKey})", style = MaterialTheme.typography.labelSmall)
                        Text("${prefs.aiUsageCount} / ${prefs.aiMonthlyLimit}", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Est. tokens this install: ${prefs.totalAiInputTokens} in / ${prefs.totalAiOutputTokens} out",
                        style = MaxMonoLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item(key = "ai_api_key_console") {
                ApiKeyAiConsoleSection(
                    prefs = prefs,
                    onSaveApiKey = onSaveCustomApiKey,
                    onClearApiKey = onClearCustomApiKey,
                    onToggleUseCustomKey = onToggleUseCustomApiKey,
                    onSelectCustomModel = onSelectCustomModel,
                    onTestConnection = onTestCustomApiKey,
                    onSendCommand = onRunAiCommand,
                    lastUndoDescription = lastUndoDescription,
                    onUndoLastCommand = onUndoLastAiCommand,
                    onConfirmPendingCommands = onConfirmPendingAiCommands,
                )
            }
            item(key = "ai_voice_provider") {
                VoiceApiSection(
                    prefs = prefs,
                    onSelectVoiceProvider = onSelectVoiceProvider,
                    onSelectGeminiVoice = onSelectGeminiVoice,
                    onSaveElevenLabsKey = onSaveElevenLabsKey,
                    onClearElevenLabsKey = onClearElevenLabsKey,
                    onSaveElevenLabsVoiceId = onSaveElevenLabsVoiceId,
                    onSaveOpenAiKey = onSaveOpenAiKey,
                    onClearOpenAiKey = onClearOpenAiKey,
                    onSelectOpenAiVoice = onSelectOpenAiVoice,
                )
            }

            // 6. Memory Management
            item(key = "sec_memory") { SettingsGroupLabel("MEMORY MANAGEMENT") }
            item(key = "multi_memory") {
                MaxCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Psychology, null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Personality memory", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Manage isolated memory databases for Student, Founder, Personal, Developer, and custom profiles.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenMemoryManager,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_memory_manager"),
                    ) {
                        Text("Open Memory Manager")
                    }
                }
            }

            // Alarm Health Screen (spec 6.4 / 13)
            item(key = "alarm_health") {
                MaxCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Alarm, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Alarm health", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(onClick = onRefreshHealth) { Text("Recheck") }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HealthRow("Notifications allowed", alarmHealth.notificationsGranted, semantics.success, semantics.warning)
                    HealthRow("Exact alarms allowed", alarmHealth.exactAlarmsAllowed, semantics.success, semantics.warning)
                    HealthRow("Microphone granted", alarmHealth.microphoneGranted, semantics.success, semantics.warning)
                    HealthRow("Battery unrestricted", alarmHealth.batteryUnrestricted, semantics.success, semantics.warning)
                    HealthRow("Full-screen alarm intent", alarmHealth.fullScreenIntentAllowed, semantics.success, semantics.warning)

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                data = "package:${context.packageName}".toUri()
                                            }
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("Exact alarm") }
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                            }
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("Notifications") }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                                data = "package:${context.packageName}".toUri()
                                            }
                                        )
                                    }
                                } else {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) "Full-screen" else "Battery") }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("Battery opt.") }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onScheduleTestAlarm()
                            testAlarmMessage = if (!alarmHealth.notificationsGranted) {
                                "Scheduled for 5s, but Notifications are OFF — enable them to see/hear alerts."
                            } else if (!alarmHealth.exactAlarmsAllowed) {
                                "Scheduled (inexact mode) for 5s. Allow Exact Alarms for precision."
                            } else {
                                "Test alarm scheduled for 5 seconds from now."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_test_alarm_button"),
                    ) { Text("Test alarm (5 seconds)") }
                    testAlarmMessage?.let {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(it, style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val previewIntent = Intent(context, AlarmActivity::class.java).apply {
                                putExtra(MaxConstants.EXTRA_ACTION_ID, AlarmActivity.PREVIEW_ALARM_ACTION_ID)
                            }
                            runCatching { context.startActivity(previewIntent) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_preview_alarm_screen_button"),
                    ) {
                        Text("Preview Alarm Screen")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Default snooze duration", style = MaxMonoLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(5, 10, 15, 30).forEach { mins ->
                            FilterChip(
                                selected = prefs.defaultSnoozeMinutes == mins,
                                onClick = { onDefaultSnoozeMinutesChange(mins) },
                                label = { Text("${mins}m") },
                                modifier = Modifier.testTag("settings_snooze_duration_$mins"),
                            )
                        }
                    }
                }
            }

            // Focus & Pomodoro configuration
            item(key = "sec_focus") { SettingsGroupLabel("FOCUS & POMODORO") }
            item(key = "focus_settings") {
                MaxCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Daily focus goal", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(30, 60, 90, 120, 180).forEach { mins ->
                                FilterChip(
                                    selected = prefs.dailyFocusGoalMinutes == mins,
                                    onClick = { onDailyFocusGoalChange(mins) },
                                    label = { Text("${mins}m") },
                                    modifier = Modifier.testTag("settings_focus_goal_$mins"),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pomodoro break cycles", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Auto-start breaks after each focus block (long break every 4 cycles).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = prefs.pomodoroEnabled,
                                onCheckedChange = onPomodoroEnabledChange,
                                modifier = Modifier.testTag("settings_pomodoro_switch"),
                            )
                        }
                        if (prefs.pomodoroEnabled) {
                            Text("Short break", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(3, 5, 10, 15).forEach { mins ->
                                    FilterChip(
                                        selected = prefs.pomodoroShortBreakMinutes == mins,
                                        onClick = { onPomodoroBreakLengthsChange(mins, prefs.pomodoroLongBreakMinutes) },
                                        label = { Text("${mins}m") },
                                    )
                                }
                            }
                            Text("Long break", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(10, 15, 20, 30).forEach { mins ->
                                    FilterChip(
                                        selected = prefs.pomodoroLongBreakMinutes == mins,
                                        onClick = { onPomodoroBreakLengthsChange(prefs.pomodoroShortBreakMinutes, mins) },
                                        label = { Text("${mins}m") },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Recording & Reliability
            item(key = "sec_recording") { SettingsGroupLabel("RECORDING") }
            item(key = "capture_routes") {
                MaxCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.primary)
                        Text("Capture launch routes", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Persistent notification shortcut", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Opt-in one-tap capture in your notification shade.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.persistentCaptureNotification,
                            onCheckedChange = onPersistentNotifChange,
                            modifier = Modifier.testTag("settings_persistent_notif_switch"),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Other active routes: Quick Settings Tile, Home/Lock Widget, Launcher Shortcut, Assistant Role (opt-in).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Device Brand Guidance
            item(key = "oem_guide") {
                MaxCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Smartphone, null, tint = MaterialTheme.colorScheme.primary)
                        Text("Device guide · ${oem.brandLabel}", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    oem.batterySteps.forEachIndexed { idx, line ->
                        Text("${idx + 1}. $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 2.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = "package:${context.packageName}".toUri()
                                }
                            )
                        }
                    }) { Text("Open App Settings") }
                }
            }

            // 8. Privacy & Security + 9. Storage + 10. About MAX
            item(key = "sec_privacy") { SettingsGroupLabel("PRIVACY & SECURITY") }
            item(key = "privacy_storage") {
                val canAuth = remember(context) { com.example.core.security.MaxAppLock.canAuthenticate(context) }
                MaxCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, null, tint = MaterialTheme.colorScheme.primary)
                        Text("Privacy & local-first protection", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric / PIN app lock", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (canAuth) "Require fingerprint, face, or PIN whenever MAX reopens."
                                else "Set a device screen lock or fingerprint in Android Settings to enable.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.biometricAppLockEnabled,
                            enabled = canAuth || prefs.biometricAppLockEnabled,
                            onCheckedChange = onBiometricAppLockChange,
                            modifier = Modifier.testTag("settings_biometric_lock_switch"),
                        )
                    }
                    if (prefs.biometricAppLockEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onLockAppNow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_lock_now_button"),
                        ) {
                            Text("Lock & re-verify now")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Recordings stay in app-private storage (.nomedia protected). Memories are isolated per profile and protected by Android Keystore AES-256-GCM encryption.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "sec_storage") { SettingsGroupLabel("BACKUP & STORAGE") }
            item(key = "backup_card") {
                MaxCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Storage, null, tint = cs.primary)
                            Text("Local backup & restore", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Export all notes, transcripts, tasks, memories, study cards, clients, and focus logs to a local JSON file, or restore anytime with zero permissions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MaxPrimaryButton(
                                text = if (isBackupBusy) "Working…" else "Export JSON",
                                enabled = !isBackupBusy,
                                onClick = { exportBackupLauncher.launch(suggestedBackupFileName) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_export_backup"),
                            )
                            MaxSecondaryButton(
                                text = "Restore",
                                enabled = !isBackupBusy,
                                onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_import_backup"),
                            )
                        }
                        if (!backupStatusText.isNullOrBlank()) {
                            Text(
                                text = backupStatusText,
                                style = MaxMonoLabel,
                                color = cs.primary,
                            )
                        }
                    }
                }
            }
            item(key = "storage_card") {
                MaxCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Storage, null, tint = MaterialTheme.colorScheme.primary)
                        Text("Local audio footprint", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = TimeFormatters.formatBytes(totalAudioBytes),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Stored securely inside MAX app-private files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "sec_about") { SettingsGroupLabel("ABOUT MAX") }
            item(key = "about_card") {
                MaxCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("MAX Personal Assistant", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Dark-first design system · ${activePalette.displayName}",
                                style = MaxMonoLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Voice capture, permanent Idea Vault, Action Engine, multi-personality isolated memory, and Gemini AI workflows built for focus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    editingTimeFor?.let { target ->
        val isEvening = target == "evening"
        val pickerState = rememberTimePickerState(
            initialHour = if (isEvening) prefs.eveningShutdownHour else prefs.morningBriefingHour,
            initialMinute = if (isEvening) prefs.eveningShutdownMinute else prefs.morningBriefingMinute,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { editingTimeFor = null },
            title = { Text(if (isEvening) "Evening shutdown time" else "Morning briefing time") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                Button(
                    onClick = {
                        if (isEvening) {
                            onEveningShutdownTimeChange(pickerState.hour, pickerState.minute)
                        } else {
                            onMorningBriefingTimeChange(pickerState.hour, pickerState.minute)
                        }
                        editingTimeFor = null
                    },
                    modifier = Modifier.testTag("settings_time_picker_confirm"),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingTimeFor = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SettingsGroupLabel(title: String) {
    Text(
        text = title,
        style = MaxMonoLabel,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
    )
}

@Composable
private fun HealthRow(
    label: String,
    ok: Boolean,
    okColor: androidx.compose.ui.graphics.Color,
    warnColor: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = if (ok) "Ready" else "Needs attention",
                tint = if (ok) okColor else warnColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (ok) "OK" else "Missing",
                style = MaxMonoLabel,
                color = if (ok) okColor else warnColor,
            )
        }
    }
}
