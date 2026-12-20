package com.example.features.home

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.TimeFormatters
import com.example.core.design.AlarmHealthBanner
import com.example.core.design.MaxCard
import com.example.core.design.SectionHeader
import com.example.core.design.StatusPill
import com.example.core.datastore.WorkspaceMode
import com.example.domain.models.ActionItem
import com.example.domain.models.AlarmHealthStatus
import com.example.domain.models.VaultNote
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults
import java.util.Calendar

@Composable
fun HomeScreen(
    notes: List<VaultNote>,
    actions: List<ActionItem>,
    completedTodayCount: Int,
    pendingSuggestionsCount: Int,
    unprocessedCount: Int,
    alarmHealth: AlarmHealthStatus,
    activeWorkspace: WorkspaceMode = WorkspaceMode.PERSONAL,
    dueStudyCount: Int = 0,
    openClientsCount: Int = 0,
    briefingText: String? = null,
    isBriefingLoading: Boolean = false,
    onSelectWorkspace: (WorkspaceMode) -> Unit = {},
    onGenerateBriefing: (isEvening: Boolean) -> Unit = {},
    onOpenAssistant: () -> Unit = {},
    onOpenMemoryManager: () -> Unit = {},
    onQuickCapture: () -> Unit,
    onOpenNote: (String) -> Unit,
    onToggleActionComplete: (ActionItem) -> Unit,
    onRescheduleTomorrow: (ActionItem) -> Unit,
    onOpenVault: () -> Unit,
    onOpenActions: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nowMs = remember { System.currentTimeMillis() }
    val startToday = remember(nowMs) { TimeFormatters.startOfDayMs(nowMs) }
    val endToday = remember(nowMs) { TimeFormatters.endOfDayMs(nowMs) }
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val isEvening = hour >= 18

    val overdueActions = remember(actions, startToday) {
        actions.filter { !it.isCompleted && it.dueAtMs != null && it.dueAtMs < startToday }
    }
    val todayActions = remember(actions, startToday, endToday) {
        actions.filter { !it.isCompleted && (it.dueAtMs == null || it.dueAtMs in startToday..endToday) }
            .take(5)
    }
    val recentNotes = remember(notes) { notes.take(4) }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = TimeFormatters.formatShortDate(nowMs),
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "${notes.size} ideas",
                                    style = MaxMonoLabel,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "workspace_switcher", contentType = "switcher") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WorkspaceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = activeWorkspace == mode,
                            onClick = { onSelectWorkspace(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("home_workspace_${mode.name.lowercase()}"),
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = onOpenMemoryManager,
                        leadingIcon = { Icon(Icons.Rounded.Psychology, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Memories") },
                        modifier = Modifier.testTag("home_open_memory_manager"),
                    )
                }
            }

            if (!alarmHealth.allCriticalReady) {
                item(key = "alarm_health", contentType = "banner") {
                    AlarmHealthBanner(
                        health = alarmHealth,
                        onFixClick = onOpenSettings,
                        modifier = Modifier.testTag("home_alarm_health_banner"),
                    )
                }
            }

            // MAX 2.0 Daily Chief of Staff card
            item(key = "chief_of_staff", contentType = "briefing") {
                MaxCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isEvening) "Evening Shutdown" else "Daily Chief of Staff",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        Text(
                            text = "${dueStudyCount} rev · ${openClientsCount} clients",
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!briefingText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = briefingText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onGenerateBriefing(isEvening) },
                            enabled = !isBriefingLoading,
                            modifier = Modifier.weight(1f).testTag("home_generate_briefing"),
                        ) {
                            Text(if (isBriefingLoading) "Thinking..." else "Brief me")
                        }
                        OutlinedButton(
                            onClick = onOpenAssistant,
                            modifier = Modifier.weight(1f).testTag("home_open_ai_hub"),
                        ) {
                            Text("Ask MAX")
                        }
                    }
                }
            }

            // Primary Capture Hero
            item(key = "capture_hero", contentType = "hero") {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primary,
                    onClick = onQuickCapture,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_quick_capture_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                            modifier = Modifier.size(52.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Start voice capture",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Capture an idea",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Text(
                                text = "Starts recording in ~1 second · offline safe",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            // Daily Rhythm Card (Morning Briefing or Evening Shutdown)
            item(key = "daily_rhythm", contentType = "briefing") {
                val semantics = MaxThemeDefaults.semanticColors
                MaxCard(containerColor = MaterialTheme.colorScheme.surface) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isEvening) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = if (isEvening) MaterialTheme.colorScheme.primary else semantics.warning,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (isEvening) "Evening shutdown" else "Morning briefing",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BriefingMetric(
                            label = if (isEvening) "Done" else "Today",
                            value = if (isEvening) "$completedTodayCount" else "${todayActions.size}",
                            modifier = Modifier.weight(1f),
                        )
                        BriefingMetric(
                            label = "Slipped",
                            value = "${overdueActions.size}",
                            modifier = Modifier.weight(1f),
                        )
                        BriefingMetric(
                            label = "Review",
                            value = "${pendingSuggestionsCount + unprocessedCount}",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (overdueActions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val firstSlipped = overdueActions.first()
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Slipped: ${firstSlipped.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                TextButton(onClick = { onRescheduleTomorrow(firstSlipped) }) {
                                    Text("Move to tomorrow")
                                }
                            }
                        }
                    }
                }
            }

            // Priority Actions
            item(key = "actions_header", contentType = "section_header") {
                SectionHeader(
                    title = "Today's actions",
                    actionLabel = "See all",
                    onAction = onOpenActions,
                )
            }

            if (todayActions.isEmpty()) {
                item(key = "actions_empty", contentType = "empty") {
                    MaxCard {
                        Text(
                            text = "No open tasks for today. Record an idea or add a manual reminder in Actions.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(
                    items = todayActions,
                    key = { "action_${it.id}" },
                    contentType = { "action_row" },
                ) { action ->
                    ActionSummaryRow(
                        action = action,
                        onToggleComplete = { onToggleActionComplete(action) },
                        onOpenSourceNote = {
                            action.sourceNoteId?.takeIf { !action.sourceNoteDeleted }?.let(onOpenNote)
                        },
                    )
                }
            }

            // Recent Idea Vault Captures
            item(key = "vault_header", contentType = "section_header") {
                SectionHeader(
                    title = "Recent ideas",
                    actionLabel = "Open Vault",
                    onAction = onOpenVault,
                )
            }

            if (recentNotes.isEmpty()) {
                item(key = "vault_empty", contentType = "empty") {
                    MaxCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Your Idea Vault is empty",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = "Capture a thought once — MAX saves the original recording, generates a searchable summary, and suggests reminders for your approval.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = onQuickCapture,
                                modifier = Modifier.testTag("home_empty_record_button"),
                            ) {
                                Text("Record first idea")
                            }
                        }
                    }
                }
            } else {
                items(
                    items = recentNotes,
                    key = { "note_${it.id}" },
                    contentType = { "note_row" },
                ) { note ->
                    MaxCard(
                        onClick = { onOpenNote(note.id) },
                        modifier = Modifier.testTag("home_note_card_${note.id}"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(state = note.state)
                        }
                        if (note.tldr.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = note.tldr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${TimeFormatters.formatDurationMs(note.durationMs)} · ${TimeFormatters.formatDateTime(note.createdAtMs)}",
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BriefingMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ActionSummaryRow(
    action: ActionItem,
    onToggleComplete: () -> Unit,
    onOpenSourceNote: () -> Unit,
) {
    MaxCard(onClick = if (action.sourceNoteId != null && !action.sourceNoteDeleted) onOpenSourceNote else null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.testTag("home_action_toggle_${action.id}"),
            ) {
                Icon(
                    imageVector = if (action.isCompleted) Icons.Rounded.CheckCircle
                    else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (action.isCompleted) "Mark incomplete" else "Mark complete",
                    tint = if (action.isCompleted) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = action.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (action.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    action.dueAtMs?.let { due ->
                        Text(
                            text = TimeFormatters.formatTime(due),
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (action.isAlarmGrade) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = "Alarm enabled",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (action.sourceNoteDeleted) {
                        Text(
                            text = "Original deleted",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
