package com.example.features.note_details

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.TimeFormatters
import com.example.core.design.MaxCard
import com.example.core.design.StatusPill
import com.example.core.design.TagPill
import com.example.core.design.WaveformCanvas
import com.example.domain.models.ActionItem
import com.example.domain.models.AiSuggestionItem
import com.example.domain.models.BookmarkItem
import com.example.domain.models.KeyPointItem
import com.example.domain.models.ProcessingState
import com.example.domain.models.SuggestionStatus
import com.example.domain.models.TranscriptSegment
import com.example.domain.models.VaultNote
import com.example.services.audio_playback.AudioPlaybackService
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailScreen(
    note: VaultNote?,
    keyPoints: List<KeyPointItem>,
    bookmarks: List<BookmarkItem>,
    suggestions: List<AiSuggestionItem>,
    linkedActions: List<ActionItem>,
    quotaRemaining: Int,
    initialStartMs: Long = 0L,
    initialEndMs: Long? = null,
    onBack: () -> Unit,
    onTogglePin: () -> Unit,
    onEditSummary: (title: String, tldr: String, tags: List<String>) -> Unit,
    onEditTranscriptSegment: (index: Int, newText: String) -> Unit,
    onAddBookmark: (timestampMs: Long) -> Unit,
    onRegenerateSummary: () -> Unit,
    onAcceptSuggestion: (AiSuggestionItem) -> Unit,
    onDismissSuggestion: (AiSuggestionItem) -> Unit,
    onAddManualReminder: () -> Unit,
    onShareAudio: () -> Unit,
    onShareTranscriptTxt: () -> Unit,
    onShareSummaryMd: () -> Unit,
    onShareSummaryPdf: () -> Unit,
    onDeleteNote: () -> Unit,
    onSendToStudyPackage: ((noteText: String, noteTitle: String) -> Unit)? = null,
    onSendToClientBrief: ((noteText: String) -> Unit)? = null,
    onSendToMemory: ((initialText: String) -> Unit)? = null,
    onSendToProject: ((initialTitle: String, initialObjective: String) -> Unit)? = null,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val playback by AudioPlaybackService.playbackState.collectAsStateWithLifecycle()
    var activeTab by remember { mutableIntStateOf(0) } // 0=Summary, 1=Transcript, 2=Suggestions
    var showShareSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRegenDialog by remember { mutableStateOf(false) }
    var showEditSummaryDialog by remember { mutableStateOf(false) }
    var editingSegment by remember { mutableStateOf<Pair<Int, TranscriptSegment>?>(null) }

    // Trigger bounded clip playback automatically when opened from deep link (spec V5)
    LaunchedEffect(note?.id, initialStartMs, initialEndMs) {
        if (note != null && note.audioPath.isNotBlank() && initialStartMs > 0L) {
            AudioPlaybackService.play(
                context = context,
                noteId = note.id,
                audioPath = note.audioPath,
                title = note.title,
                startMs = initialStartMs,
                endMs = initialEndMs,
            )
        }
    }

    if (note == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Note not found", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onBack) { Text("Go back") }
            }
        }
        return
    }

    val isCurrentNote = playback.noteId == note.id
    val currentPositionMs = if (isCurrentNote) playback.positionMs else 0L
    val totalDurationMs = (if (isCurrentNote && playback.durationMs > 0L) playback.durationMs else note.durationMs).coerceAtLeast(1L)
    val isPlaying = isCurrentNote && playback.isPlaying
    val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
    val pendingSuggestions = suggestions.filter { it.status == SuggestionStatus.PENDING }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopAppBar(
            colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            title = {
                Text(
                    text = note.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = onTogglePin, modifier = Modifier.testTag("detail_pin_button")) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = if (note.isPinned) "Unpin" else "Pin",
                        tint = if (note.isPinned) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { showShareSheet = true }, modifier = Modifier.testTag("detail_share_button")) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share or export")
                }
                IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.testTag("detail_delete_button")) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = MaterialTheme.colorScheme.error)
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            // Sticky Audio Player (always playable in every state - spec V8)
            if (note.audioPath.isNotBlank()) {
            MaxCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatusPill(state = note.state)
                    Text(
                        text = "${TimeFormatters.formatDurationMs(currentPositionMs)} / ${TimeFormatters.formatDurationMs(totalDurationMs)}",
                        style = MaxMonoLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                WaveformCanvas(
                    samples = note.waveformSamples,
                    progressFraction = (currentPositionMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                )

                Slider(
                    value = currentPositionMs.toFloat(),
                    onValueChange = { target ->
                        if (isCurrentNote) {
                            AudioPlaybackService.seekTo(context, target.toLong())
                        } else {
                            AudioPlaybackService.play(
                                context, note.id, note.audioPath, note.title, target.toLong(), null
                            )
                        }
                    },
                    valueRange = 0f..totalDurationMs.toFloat(),
                    modifier = Modifier.testTag("detail_player_slider"),
                )

                // Bookmarks & Key-point quick jump markers
                if (bookmarks.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        bookmarks.take(4).forEach { bm ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                onClick = {
                                    AudioPlaybackService.play(
                                        context, note.id, note.audioPath, note.title, bm.timestampMs, null
                                    )
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.Bookmark, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = TimeFormatters.formatDurationMs(bm.timestampMs),
                                        style = MaxMonoLabel,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Speed selector
                    TextButton(
                        onClick = {
                            val idx = speeds.indexOfFirst { it == playback.speed }.takeIf { it >= 0 } ?: 1
                            val nextSpeed = speeds[(idx + 1) % speeds.size]
                            AudioPlaybackService.setSpeed(context, nextSpeed)
                        },
                        modifier = Modifier.testTag("detail_speed_button"),
                    ) {
                        Text(
                            text = "${playback.speed}x",
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { AudioPlaybackService.seekDelta(context, -10_000L) },
                            modifier = Modifier.testTag("detail_rewind_10s"),
                        ) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Back 10 seconds")
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            onClick = {
                                if (isCurrentNote) AudioPlaybackService.toggle(context)
                                else AudioPlaybackService.play(context, note.id, note.audioPath, note.title, 0L, null)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("detail_play_pause_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                        IconButton(
                            onClick = { AudioPlaybackService.seekDelta(context, 10_000L) },
                            modifier = Modifier.testTag("detail_forward_10s"),
                        ) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds")
                        }
                    }

                    IconButton(
                        onClick = { onAddBookmark(currentPositionMs) },
                        modifier = Modifier.testTag("detail_add_bookmark_button"),
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Bookmark timestamp")
                    }
                }
            }
            }

            if (note.processingError != null && (note.state == ProcessingState.FAILED || note.state == ProcessingState.AUDIO_ONLY)) {
                MaxCard(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    containerColor = if (note.state == ProcessingState.FAILED) MaterialTheme.colorScheme.errorContainer
                    else MaxThemeDefaults.semanticColors.warningContainer,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = note.processingError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (note.state == ProcessingState.FAILED) {
                            TextButton(onClick = { showRegenDialog = true }) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            // Tabs
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                val tabs = listOf(
                    "Summary",
                    "Transcript",
                    "Suggestions (${pendingSuggestions.size})",
                )
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        modifier = Modifier.testTag("detail_tab_$idx"),
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (activeTab) {
                    0 -> {
                        item(key = "summary_tldr") {
                            MaxCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("TL;DR", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                                    Row {
                                        IconButton(onClick = { showEditSummaryDialog = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit title and summary", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { showRegenDialog = true }) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate summary", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Text(
                                    text = note.tldr.ifBlank {
                                        when (note.state) {
                                            ProcessingState.PROCESSING -> "Transcribing and summarizing in the background…"
                                            ProcessingState.NEEDS_NETWORK -> "Waiting for network connection to transcribe."
                                            ProcessingState.AUDIO_ONLY -> "Saved as Audio-only. Original recording is fully playable."
                                            else -> "No summary yet. Tap refresh to process with Gemini."
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (note.tags.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        note.tags.forEach { TagPill(it) }
                                    }
                                }
                            }
                        }

                        if (keyPoints.isNotEmpty()) {
                            item(key = "key_points") {
                                MaxCard {
                                    Text("KEY POINTS", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    keyPoints.forEach { kp ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    AudioPlaybackService.play(
                                                        context, note.id, note.audioPath, note.title, kp.timestampMs, null
                                                    )
                                                }
                                                .padding(vertical = 6.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Text(
                                                    text = TimeFormatters.formatDurationMs(kp.timestampMs),
                                                    style = MaxMonoLabel,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = kp.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (note.decisions.isNotEmpty()) {
                            item(key = "decisions") {
                                MaxCard {
                                    Text("DECISIONS & IDEAS", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    note.decisions.forEach {
                                        Text("• $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
                                    }
                                }
                            }
                        }

                        if (note.openQuestions.isNotEmpty()) {
                            item(key = "open_questions") {
                                MaxCard {
                                    Text("OPEN QUESTIONS", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    note.openQuestions.forEach {
                                        Text("• $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
                                    }
                                }
                            }
                        }

                        // One-tap bridge to MAX 2.0 (Study, Client, Memory, Project)
                        val noteBodyText = listOf(note.tldr, note.activeTranscriptText())
                            .filter { it.isNotBlank() }
                            .joinToString("\n\n")
                        if (noteBodyText.isNotBlank() &&
                            (onSendToStudyPackage != null || onSendToClientBrief != null || onSendToMemory != null || onSendToProject != null)
                        ) {
                            item(key = "send_to_max2") {
                                NoteSendToHubCard(
                                    onGenerateStudyPackage = { onSendToStudyPackage?.invoke(noteBodyText, note.title) },
                                    onExtractClientBrief = { onSendToClientBrief?.invoke(noteBodyText) },
                                    onSaveToMemory = { onSendToMemory?.invoke(note.tldr.ifBlank { note.title }) },
                                    onAddToProject = { onSendToProject?.invoke(note.title, note.tldr) },
                                )
                            }
                        }

                        // Linked Reminders (spec I2 & Re-listen flow)
                        item(key = "linked_actions") {
                            MaxCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("LINKED REMINDERS", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                                    TextButton(onClick = onAddManualReminder) {
                                        Text("+ Add reminder")
                                    }
                                }
                                if (linkedActions.isEmpty()) {
                                    Text(
                                        text = "No reminders linked to this idea yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    linkedActions.forEach { action ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = if (action.isCompleted) Icons.Rounded.Check else Icons.Rounded.Alarm,
                                                contentDescription = null,
                                                tint = if (action.isCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(action.title, style = MaterialTheme.typography.bodyMedium)
                                                action.dueAtMs?.let {
                                                    Text(TimeFormatters.formatDateTime(it), style = MaxMonoLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Text(
                                                text = if (action.isCompleted) "Done" else "Active",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (action.isCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (note.activeSegments.isEmpty()) {
                            item(key = "transcript_empty") {
                                MaxCard {
                                    Text(
                                        text = "No transcript segments yet. Original audio remains playable above.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            item(key = "transcript_hint") {
                                Text(
                                    text = "Tap a line to seek · Long-press to edit (original ASR is always preserved underneath)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            itemsIndexed(
                                items = note.activeSegments,
                                key = { idx, seg -> "seg_${idx}_${seg.startMs}" },
                            ) { idx, seg ->
                                val isActive = isCurrentNote && currentPositionMs in seg.startMs..seg.endMs.coerceAtLeast(seg.startMs + 1000L)
                                MaxCard(
                                    containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surface,
                                    borderColor = if (isActive) MaterialTheme.colorScheme.primary
                                    else MaxThemeDefaults.semanticColors.border,
                                    modifier = Modifier.pointerInput(seg) {
                                        detectTapGestures(
                                            onTap = {
                                                AudioPlaybackService.play(
                                                    context, note.id, note.audioPath, note.title, seg.startMs, null
                                                )
                                            },
                                            onLongPress = {
                                                editingSegment = idx to seg
                                            },
                                        )
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = TimeFormatters.formatDurationMs(seg.startMs),
                                            style = MaxMonoLabel,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        if (seg.text != seg.originalText) {
                                            Text(
                                                text = "Edited overlay",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = seg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        item(key = "suggestions_notice") {
                            Text(
                                text = "AI never creates tasks or alarms automatically. Review and Accept to add them to your Action Engine.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (suggestions.isEmpty()) {
                            item(key = "suggestions_empty") {
                                MaxCard {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = "No suggested actions for this note.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            items(items = suggestions, key = { it.id }) { sug ->
                                MaxCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = sug.kind.label.uppercase(),
                                            style = MaxMonoLabel,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = sug.status.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = sug.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    val timeLabel = sug.parsedDueAtMs?.let { TimeFormatters.formatDateTime(it) }
                                        ?: sug.timeExpression
                                    if (!timeLabel.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Parsed time: $timeLabel",
                                            style = MaxMonoLabel,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    if (sug.status == SuggestionStatus.PENDING) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onAcceptSuggestion(sug) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("suggestion_accept_${sug.id}"),
                                            ) {
                                                Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Accept")
                                            }
                                            OutlinedButton(
                                                onClick = { onDismissSuggestion(sug) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("suggestion_dismiss_${sug.id}"),
                                            ) {
                                                Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Dismiss")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShareSheet) {
        ModalBottomSheet(onDismissRequest = { showShareSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Export & share", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Nothing is uploaded automatically — files leave this device only through your chosen app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { showShareSheet = false; onShareAudio() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Share original audio (.aac)") }
                OutlinedButton(
                    onClick = { showShareSheet = false; onShareTranscriptTxt() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Share transcript (.txt)") }
                OutlinedButton(
                    onClick = { showShareSheet = false; onShareSummaryMd() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Share summary (.md)") }
                Button(
                    onClick = { showShareSheet = false; onShareSummaryPdf() },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Share summary (.pdf)") }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete this voice note?") },
            text = {
                Text("This permanently deletes the local audio, transcript, summary, and pending suggestions. Any linked reminders will stay active and show \"Original deleted\".")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteNote()
                    },
                    modifier = Modifier.testTag("detail_confirm_delete"),
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showRegenDialog) {
        AlertDialog(
            onDismissRequest = { showRegenDialog = false },
            title = { Text("Regenerate AI summary?") },
            text = {
                Text("This counts as 1 request against your monthly AI quota ($quotaRemaining remaining this month). Your original audio will never be modified.")
            },
            confirmButton = {
                Button(onClick = {
                    showRegenDialog = false
                    onRegenerateSummary()
                }) {
                    Text("Regenerate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRegenDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showEditSummaryDialog) {
        var title by remember { mutableStateOf(note.title) }
        var tldr by remember { mutableStateOf(note.tldr) }
        var tagsText by remember { mutableStateOf(note.tags.joinToString(", ")) }
        AlertDialog(
            onDismissRequest = { showEditSummaryDialog = false },
            title = { Text("Edit summary overlay") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = tldr, onValueChange = { tldr = it }, label = { Text("TL;DR") }, maxLines = 4)
                    OutlinedTextField(value = tagsText, onValueChange = { tagsText = it }, label = { Text("Tags (max 3, comma-separated)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    showEditSummaryDialog = false
                    onEditSummary(title, tldr, tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() })
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditSummaryDialog = false }) { Text("Cancel") }
            },
        )
    }

    editingSegment?.let { (idx, seg) ->
        var text by remember(seg) { mutableStateOf(seg.text) }
        AlertDialog(
            onDismissRequest = { editingSegment = null },
            title = { Text("Edit transcript segment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Original ASR: \"${seg.originalText}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Edited text") },
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEditTranscriptSegment(idx, text)
                    editingSegment = null
                }) { Text("Save overlay") }
            },
            dismissButton = {
                TextButton(onClick = { editingSegment = null }) { Text("Cancel") }
            },
        )
    }
}
