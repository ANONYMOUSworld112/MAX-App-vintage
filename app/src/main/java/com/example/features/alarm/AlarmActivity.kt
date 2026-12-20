package com.example.features.alarm

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.MaxApplication
import com.example.core.common.MaxConstants
import com.example.core.common.TimeFormatters
import com.example.core.datastore.NotificationAlertMode
import com.example.core.design.MaxCard
import com.example.core.notifications.MaxAlertTtsPlayer
import com.example.domain.models.ActionItem
import com.example.domain.models.DismissChallenge
import com.example.domain.models.ReminderAlertMode
import com.example.domain.models.VaultNote
import com.example.services.audio_playback.AudioPlaybackService
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxMonoTimer
import com.example.ui.theme.MaxTheme
import android.media.RingtoneManager
import kotlinx.coroutines.launch

/**
 * Full-screen alarm activity displaying reminder title, due time,
 * Hear the idea (bounded clip playback returning to Done/Snooze), and Done/Snooze controls.
 */
class AlarmActivity : ComponentActivity() {
    private var currentAlarmId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
        enableEdgeToEdge()
        val alarmId = intent.getStringExtra(MaxConstants.EXTRA_ALARM_ID).orEmpty()
        currentAlarmId = alarmId
        val actionId = intent.getStringExtra(MaxConstants.EXTRA_ACTION_ID).orEmpty()
        val container = (application as MaxApplication).container

