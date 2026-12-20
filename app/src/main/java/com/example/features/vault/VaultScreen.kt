package com.example.features.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.TimeFormatters
import com.example.core.design.EmptyStateView
import com.example.core.design.MaxCard
import com.example.core.design.StatusPill
import com.example.core.design.TagPill
import com.example.domain.models.ProcessingState
import com.example.domain.models.VaultNote
import com.example.ui.theme.MaxMonoLabel

@Composable
fun VaultScreen(
    activeNotes: List<VaultNote>,
    archivedNotes: List<VaultNote>,
    trashedNotes: List<VaultNote>,
    availableTags: List<String>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePin: (VaultNote) -> Unit,
    onToggleArchive: (VaultNote) -> Unit,
    onMoveToTrash: (VaultNote) -> Unit,
    onRestoreFromTrash: (VaultNote) -> Unit,
    onDeletePermanently: (VaultNote) -> Unit,
    onRetryAi: (VaultNote) -> Unit,
    onQuickCapture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Active, 1 = Archive, 2 = Trash
    var filterPinned by remember { mutableStateOf(false) }
    var filterLinked by remember { mutableStateOf(false) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var dateRangeFilter by remember { mutableIntStateOf(0) } // 0=Any, 1=Today, 2=7d, 3=30d
    var statusFilter by remember { mutableIntStateOf(0) } // 0=Any, 1=Completed, 2=Processing, 3=Needs review
    var notePendingPermanentDelete by remember { mutableStateOf<VaultNote?>(null) }

    val nowMs = remember { System.currentTimeMillis() }
    val startTodayMs = remember(nowMs) { TimeFormatters.startOfDayMs(nowMs) }
    val sevenDaysAgoMs = remember(nowMs) { nowMs - 7L * 24L * 60L * 60L * 1_000L }
    val thirtyDaysAgoMs = remember(nowMs) { nowMs - 30L * 24L * 60L * 60L * 1_000L }

    val hasActiveFilters = filterPinned || filterLinked || selectedTag != null || dateRangeFilter != 0 || statusFilter != 0 || searchQuery.isNotBlank()

    val displayedNotes = remember(
        activeNotes, archivedNotes, trashedNotes, tabIndex,
        filterPinned, filterLinked, selectedTag, dateRangeFilter, statusFilter, startTodayMs, sevenDaysAgoMs, thirtyDaysAgoMs
    ) {
        val base = when (tabIndex) {
            1 -> archivedNotes
            2 -> trashedNotes
            else -> activeNotes
        }
        base.filter { note ->
            val dateOk = when (dateRangeFilter) {
                1 -> note.createdAtMs >= startTodayMs
                2 -> note.createdAtMs >= sevenDaysAgoMs
                3 -> note.createdAtMs >= thirtyDaysAgoMs
                else -> true
            }
            val statusOk = when (statusFilter) {
                1 -> note.state == ProcessingState.COMPLETED
                2 -> note.state == ProcessingState.PROCESSING
                3 -> note.state == ProcessingState.FAILED || note.state == ProcessingState.NEEDS_NETWORK || note.state == ProcessingState.AUDIO_ONLY
                else -> true
            }
            (!filterPinned || note.isPinned) &&
                (!filterLinked || note.hasLinkedAction) &&
                (selectedTag == null || selectedTag in note.tags) &&
                dateOk &&
                statusOk
        }
    }

    // Group active notes by pinned + day headers (spec V1)
    val grouped = remember(displayedNotes, tabIndex) {
        if (tabIndex != 0) {
            listOf("" to displayedNotes)
        } else {
            val pinned = displayedNotes.filter { it.isPinned }
            val unpinned = displayedNotes.filter { !it.isPinned }
            val result = mutableListOf<Pair<String, List<VaultNote>>>()
            if (pinned.isNotEmpty()) result.add("Pinned" to pinned)
            val byDay = unpinned.groupBy { TimeFormatters.formatDateHeader(it.createdAtMs) }
            byDay.forEach { (header, list) -> result.add(header to list) }
            result
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Idea Vault",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search titles, transcripts, summaries, tags…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search notes",
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("vault_clear_search"),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_search_input"),
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf(
                        "All (${activeNotes.size})",
                        "Archive (${archivedNotes.size})",
                        "Trash (${trashedNotes.size})",
                    )
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            onClick = { tabIndex = idx },
                            selected = tabIndex == idx,
                            modifier = Modifier.testTag("vault_tab_$idx"),
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (tabIndex == 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = filterPinned,
                            onClick = { filterPinned = !filterPinned },
                            label = { Text("Pinned") },
                            leadingIcon = {
                                Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("vault_filter_pinned"),
                        )
                        FilterChip(
                            selected = filterLinked,
                            onClick = { filterLinked = !filterLinked },
                            label = { Text("Has action") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("vault_filter_linked"),
                        )
                        listOf(1 to "Today", 2 to "7 days", 3 to "30 days").forEach { (idx, label) ->
                            FilterChip(
                                selected = dateRangeFilter == idx,
                                onClick = { dateRangeFilter = if (dateRangeFilter == idx) 0 else idx },
                                label = { Text(label) },
                                modifier = Modifier.testTag("vault_filter_date_$idx"),
                            )
                        }
                        listOf(1 to "Completed", 2 to "Processing", 3 to "Needs review").forEach { (idx, label) ->
                            FilterChip(
                                selected = statusFilter == idx,
                                onClick = { statusFilter = if (statusFilter == idx) 0 else idx },
                                label = { Text(label) },
                                modifier = Modifier.testTag("vault_filter_status_$idx"),
                            )
                        }
                        availableTags.forEach { tag ->
                            FilterChip(
                                selected = selectedTag == tag,
                                onClick = { selectedTag = if (selectedTag == tag) null else tag },
                                label = { Text("#$tag") },
                            )
                        }
                    }
                    if (hasActiveFilters) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Showing ${displayedNotes.size} of ${activeNotes.size} ideas",
                                style = MaxMonoLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(
                                onClick = {
                                    filterPinned = false
                                    filterLinked = false
                                    selectedTag = null
                                    dateRangeFilter = 0
                                    statusFilter = 0
                                    onSearchQueryChange("")
                                },
                                modifier = Modifier.testTag("vault_reset_filters"),
                            ) {
                                Text("Reset filters")
                            }
                        }
                    }
                }
            }

            if (displayedNotes.isEmpty()) {
                EmptyStateView(
                    icon = when (tabIndex) {
                        1 -> Icons.Rounded.Archive
                        2 -> Icons.Rounded.DeleteOutline
                        else -> Icons.Rounded.GraphicEq
                    },
                    title = when {
                        searchQuery.isNotBlank() -> "No matching ideas"
                        tabIndex == 1 -> "No archived notes"
                        tabIndex == 2 -> "Trash is empty"
                        else -> "No ideas captured yet"
                    },
                    subtitle = when {
                        searchQuery.isNotBlank() -> "Try a different keyword or clear active filters."
                        tabIndex == 2 -> "Deleted notes stay recoverable for 30 days."
                        else -> "Tap the mic button to record a voice note."
                    },
                    actionLabel = if (tabIndex == 0 && searchQuery.isBlank()) "Capture idea" else null,
                    onAction = if (tabIndex == 0 && searchQuery.isBlank()) onQuickCapture else null,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    grouped.forEach { (header, sectionNotes) ->
                        if (header.isNotBlank()) {
                            item(key = "header_$header", contentType = "day_header") {
                                Text(
                                    text = header.uppercase(),
                                    style = MaxMonoLabel,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                )
                            }
                        }
                        items(
                            items = sectionNotes,
                            key = { it.id },
                            contentType = { "vault_note" },
                        ) { note ->
                            VaultNoteCard(
                                note = note,
                                isTrash = tabIndex == 2,
                                onOpen = { onOpenNote(note.id) },
                                onTogglePin = { onTogglePin(note) },
                                onToggleArchive = { onToggleArchive(note) },
                                onMoveToTrash = { onMoveToTrash(note) },
                                onRestore = { onRestoreFromTrash(note) },
                                onDeleteForever = { notePendingPermanentDelete = note },
                                onRetryAi = { onRetryAi(note) },
                            )
                        }
                    }
                }
            }
        }
    }

    notePendingPermanentDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { notePendingPermanentDelete = null },
            title = { Text("Delete permanently?") },
            text = {
                Text("This removes the original recording, transcript, summary, and pending suggestions from this device. Any linked reminders will KEEP working and show \"Original deleted\".")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePermanently(note)
                        notePendingPermanentDelete = null
                    },
                    modifier = Modifier.testTag("vault_confirm_delete_forever"),
                ) {
                    Text("Delete forever", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { notePendingPermanentDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun VaultNoteCard(
    note: VaultNote,
    isTrash: Boolean,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onMoveToTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    onRetryAi: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    MaxCard(
        onClick = onOpen,
        modifier = Modifier.testTag("vault_note_card_${note.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (note.isPinned) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "Pinned",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = note.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            StatusPill(state = note.state)
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("vault_note_menu_${note.id}"),
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    if (isTrash) {
                        DropdownMenuItem(
                            text = { Text("Restore") },
                            leadingIcon = { Icon(Icons.Rounded.RestoreFromTrash, null) },
                            onClick = {
                                menuExpanded = false
                                onRestore()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete forever", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuExpanded = false
                                onDeleteForever()
                            },
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text(if (note.isPinned) "Unpin" else "Pin") },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                            onClick = {
                                menuExpanded = false
                                onTogglePin()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (note.isArchived) "Unarchive" else "Archive") },
                            leadingIcon = { Icon(Icons.Rounded.Archive, null) },
                            onClick = {
                                menuExpanded = false
                                onToggleArchive()
                            },
                        )
                        if (note.state == ProcessingState.FAILED || note.state == ProcessingState.NEEDS_NETWORK) {
                            DropdownMenuItem(
                                text = { Text("Retry AI processing") },
                                leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                                onClick = {
                                    menuExpanded = false
                                    onRetryAi()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Move to trash", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuExpanded = false
                                onMoveToTrash()
                            },
                        )
                    }
                }
            }
        }

        if (note.tldr.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = note.tldr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = TimeFormatters.formatDurationMs(note.durationMs),
                style = MaxMonoLabel,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = TimeFormatters.formatDateTime(note.createdAtMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (note.hasLinkedAction) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = "Has linked reminder or task",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        if (note.tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                note.tags.take(3).forEach { tag -> TagPill(label = tag) }
            }
        }
    }
}
