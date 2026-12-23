package com.example.features.alarm

import android.app.NotificationManager
import android.content.Context
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.MaxApplication
import com.example.core.common.MaxConstants
import com.example.core.common.TimeFormatters
import com.example.core.datastore.NotificationAlertMode
import com.example.core.notifications.MaxAlertTtsPlayer
import com.example.domain.models.ActionItem
import com.example.domain.models.DismissChallenge
import com.example.domain.models.ReminderAlertMode
import com.example.domain.models.VaultNote
import com.example.services.audio_playback.AudioPlaybackService
import com.example.ui.theme.MaxTheme
import kotlinx.coroutines.launch

/**
 * Full-bleed editorial alarm screen displaying the alarm time, reminder title,
 * optional voice note clip playback ("Hear the idea"), and Done / Snooze controls.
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
                val cs = MaterialTheme.colorScheme
                val title = actionItem?.title ?: if (actionId == "max_diagnostic_test_alarm") {
                    "MAX Diagnostic Test Alarm"
                } else {
                    "Reminder"
                }
                val dueMs = actionItem?.dueAtMs ?: System.currentTimeMillis()
                val sourceNoteDeleted = actionItem?.sourceNoteDeleted == true
                val hasClip = linkedNote != null && !sourceNoteDeleted
                val isPlayingClip = playback.isPlaying && playback.noteId == linkedNote?.id
                val readingAloud = activeMode == NotificationAlertMode.SPEAK ||
                    activeMode == NotificationAlertMode.SOUND_AND_SPEAK
                val statusSubtitle = when {
                    sourceNoteDeleted -> "Rings until you finish. Original voice note was removed."
                    readingAloud -> "Reading aloud. Rings until you finish."
                    else -> "Rings until you finish."
                }
                val buttonShape = RoundedCornerShape(4.dp)

                LaunchedEffect(isPlayingClip) {
                    if (isPlayingClip) {
                        AlarmRingtoneController.pauseForClip()
                    } else if (currentAlarmId.isNotBlank() && !isFinishing) {
                        AlarmRingtoneController.resumeAfterClip(ctx)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(cs.primary)
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    // Rotated vertical brand wordmark along the right edge
                    Text(
                        text = "MAX",
                        fontSize = 150.sp,
                        lineHeight = 150.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-6).sp,
                        color = cs.onPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 30.dp)
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(
                                    constraints.copy(
                                        maxWidth = Int.MAX_VALUE,
                                        maxHeight = Int.MAX_VALUE,
                                    )
                                )
                                layout(placeable.height, placeable.width) {
                                    placeable.placeWithLayer(
                                        x = (placeable.height - placeable.width) / 2 + 6.dp.roundToPx(),
                                        y = (placeable.width - placeable.height) / 2,
                                    ) {
                                        rotationZ = 90f
                                    }
                                }
                            },
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 32.dp),
                    ) {
                        Text(
                            text = "Alarm ringing",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 16.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = cs.onPrimary,
                            modifier = Modifier.semantics { heading() },
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        // Time and reminder title kept clear of the right-edge wordmark
                        Text(
                            text = TimeFormatters.formatTime(dueMs),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 96.sp,
                                lineHeight = 98.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-2.88).sp,
                            ),
                            color = cs.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = 96.dp),
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = title,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 36.sp,
                                lineHeight = 40.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.72).sp,
                            ),
                            color = cs.onPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = 16.dp),
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = statusSubtitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = cs.onPrimary,
                        )

                        if (readingAloud && spokenPreview.isNotBlank() && spokenPreview != title) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "\"${spokenPreview.take(120)}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onPrimary.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(modifier = Modifier.height(40.dp))

                        if (showChallenge) {
                            val challenge = actionItem?.dismissChallenge ?: DismissChallenge.TAP
                            DismissChallengeCard(
                                challenge = challenge,
                                onPassed = { completeAlarm() },
                                onCancel = { showChallenge = false },
                            )
                        } else {
                            if (hasClip && linkedNote != null) {
                                val note = linkedNote!!
                                val start = actionItem?.sourceStartMs ?: 0L
                                val end = actionItem?.sourceEndMs?.takeIf { it > start }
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
                                    shape = buttonShape,
                                    border = BorderStroke(2.dp, cs.onPrimary),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = cs.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .testTag("alarm_hear_idea_button"),
                                ) {
                                    if (isPlayingClip) {
                                        Icon(
                                            imageVector = Icons.Rounded.Stop,
                                            contentDescription = "Stop clip",
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Stop clip",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = "Hear the idea",
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Hear the idea",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            Button(
                                onClick = {
                                    val ch = actionItem?.dismissChallenge ?: DismissChallenge.TAP
                                    if (ch == DismissChallenge.TAP) completeAlarm()
                                    else showChallenge = true
                                },
                                shape = buttonShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.onPrimary,
                                    contentColor = cs.onSurface,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .testTag("alarm_done_button"),
                            ) {
                                Text(
                                    text = "Done",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            TextButton(
                                onClick = { snoozeAlarm() },
                                shape = buttonShape,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = cs.onPrimary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("alarm_snooze_button"),
                            ) {
                                Text(
                                    text = "Snooze 10 minutes",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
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
    val cs = MaterialTheme.colorScheme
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

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = cs.onPrimary,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Dismiss check",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = prompt,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                shape = RoundedCornerShape(4.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = cs.outline,
                    focusedTextColor = cs.onSurface,
                    unfocusedTextColor = cs.onSurface,
                    focusedLabelColor = cs.primary,
                    unfocusedLabelColor = cs.onSurfaceVariant,
                    cursorColor = cs.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_challenge_input"),
                label = { Text("Your answer") },
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, cs.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.onSurface),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Back")
                }
                Button(
                    onClick = onPassed,
                    enabled = valid,
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("alarm_challenge_confirm"),
                ) {
                    Text("Confirm Done")
                }
            }
        }
    }
}
