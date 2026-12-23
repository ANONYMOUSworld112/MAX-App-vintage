package com.example.features.capture

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.MaxApplication
import com.example.core.common.MaxConstants
import com.example.core.common.TimeFormatters
import com.example.core.datastore.ThemeMode
import com.example.core.design.MaxCard
import com.example.core.design.WaveformCanvas
import com.example.services.recording.RecordingForegroundService
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxMonoTimer
import com.example.ui.theme.MaxTheme
import com.example.ui.theme.MaxThemeDefaults
import kotlinx.coroutines.delay

/**
 * Fast-start capture activity reached from all 6 launch routes (spec C1–C11).
 * Starts recording immediately upon explicit user gesture / configured route once RECORD_AUDIO is granted.
 */
class QuickCaptureActivity : ComponentActivity() {
    private var launchRoute: String = "IN_APP"
    private var pendingAutoStart = mutableStateOf(false)

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            RecordingForegroundService.sendCommand(
                this,
                RecordingForegroundService.ACTION_START,
                launchRoute,
            )
            pendingAutoStart.value = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        launchRoute = intent?.getStringExtra(MaxConstants.EXTRA_LAUNCH_ROUTE) ?: "IN_APP"

        val hasMic = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasMic && !RecordingForegroundService.sessionState.value.isActive) {
            RecordingForegroundService.sendCommand(
                this,
                RecordingForegroundService.ACTION_START,
                launchRoute,
            )
        } else if (!hasMic) {
            pendingAutoStart.value = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }

        val prefsFlow = (application as MaxApplication).container.preferencesRepository.preferencesFlow

        setContent {
            val prefs by prefsFlow.collectAsStateWithLifecycle(initialValue = null)
            val isDark = when (prefs?.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            val activePalette = prefs?.let { p ->
                if (p.autoPersonalityAccent) {
                    com.example.ui.theme.MaxColorPalette.forProfile(p.activeProfileId, p.themePaletteId)
                } else {
                    com.example.ui.theme.MaxColorPalette.fromId(p.themePaletteId)
                }
            } ?: com.example.ui.theme.MaxColorPalette.DEFAULT

            val session by RecordingForegroundService.sessionState.collectAsStateWithLifecycle()

            MaxTheme(darkTheme = isDark, palette = activePalette) {
                QuickCaptureScreen(
                    launchRoute = launchRoute,
                    needsMicPermission = pendingAutoStart.value && !session.isActive,
                    onRequestPermission = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    onPauseToggle = { isPaused ->
                        RecordingForegroundService.sendCommand(
                            this,
                            if (isPaused) RecordingForegroundService.ACTION_RESUME
                            else RecordingForegroundService.ACTION_PAUSE,
                        )
                    },
                    onBookmark = {
                        RecordingForegroundService.sendCommand(this, RecordingForegroundService.ACTION_BOOKMARK)
                    },
                    onStopAndSave = {
                        RecordingForegroundService.sendCommand(this, RecordingForegroundService.ACTION_STOP)
                    },
                    onDiscard = {
                        RecordingForegroundService.sendCommand(this, RecordingForegroundService.ACTION_DISCARD)
                        finish()
                    },
                    onOpenNote = { noteId ->
                        RecordingForegroundService.clearSavedEvent()
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(MaxConstants.EXTRA_NOTE_ID, noteId)
                                putExtra(MaxConstants.EXTRA_NAVIGATE_TO, "note_detail")
                            }
                        )
                        finish()
                    },
                    onAddReminder = { noteId ->
                        RecordingForegroundService.clearSavedEvent()
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(MaxConstants.EXTRA_NOTE_ID, noteId)
                                putExtra(MaxConstants.EXTRA_NAVIGATE_TO, "add_reminder_for_note")
                            }
                        )
                        finish()
                    },
                    onClose = {
                        RecordingForegroundService.clearSavedEvent()
                        finish()
                    },
                )
            }
        }
    }
}

