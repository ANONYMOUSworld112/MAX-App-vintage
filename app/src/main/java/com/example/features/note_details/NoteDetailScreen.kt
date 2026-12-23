package com.example.features.note_details

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.TimeFormatters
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

    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors

    if (note == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Note not found", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onBack) { Text("Go back", color = cs.primary) }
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
    val progressFraction = (currentPositionMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar: Outlined rectangular Back button + action icons
            item(key = "top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, cs.onSurface),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("detail_back_button"),
                    ) {
                        Text(
                            text = "Back",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = cs.onSurface,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onTogglePin,
                            modifier = Modifier.testTag("detail_pin_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (note.isPinned) "Unpin" else "Pin",
                                tint = if (note.isPinned) cs.primary else cs.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { showShareSheet = true },
                            modifier = Modifier.testTag("detail_share_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share or export", tint = cs.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("detail_delete_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = cs.primary)
                        }
                    }
                }
            }

            // Giant editorial title
            item(key = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 32.sp,
                            lineHeight = 33.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.96).sp,
                        ),
                        color = cs.onSurface,
                    )
                    if (note.tags.isNotEmpty() || note.state != ProcessingState.COMPLETED) {
                        val meta = buildList {
                            add(TimeFormatters.formatDateTime(note.createdAtMs))
                            if (note.state != ProcessingState.COMPLETED) add(note.state.label)
                            note.tags.forEach { add("#$it") }
                        }.joinToString(" · ")
                        Text(
                            text = meta,
                            style = MaxMonoLabel,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }

            // Full-width waveform scrubber + 3 rectangular transport buttons
            if (note.audioPath.isNotBlank()) {
                item(key = "audio_player") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WaveformCanvas(
                            samples = note.waveformSamples,
                            activeColor = cs.primary,
                            inactiveColor = sem.waveformInactive,
                            progressFraction = progressFraction,
                            barCountOverride = 55,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(90.dp),
                        )

                        // Invisible-track slim seek slider synced under waveform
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
                            colors = SliderDefaults.colors(
                                thumbColor = cs.primary,
                                activeTrackColor = cs.primary,
                                inactiveTrackColor = sem.border,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_player_slider"),
                        )

                        // Timestamps below scrubber
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = TimeFormatters.formatDurationMs(currentPositionMs),
                                style = MaxMonoLabel,
                                color = cs.primary,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TextButton(
                                    onClick = {
                                        val idx = speeds.indexOfFirst { it == playback.speed }.takeIf { it >= 0 } ?: 1
                                        AudioPlaybackService.setSpeed(context, speeds[(idx + 1) % speeds.size])
                                    },
                                    modifier = Modifier.testTag("detail_speed_button"),
                                ) {
                                    Text("${playback.speed}x", style = MaxMonoLabel, color = cs.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = { onAddBookmark(currentPositionMs) },
                                    modifier = Modifier.testTag("detail_add_bookmark_button"),
                                ) {
                                    Icon(
                                        Icons.Rounded.BookmarkAdd,
                                        contentDescription = "Bookmark timestamp",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = TimeFormatters.formatDurationMs(totalDurationMs),
                                style = MaxMonoLabel,
                                color = cs.onSurfaceVariant,
                            )
                        }

                        // 3 rectangular transport buttons matching HTML mockup
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedButton(
                                onClick = { AudioPlaybackService.seekDelta(context, -10_000L) },
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, cs.onSurface),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("detail_rewind_10s"),
                            ) {
                                Text(
                                    text = "Back 10s",
                                    color = cs.onSurface,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                )
                            }
                            Button(
                                onClick = {
                                    if (isCurrentNote) AudioPlaybackService.toggle(context)
                                    else AudioPlaybackService.play(context, note.id, note.audioPath, note.title, 0L, null)
                                },
                                shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.primary,
                                    contentColor = cs.onPrimary,
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(48.dp)
                                    .testTag("detail_play_pause_button"),
                            ) {
                                Text(
                                    text = if (isPlaying) "Pause" else "Play original",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                )
                            }
                            OutlinedButton(
                                onClick = { AudioPlaybackService.seekDelta(context, 10_000L) },
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, cs.onSurface),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("detail_forward_10s"),
                            ) {
                                Text(
                                    text = "Skip 10s",
                                    color = cs.onSurface,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }

                        if (bookmarks.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                bookmarks.take(4).forEach { bm ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = cs.surfaceContainer,
                                        border = BorderStroke(1.dp, sem.border),
                                        onClick = {
                                            AudioPlaybackService.play(
                                                context, note.id, note.audioPath, note.title, bm.timestampMs, null
                                            )
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(Icons.Rounded.Bookmark, null, modifier = Modifier.size(12.dp), tint = cs.primary)
                                            Text(
                                                text = TimeFormatters.formatDurationMs(bm.timestampMs),
                                                style = MaxMonoLabel,
                                                color = cs.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (note.processingError != null && (note.state == ProcessingState.FAILED || note.state == ProcessingState.AUDIO_ONLY)) {
                item(key = "proc_error") {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (note.state == ProcessingState.FAILED) cs.errorContainer else sem.warningContainer,
                        border = BorderStroke(1.dp, sem.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = note.processingError,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (note.state == ProcessingState.FAILED) {
                                TextButton(onClick = { showRegenDialog = true }) {
                                    Text("Retry", color = cs.primary)
                                }
                            }
                        }
                    }
                }
            }

            // Signature sage-mint Summary block (#A4B8AF bg, #111110 ink)
            item(key = "summary_mint_block") {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = sem.summaryTint,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Summary",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 14.sp,
                                    lineHeight = 17.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = sem.onSummaryTint,
                            )
                            Row {
                                IconButton(onClick = { showEditSummaryDialog = true }) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Edit title and summary",
                                        tint = sem.onSummaryTint,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { showRegenDialog = true }) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = "Regenerate summary",
                                        tint = sem.onSummaryTint,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = note.tldr.ifBlank {
                                when (note.state) {
                                    ProcessingState.PROCESSING -> "Transcribing and summarizing in the background…"
                                    ProcessingState.NEEDS_NETWORK -> "Waiting for network connection to transcribe."
                                    ProcessingState.AUDIO_ONLY -> "Saved as Audio-only. Original recording is fully playable."
                                    else -> "No summary yet. Tap refresh to generate with Gemini."
                                }
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 17.sp,
                                lineHeight = 21.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = sem.onSummaryTint,
                        )
                    }
                }
            }

            // Crisp rectangular section tabs
            item(key = "detail_tabs") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val tabs = listOf(
                        "Details",
                        "Transcript",
                        "Actions (${pendingSuggestions.size})",
                    )
                    tabs.forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) cs.onSurface else cs.background,
                            border = BorderStroke(1.dp, if (selected) cs.onSurface else sem.border),
                            onClick = { activeTab = idx },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("detail_tab_$idx"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) cs.background else cs.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    if (keyPoints.isNotEmpty()) {
                        item(key = "kp_header") {
                            Text("Key points", style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant)
                            HorizontalDivider(thickness = 1.dp, color = sem.border)
                        }
                        items(items = keyPoints, key = { "kp_${it.id}" }) { kp ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        AudioPlaybackService.play(
                                            context, note.id, note.audioPath, note.title, kp.timestampMs, null
                                        )
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = TimeFormatters.formatDurationMs(kp.timestampMs),
                                    style = MaxMonoLabel,
                                    color = cs.primary,
                                )
                                Text(
                                    text = kp.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = cs.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = sem.border)
                        }
                    }

                    if (pendingSuggestions.isNotEmpty()) {
                        item(key = "inline_sug_header") {
                            Text("Suggested actions", style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant)
                            HorizontalDivider(thickness = 1.dp, color = sem.border)
                        }
                        items(items = pendingSuggestions, key = { "isug_${it.id}" }) { sug ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = sug.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = cs.onSurface,
                                    )
                                    val timeLabel = sug.parsedDueAtMs?.let { TimeFormatters.formatDateTime(it) } ?: sug.timeExpression
                                    Text(
                                        text = listOfNotNull(sug.kind.label, timeLabel).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                Button(
                                    onClick = { onAcceptSuggestion(sug) },
                                    shape = MaterialTheme.shapes.small,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cs.primary,
                                        contentColor = cs.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("suggestion_accept_${sug.id}"),
                                ) {
                                    Text("Accept", fontWeight = FontWeight.Bold)
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = sem.border)
                        }
                    }

                    if (note.decisions.isNotEmpty()) {
                        item(key = "decisions") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Decisions & ideas", style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant)
                                HorizontalDivider(thickness = 1.dp, color = sem.border)
                                note.decisions.forEach {
                                    Text("• $it", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface, modifier = Modifier.padding(vertical = 2.dp))
                                }
                            }
                        }
                    }

                    if (note.openQuestions.isNotEmpty()) {
                        item(key = "open_questions") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Open questions", style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant)
                                HorizontalDivider(thickness = 1.dp, color = sem.border)
                                note.openQuestions.forEach {
                                    Text("• $it", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface, modifier = Modifier.padding(vertical = 2.dp))
                                }
                            }
                        }
                    }

                    // Linked Reminders
                    item(key = "linked_actions") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Linked reminders", style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant)
                                TextButton(onClick = onAddManualReminder) {
                                    Text("+ Add reminder", color = cs.primary)
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = sem.border)
                            if (linkedActions.isEmpty()) {
                                Text(
                                    text = "No reminders linked to this idea yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            } else {
                                linkedActions.forEach { action ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = if (action.isCompleted) Icons.Rounded.Check else Icons.Rounded.Alarm,
                                            contentDescription = null,
                                            tint = if (action.isCompleted) sem.success else cs.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(action.title, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                                            action.dueAtMs?.let {
                                                Text(TimeFormatters.formatDateTime(it), style = MaxMonoLabel, color = cs.onSurfaceVariant)
                                            }
                                        }
                                        Text(
                                            text = if (action.isCompleted) "Done" else "Active",
                                            style = MaxMonoLabel,
                                            color = if (action.isCompleted) sem.success else cs.primary,
                                        )
                                    }
                                    HorizontalDivider(thickness = 1.dp, color = sem.border)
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
                }

                1 -> {
                    if (note.activeSegments.isEmpty()) {
                        item(key = "transcript_empty") {
                            Text(
                                text = "No transcript segments yet. Original audio remains playable above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    } else {
                        item(key = "transcript_hint") {
                            Text(
                                text = "Tap a line to seek · Long-press to edit",
                                style = MaxMonoLabel,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        itemsIndexed(
                            items = note.activeSegments,
                            key = { idx, seg -> "seg_${idx}_${seg.startMs}" },
                        ) { idx, seg ->
                            val isActive = isCurrentNote && currentPositionMs in seg.startMs..seg.endMs.coerceAtLeast(seg.startMs + 1000L)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isActive) cs.surfaceContainer else cs.background)
                                    .pointerInput(seg) {
                                        detectTapGestures(
                                            onTap = {
                                                AudioPlaybackService.play(
                                                    context, note.id, note.audioPath, note.title, seg.startMs, null
                                                )
                                            },
                                            onLongPress = { editingSegment = idx to seg },
                                        )
                                    }
                                    .padding(vertical = 12.dp, horizontal = if (isActive) 10.dp else 0.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = TimeFormatters.formatDurationMs(seg.startMs),
                                        style = MaxMonoLabel,
                                        color = cs.primary,
                                    )
                                    if (seg.text != seg.originalText) {
                                        Text("Edited", style = MaxMonoLabel, color = cs.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    text = seg.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = cs.onSurface,
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = sem.border)
                        }
                    }
                }

                2 -> {
                    item(key = "suggestions_notice") {
                        Text(
                            text = "AI never creates tasks or alarms automatically. Accept to schedule.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    if (suggestions.isEmpty()) {
                        item(key = "suggestions_empty") {
                            Text(
                                text = "No suggested actions for this note.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    } else {
                        items(items = suggestions, key = { it.id }) { sug ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(sug.kind.label.uppercase(), style = MaxMonoLabel, color = cs.primary)
                                    Text(sug.status.name, style = MaxMonoLabel, color = cs.onSurfaceVariant)
                                }
                                Text(
                                    text = sug.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurface,
                                )
                                val timeLabel = sug.parsedDueAtMs?.let { TimeFormatters.formatDateTime(it) } ?: sug.timeExpression
                                if (!timeLabel.isNullOrBlank()) {
                                    Text(timeLabel, style = MaxMonoLabel, color = cs.onSurfaceVariant)
                                }
                                if (sug.status == SuggestionStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onAcceptSuggestion(sug) },
                                            shape = MaterialTheme.shapes.small,
                                            colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("suggestion_accept_${sug.id}"),
                                        ) { Text("Accept", fontWeight = FontWeight.Bold) }
                                        OutlinedButton(
                                            onClick = { onDismissSuggestion(sug) },
                                            shape = MaterialTheme.shapes.small,
                                            border = BorderStroke(1.dp, sem.border),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("suggestion_dismiss_${sug.id}"),
                                        ) { Text("Dismiss", color = cs.onSurface) }
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = sem.border)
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
                    color = cs.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { showShareSheet = false; onShareAudio() },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text("Share original audio (.aac)") }
                OutlinedButton(
                    onClick = { showShareSheet = false; onShareTranscriptTxt() },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text("Share transcript (.txt)") }
                OutlinedButton(
                    onClick = { showShareSheet = false; onShareSummaryMd() },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text("Share summary (.md)") }
                Button(
                    onClick = { showShareSheet = false; onShareSummaryPdf() },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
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
                ) { Text("Delete", color = cs.error) }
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
                }) { Text("Regenerate") }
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
                        color = cs.onSurfaceVariant,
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