        setContent {
            var actionItem by remember { mutableStateOf<ActionItem?>(null) }
            var linkedNote by remember { mutableStateOf<VaultNote?>(null) }
            var showChallenge by remember { mutableStateOf(false) }
            var activeMode by remember { mutableStateOf(NotificationAlertMode.SOUND) }
            var spokenPreview by remember { mutableStateOf("") }

            LaunchedEffect(actionId, alarmId) {
                val prefs = container.preferencesRepository.getSnapshot()
                val loaded = if (actionId != "max_diagnostic_test_alarm") {
                    container.actionRepository.getActionById(actionId)
                } else null
                actionItem = loaded
                val srcId = loaded?.sourceNoteId
                if (srcId != null && !loaded.sourceNoteDeleted) {
                    linkedNote = container.noteRepository.getNoteById(srcId)
                }
                val title = loaded?.title ?: if (actionId == "max_diagnostic_test_alarm") {
                    "MAX Diagnostic Test Alarm"
                } else "Scheduled reminder"
                val effectiveMode = MaxAlertTtsPlayer.resolveEffectiveAlertMode(
                    reminderMode = loaded?.alertMode ?: ReminderAlertMode.DEFAULT,
                    globalDefault = prefs.defaultAlertMode,
                )
                val soundUri = MaxAlertTtsPlayer.resolveSoundUri(
                    reminderSoundUri = loaded?.customSoundUri,
                    globalDefaultSoundUri = prefs.defaultNotificationSoundUri,
                    fallbackRingtoneType = RingtoneManager.TYPE_ALARM,
                )
                val spoken = MaxAlertTtsPlayer.resolveSpokenText(
                    customSpokenText = loaded?.spokenText.orEmpty(),
                    title = title,
                    notes = loaded?.notes.orEmpty(),
                )
                activeMode = effectiveMode
                spokenPreview = spoken
                if (alarmId.isNotBlank()) {
                    AlarmRingtoneController.start(
                        context = this@AlarmActivity,
                        alarmId = alarmId,
                        alertMode = effectiveMode,
                        soundUri = soundUri,
                        spokenText = spoken,
                        language = prefs.replyLanguage,
                        speechRate = prefs.ttsSpeechRate,
                    )
                }
            }

            val playback by AudioPlaybackService.playbackState.collectAsStateWithLifecycle()
            val ctx = LocalContext.current

            fun clearNotification() {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(alarmId.hashCode())
            }

            fun completeAlarm() {
                AlarmRingtoneController.stop(alarmId.ifBlank { null })
                AudioPlaybackService.stop(ctx)
                clearNotification()
                lifecycleScope.launch {
                    if (actionId == "max_diagnostic_test_alarm") {
                        container.alarmScheduler.cancelForAction(actionId)
                    } else {
                        container.actionRepository.setCompleted(actionId, true)
                    }
                    finish()
                }
            }

            fun snoozeAlarm() {
                AlarmRingtoneController.stop(alarmId.ifBlank { null })
                AudioPlaybackService.stop(ctx)
                clearNotification()
                lifecycleScope.launch {
                    container.alarmScheduler.snoozeAlarm(alarmId)
                    finish()
                }
            }

            MaxTheme(darkTheme = true) {
                val title = actionItem?.title ?: if (actionId == "max_diagnostic_test_alarm") {
                    "MAX Diagnostic Test Alarm"
                } else {
                    "Reminder"
                }
                val dueMs = actionItem?.dueAtMs ?: System.currentTimeMillis()
                val sourceNoteDeleted = actionItem?.sourceNoteDeleted == true
                val hasClip = linkedNote != null && !sourceNoteDeleted
                val isPlayingClip = playback.isPlaying && playback.noteId == linkedNote?.id

                LaunchedEffect(isPlayingClip) {
                    if (isPlayingClip) {
                        AlarmRingtoneController.pauseForClip()
                    } else if (currentAlarmId.isNotBlank() && !isFinishing) {
                        AlarmRingtoneController.resumeAfterClip(ctx)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = "Alarm ringing",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = TimeFormatters.formatTime(dueMs),
                        style = MaxMonoTimer,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    if (activeMode == NotificationAlertMode.SPEAK || activeMode == NotificationAlertMode.SOUND_AND_SPEAK) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Reading aloud: \"${spokenPreview.take(120)}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // Re-listen to the originating idea clip (Invariant I3: handles deleted note cleanly)
                    if (actionItem?.sourceNoteId != null) {
                        MaxCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            if (sourceNoteDeleted || !hasClip) {
                                Text(
                                    text = "Original deleted",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "The source voice note was removed, but your alarm kept working reliably.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                val note = linkedNote!!
                                val start = actionItem?.sourceStartMs ?: 0L
                                val end = actionItem?.sourceEndMs?.takeIf { it > start }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Source Idea",
                                            style = MaxMonoLabel,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = note.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            if (isPlayingClip) {
                                                AudioPlaybackService.stop(ctx)
                                                AlarmRingtoneController.resumeAfterClip(ctx)
                                            } else {
                                                AlarmRingtoneController.pauseForClip()
                                                AudioPlaybackService.play(
                                                    context = ctx,
                                                    noteId = note.id,
                                                    audioPath = note.audioPath,
                                                    title = note.title,
                                                    startMs = start,
                                                    endMs = end,
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("alarm_hear_idea_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingClip) Icons.Rounded.Stop else Icons.Rounded.GraphicEq,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isPlayingClip) "Stop clip" else "Hear the idea")
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (showChallenge) {
                        val challenge = actionItem?.dismissChallenge ?: DismissChallenge.TAP
                        DismissChallengeCard(
                            challenge = challenge,
                            onPassed = { completeAlarm() },
                            onCancel = { showChallenge = false },
                        )
                    } else {
                        Button(
                            onClick = {
                                val ch = actionItem?.dismissChallenge ?: DismissChallenge.TAP
                                if (ch == DismissChallenge.TAP) completeAlarm()
                                else showChallenge = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("alarm_done_button"),
                        ) {
                            Icon(imageVector = Icons.Rounded.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Done")
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { snoozeAlarm() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("alarm_snooze_button"),
                        ) {
                            Icon(imageVector = Icons.Rounded.Snooze, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Snooze 10 minutes")
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            AlarmRingtoneController.stop(currentAlarmId.ifBlank { null })
        }
        super.onDestroy()
    }
}

@Composable
private fun DismissChallengeCard(
    challenge: DismissChallenge,
    onPassed: () -> Unit,
    onCancel: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val (a, b) = remember { 7 to 6 }
    val prompt = when (challenge) {
        DismissChallenge.MATH -> "Solve to dismiss: $a + $b = ?"
        DismissChallenge.CONFIRM_PHRASE -> "Type DONE to confirm completion"
        DismissChallenge.TAP -> ""
    }
    val valid = when (challenge) {
        DismissChallenge.MATH -> input.trim() == (a + b).toString()
        DismissChallenge.CONFIRM_PHRASE -> input.trim().equals("DONE", ignoreCase = true)
        DismissChallenge.TAP -> true
    }

    MaxCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Dismiss check",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = prompt,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("alarm_challenge_input"),
            label = { Text("Your answer") },
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
            ) {
                Text("Back")
            }
            Button(
                onClick = onPassed,
                enabled = valid,
                modifier = Modifier
                    .weight(1f)
                    .testTag("alarm_challenge_confirm"),
            ) {
                Text("Confirm Done")
            }
        }
    }
}