@Composable
private fun QuickCaptureScreen(
    launchRoute: String,
    needsMicPermission: Boolean,
    onRequestPermission: () -> Unit,
    onPauseToggle: (Boolean) -> Unit,
    onBookmark: () -> Unit,
    onStopAndSave: () -> Unit,
    onDiscard: () -> Unit,
    onOpenNote: (String) -> Unit,
    onAddReminder: (String) -> Unit,
    onClose: () -> Unit,
) {
    val session by RecordingForegroundService.sessionState.collectAsStateWithLifecycle()
    val semantics = MaxThemeDefaults.semanticColors
    var discardUndoActive by remember { mutableStateOf(false) }

    LaunchedEffect(discardUndoActive) {
        if (discardUndoActive) {
            delay(MaxConstants.DISCARD_UNDO_MS)
            if (discardUndoActive) {
                onDiscard()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (session.isActive && !session.isPaused) semantics.recording.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.background,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (session.isActive && !session.isPaused) semantics.recording else semantics.border,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (session.isActive && !session.isPaused) semantics.recording
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                CircleShape,
                            )
                    )
                    Text(
                        text = when {
                            session.lastSavedNoteId != null -> "SAVED"
                            session.isPaused -> "PAUSED"
                            session.isActive -> "REC · ADTS 16kHz"
                            else -> "READY"
                        },
                        style = MaxMonoLabel,
                        color = if (session.isActive && !session.isPaused) semantics.recording
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("capture_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close capture",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        when {
            session.lastSavedNoteId != null -> {
                val savedId = session.lastSavedNoteId!!
                Surface(
                    shape = CircleShape,
                    color = semantics.successContainer,
                    modifier = Modifier.size(84.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Saved",
                            tint = semantics.success,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Saved to Idea Vault",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Duration ${TimeFormatters.formatDurationMs(session.elapsedMs)} · Original audio preserved offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(28.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { onAddReminder(savedId) },
                        shape = MaterialTheme.shapes.small,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("capture_add_reminder_button"),
                    ) {
                        Text("Add reminder", color = MaterialTheme.colorScheme.onSurface)
                    }
                    Button(
                        onClick = { onOpenNote(savedId) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("capture_open_note_button"),
                    ) {
                        Text("Open note")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = onClose) {
                    Text("Done")
                }
            }

            needsMicPermission -> {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(84.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Microphone required",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Microphone permission needed",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Allow microphone access to start recording directly from $launchRoute.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("capture_grant_mic_button"),
                ) {
                    Text("Grant microphone access")
                }
            }

            else -> {
                Text(
                    text = TimeFormatters.formatDurationMs(session.elapsedMs),
                    style = MaxMonoTimer,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (session.limitWarningShown) {
                        "Approaching 20 min free-tier recording cap"
                    } else if (session.lastSavedTooShort) {
                        "Recording too short (<1.5s) — discarded"
                    } else {
                        "${session.bookmarksMs.size} bookmark${if (session.bookmarksMs.size == 1) "" else "s"} marked"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (session.limitWarningShown) semantics.warning
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )

                session.errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(12.dp))
                    MaxCard(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(36.dp))

                WaveformCanvas(
                    samples = session.waveformSamples,
                    activeColor = if (session.isPaused) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                )

                AnimatedVisibility(visible = discardUndoActive) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Discarding in 5 seconds…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            TextButton(
                                onClick = { discardUndoActive = false },
                                modifier = Modifier.testTag("capture_undo_discard_button"),
                            ) {
                                Text("Undo")
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        if (session.lastSavedNoteId == null && !needsMicPermission) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Discard with 5-second undo (spec C5)
                IconButton(
                    onClick = { discardUndoActive = true },
                    modifier = Modifier
                        .size(56.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                        .testTag("capture_discard_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Discard recording",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }

                // Stop & Save immediately (spec C8)
                Button(
                    onClick = {
                        discardUndoActive = false
                        onStopAndSave()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantics.recording,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier
                        .size(76.dp)
                        .testTag("capture_stop_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Stop and save",
                        modifier = Modifier.size(34.dp),
                    )
                }

                // Pause / Resume
                IconButton(
                    onClick = { onPauseToggle(session.isPaused) },
                    modifier = Modifier
                        .size(56.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                        .testTag("capture_pause_button"),
                ) {
                    Icon(
                        imageVector = if (session.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (session.isPaused) "Resume recording" else "Pause recording",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            OutlinedButton(
                onClick = onBookmark,
                enabled = session.isActive && !session.isPaused,
                shape = MaterialTheme.shapes.small,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (session.isActive && !session.isPaused) MaterialTheme.colorScheme.onSurface else semantics.border,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("capture_bookmark_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkAdd,
                    contentDescription = null,
                    tint = if (session.isActive && !session.isPaused) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Bookmark this moment",
                    color = if (session.isActive && !session.isPaused) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
