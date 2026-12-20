package com.example.features.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.TimeFormatters
import com.example.core.datastore.WorkspaceMode
import com.example.core.design.AlarmHealthBanner
import com.example.core.design.MaxCard
import com.example.core.design.MaxIconButton
import com.example.core.design.MaxPrimaryButton
import com.example.core.design.MaxSecondaryButton
import com.example.core.design.MaxSectionHeader
import com.example.core.design.StatusPill
import com.example.data.repository.WeeklyProgressStats
import com.example.domain.models.ActionItem
import com.example.domain.models.AlarmHealthStatus
import com.example.domain.models.VaultNote
import com.example.features.focus.WeeklyProgressCard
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
    weeklyStats: WeeklyProgressStats? = null,
    onOpenFocus: () -> Unit = {},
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
    val semantics = MaxThemeDefaults.semanticColors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header: MAX wordmark + greeting + date + Settings button
            item(key = "header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(20.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = "MAX logo",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                            Text(
                                text = "MAX · ${TimeFormatters.formatShortDate(nowMs)}",
                                style = MaxMonoLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    MaxIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenSettings,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("home_settings_button"),
                    )
                }
            }

            // Active workspace / personality selector strip
            item(key = "workspace_switcher", contentType = "switcher") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WorkspaceMode.entries.forEach { mode ->
                        val selected = activeWorkspace == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectWorkspace(mode) },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = semantics.border,
                                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.testTag("home_workspace_${mode.name.lowercase()}"),
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = onOpenMemoryManager,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        label = { Text("Memories") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = false,
                            borderColor = semantics.border,
                        ),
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

            // Today's Overview strip
            item(key = "todays_overview", contentType = "overview") {
                MaxCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Today's overview",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${notes.size} notes · $dueStudyCount study · $openClientsCount clients",
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OverviewMetric(
                            label = "Due today",
                            value = "${todayActions.size}",
                            highlight = false,
                            modifier = Modifier.weight(1f),
                        )
                        OverviewMetric(
                            label = "Completed",
                            value = "$completedTodayCount",
                            highlight = completedTodayCount > 0,
                            modifier = Modifier.weight(1f),
                        )
                        OverviewMetric(
                            label = "Slipped",
                            value = "${overdueActions.size}",
                            highlight = false,
                            isWarning = overdueActions.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                        )
                        OverviewMetric(
                            label = "To review",
                            value = "${pendingSuggestionsCount + unprocessedCount}",
                            highlight = false,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (overdueActions.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        val firstSlipped = overdueActions.first()
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = semantics.warningContainer,
                            border = BorderStroke(1.dp, semantics.warning.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Slipped: ${firstSlipped.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { onRescheduleTomorrow(firstSlipped) }) {
                                    Text(
                                        text = "Tomorrow",
                                        color = semantics.warning,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions row
            item(key = "quick_actions", contentType = "quick_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Quick actions",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickActionTile(
                            icon = Icons.Rounded.Mic,
                            label = "Capture",
                            primary = true,
                            onClick = onQuickCapture,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_capture_card"),
                        )
                        QuickActionTile(
                            icon = Icons.Rounded.AutoAwesome,
                            label = "Ask MAX",
                            primary = false,
                            onClick = onOpenAssistant,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_open_ai_hub"),
                        )
                        QuickActionTile(
                            icon = Icons.Rounded.AddTask,
                            label = "Add task",
                            primary = false,
                            onClick = onOpenActions,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_add_task"),
                        )
                        QuickActionTile(
                            icon = Icons.Rounded.FolderOpen,
                            label = "Vault",
                            primary = false,
                            onClick = onOpenVault,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_open_vault"),
                        )
                    }
                }
            }

            if (weeklyStats != null) {
                item(key = "weekly_progress", contentType = "progress") {
                    WeeklyProgressCard(
                        stats = weeklyStats,
                        onStartFocus = onOpenFocus,
                    )
                }
            }

            // Consolidated AI Briefing Card
            item(key = "ai_briefing", contentType = "briefing") {
                MaxCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isEvening) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = if (isEvening) "Evening AI briefing" else "Morning AI briefing",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${activeWorkspace.label} context",
                                    style = MaxMonoLabel,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (!briefingText.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = briefingText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Generate a concise briefing from your active tasks, study revisions, and client follow-ups.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MaxPrimaryButton(
                            text = if (isBriefingLoading) "Thinking…" else "Brief me",
                            onClick = { onGenerateBriefing(isEvening) },
                            enabled = !isBriefingLoading,
                            icon = Icons.Rounded.AutoAwesome,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_generate_briefing"),
                        )
                        MaxSecondaryButton(
                            text = "Open AI",
                            onClick = onOpenAssistant,
                            modifier = Modifier.weight(0.85f),
                        )
                    }
                }
            }

            // Continue Where You Left Off: Today's actions
            item(key = "actions_header", contentType = "section_header") {
                MaxSectionHeader(
                    title = "Today's actions",
                    actionLabel = "See all",
                    onAction = onOpenActions,
                )
            }

            if (todayActions.isEmpty()) {
                item(key = "actions_empty", contentType = "empty") {
                    MaxCard {
                        Text(
                            text = "You're clear for today. Capture a voice idea or add a reminder in Actions.",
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

            // Continue Where You Left Off: Recent ideas
            item(key = "vault_header", contentType = "section_header") {
                MaxSectionHeader(
                    title = "Continue where you left off",
                    actionLabel = "Open Vault",
                    onAction = onOpenVault,
                )
            }

            if (recentNotes.isEmpty()) {
                item(key = "vault_empty", contentType = "empty") {
                    MaxCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Your Idea Vault is empty",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Record a thought once — MAX preserves the original audio, summarizes key takeaways, and suggests reminders.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            MaxPrimaryButton(
                                text = "Record first idea",
                                onClick = onQuickCapture,
                                icon = Icons.Rounded.Mic,
                                modifier = Modifier.testTag("home_empty_record_button"),
                            )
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
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val container = if (primary) cs.primary else cs.surfaceContainerLow
    val content = if (primary) cs.onPrimary else cs.onSurface
    val border = if (primary) null else BorderStroke(1.dp, MaxThemeDefaults.semanticColors.border)

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = container,
        border = border,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (primary) content else cs.primary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OverviewMetric(
    label: String,
    value: String,
    highlight: Boolean,
    isWarning: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val sem = MaxThemeDefaults.semanticColors
    val cs = MaterialTheme.colorScheme
    val valueColor = when {
        isWarning -> sem.warning
        highlight -> sem.success
        else -> cs.onSurface
    }
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = cs.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = valueColor,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
    val sem = MaxThemeDefaults.semanticColors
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
                    tint = if (action.isCompleted) sem.success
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
