package com.example.features.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.common.TimeFormatters
import com.example.core.datastore.ReplyLanguage
import com.example.core.datastore.WorkspaceMode
import com.example.core.design.AlarmHealthBanner
import com.example.core.design.WaveformCanvas
import com.example.core.notifications.MaxAlertTtsPlayer
import com.example.data.repository.WeeklyProgressStats
import com.example.domain.models.ActionItem
import com.example.domain.models.AlarmHealthStatus
import com.example.domain.models.Priority
import com.example.domain.models.VaultNote
import com.example.features.focus.WeeklyProgressCard
import com.example.ui.theme.MaxColorPalette
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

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
    replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ttsSpeechRate: Float = 1.0f,
    weeklyStats: WeeklyProgressStats? = null,
    onOpenFocus: () -> Unit = {},
    onSelectWorkspace: (WorkspaceMode) -> Unit = {},
    onGenerateBriefing: (isEvening: Boolean) -> Unit = {},
    dailyFocusGoalMinutes: Int = 60,
    onDraftAiAgenda: (suspend (isEvening: Boolean) -> Result<String>)? = null,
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
    val context = LocalContext.current
    val nowMs = remember { System.currentTimeMillis() }
    val startToday = remember(nowMs) { TimeFormatters.startOfDayMs(nowMs) }
    val endToday = remember(nowMs) { TimeFormatters.endOfDayMs(nowMs) }
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    var briefingEvening by remember { mutableStateOf(hour >= 18) }
    var isSpeakingBriefing by remember { mutableStateOf(false) }
    var aiAgendaText by remember { mutableStateOf<String?>(null) }
    var isDraftingAgenda by remember { mutableStateOf(false) }
    var aiAgendaError by remember { mutableStateOf<String?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    val completionStreakDays = remember(actions, nowMs) {
        val completedDays = actions
            .mapNotNull { it.completedAtMs }
            .map { TimeFormatters.epochDay(it) }
            .toSet()
        val today = TimeFormatters.epochDay(nowMs)
        var cursor = if (today in completedDays) today else today - 1L
        var streak = 0
        while (cursor in completedDays) {
            streak++
            cursor--
        }
        streak
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isSpeakingBriefing) {
                MaxAlertTtsPlayer.stopTts()
            }
        }
    }

    val editorialDate = remember(nowMs) {
        SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date(nowMs))
    }

    val overdueActions = remember(actions, startToday) {
        actions.filter { !it.isCompleted && it.dueAtMs != null && it.dueAtMs < startToday }
            .sortedBy { it.dueAtMs ?: Long.MAX_VALUE }
    }
    val todayActions = remember(actions, startToday, endToday) {
        actions.filter { !it.isCompleted && (it.dueAtMs == null || it.dueAtMs in startToday..endToday) }
            .sortedBy { it.dueAtMs ?: Long.MAX_VALUE }
    }
    val focusList = remember(todayActions, overdueActions) {
        (todayActions.take(3) + overdueActions.take(2)).distinctBy { it.id }.take(4)
    }
    val recentNotes = remember(notes) { notes.take(3) }

    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }

    val heroHeadline = remember(todayActions, overdueActions, dueStudyCount) {
        val nextTimed = todayActions.firstOrNull { it.dueAtMs != null }
        when {
            nextTimed != null -> "${nextTimed.title.trimEnd('.')} at ${TimeFormatters.formatTime(nextTimed.dueAtMs!!)}."
            todayActions.isNotEmpty() -> "${todayActions.first().title.trimEnd('.')}."
            overdueActions.isNotEmpty() -> "${overdueActions.size} slipped from yesterday."
            dueStudyCount > 0 -> "$dueStudyCount study card${if (dueStudyCount == 1) "" else "s"} ready."
            else -> "Clear slate today."
        }
    }

    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 104.dp),
        ) {
            // Quiet top date header + bone-white full-width rule
            item(key = "header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "MAX, $editorialDate",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(thickness = 1.dp, color = cs.onSurface)
                }
            }

            // Greeting + bold editorial hero headline
            item(key = "hero") {
                Column(modifier = Modifier.padding(top = 18.dp, bottom = 18.dp)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = cs.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = heroHeadline,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 48.sp,
                            lineHeight = 49.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-1.44).sp,
                        ),
                        color = cs.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Borderless 3-column big-number stat strip
            item(key = "metrics") {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 22.dp),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                    ) {
                        EditorialStat(
                            value = "${todayActions.size}",
                            label = "Due today",
                            accent = false,
                            modifier = Modifier
                                .clickable { onOpenActions() }
                                .testTag("home_stat_due"),
                        )
                        EditorialStat(
                            value = "$completedTodayCount",
                            label = "Completed",
                            accent = false,
                            modifier = Modifier
                                .clickable { onOpenActions() }
                                .testTag("home_stat_completed"),
                        )
                        EditorialStat(
                            value = "${overdueActions.size}",
                            label = "Slipped",
                            accent = overdueActions.isNotEmpty(),
                            modifier = Modifier
                                .clickable { onOpenActions() }
                                .testTag("home_stat_slipped"),
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = sem.border)
                    // Compact habit & focus streak strip computed from real completion history
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenFocus() }
                            .padding(vertical = 10.dp)
                            .testTag("home_streak_strip"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "STREAK ${completionStreakDays}D",
                            style = MaxMonoLabel,
                            color = if (completionStreakDays > 0) cs.primary else cs.onSurfaceVariant,
                        )
                        val focusToday = weeklyStats?.todayFocusMinutes ?: 0
                        Text(
                            text = "FOCUS $focusToday / ${dailyFocusGoalMinutes}M",
                            style = MaxMonoLabel,
                            color = if (focusToday >= dailyFocusGoalMinutes) cs.primary else cs.onSurfaceVariant,
                        )
                        Text(
                            text = "DONE $completedTodayCount",
                            style = MaxMonoLabel,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = sem.border)
                }
            }

            if (!alarmHealth.allCriticalReady) {
                item(key = "alarm_health") {
                    Spacer(modifier = Modifier.height(14.dp))
                    AlarmHealthBanner(
                        health = alarmHealth,
                        onFixClick = onOpenSettings,
                        modifier = Modifier.testTag("home_alarm_health_banner"),
                    )
                }
            }

            // Flat hairline-separated action rows
            if (focusList.isEmpty()) {
                item(key = "actions_empty") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenActions() }
                            .padding(vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "All clear for today",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = cs.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tap to add a reminder or record a voice note",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = sem.border)
                }
            } else {
                items(
                    items = focusList,
                    key = { "action_${it.id}" },
                ) { action ->
                    val isSlipped = action.dueAtMs != null && action.dueAtMs < startToday && !action.isCompleted
                    EditorialActionRow(
                        action = action,
                        isSlipped = isSlipped,
                        onToggleComplete = { onToggleActionComplete(action) },
                        onClick = {
                            val src = action.sourceNoteId
                            if (src != null && !action.sourceNoteDeleted) onOpenNote(src)
                            else onOpenActions()
                        },
                    )
                    HorizontalDivider(thickness = 1.dp, color = sem.border)
                }
            }

            // Compact Morning/Evening briefing row with solid accent Brief me button & voice readout
            item(key = "briefing") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = if (briefingEvening) "Evening briefing" else "Morning briefing",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 16.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = cs.onSurface,
                            )
                            Text(
                                text = "${activeWorkspace.label} · Tasks, revisions, follow-ups",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                ),
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = { onGenerateBriefing(briefingEvening) },
                            enabled = !isBriefingLoading,
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_generate_briefing"),
                        ) {
                            Text(
                                text = if (isBriefingLoading) "Thinking…" else "Brief me",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                maxLines = 1,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(false to "Morning", true to "Evening").forEach { (isEve, label) ->
                            val selected = briefingEvening == isEve
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) cs.surfaceContainerHigh else cs.background,
                                border = BorderStroke(1.dp, if (selected) cs.onSurface else sem.border),
                                onClick = { briefingEvening = isEve },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_briefing_${label.lowercase()}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) cs.onSurface else cs.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        if (onDraftAiAgenda != null) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = cs.background,
                                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.7f)),
                                onClick = {
                                    if (!isDraftingAgenda) {
                                        isDraftingAgenda = true
                                        aiAgendaError = null
                                        scope.launch {
                                            onDraftAiAgenda(briefingEvening)
                                                .onSuccess { text -> aiAgendaText = text }
                                                .onFailure { err -> aiAgendaError = err.localizedMessage ?: "Agenda draft failed." }
                                            isDraftingAgenda = false
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_ai_draft_agenda"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "AI draft agenda",
                                        tint = cs.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = if (isDraftingAgenda) "Drafting…" else "AI Agenda",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.primary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = cs.background,
                            border = BorderStroke(1.dp, sem.border),
                            onClick = onOpenActions,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_quick_reminder"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Add reminder",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Remind",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    aiAgendaError?.let { err ->
                        Text(
                            text = err,
                            style = MaxMonoLabel,
                            color = cs.error,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }

                    if (!aiAgendaText.isNullOrBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = cs.surfaceContainerLow,
                            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = if (briefingEvening) "AI EVENING WRAP-UP" else "AI MORNING AGENDA",
                                    style = MaxMonoLabel,
                                    color = cs.primary,
                                )
                                Text(
                                    text = aiAgendaText!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurface,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = if (isSpeakingBriefing) cs.primary else cs.background,
                                        border = BorderStroke(1.dp, if (isSpeakingBriefing) cs.primary else cs.onSurface),
                                        onClick = {
                                            if (isSpeakingBriefing) {
                                                MaxAlertTtsPlayer.stopTts()
                                                isSpeakingBriefing = false
                                            } else {
                                                isSpeakingBriefing = true
                                                MaxAlertTtsPlayer.speakOnce(
                                                    context = context,
                                                    text = aiAgendaText!!,
                                                    language = replyLanguage,
                                                    speechRate = ttsSpeechRate,
                                                    usageAlarm = false,
                                                    onComplete = { isSpeakingBriefing = false },
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("home_ai_agenda_speak"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isSpeakingBriefing) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = if (isSpeakingBriefing) "Stop reading" else "Read agenda aloud",
                                                tint = if (isSpeakingBriefing) cs.onPrimary else cs.onSurface,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = if (isSpeakingBriefing) "Stop" else "Read aloud",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSpeakingBriefing) cs.onPrimary else cs.onSurface,
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { aiAgendaText = null },
                                        modifier = Modifier.height(48.dp),
                                    ) { Text("Dismiss", color = cs.onSurfaceVariant) }
                                }
                            }
                        }
                    }

                    if (!briefingText.isNullOrBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = cs.surfaceContainerLow,
                            border = BorderStroke(1.dp, sem.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = briefingText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurface,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = if (isSpeakingBriefing) cs.primary else cs.background,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSpeakingBriefing) cs.primary else cs.onSurface,
                                        ),
                                        onClick = {
                                            if (isSpeakingBriefing) {
                                                MaxAlertTtsPlayer.stopTts()
                                                isSpeakingBriefing = false
                                            } else {
                                                isSpeakingBriefing = true
                                                MaxAlertTtsPlayer.speakOnce(
                                                    context = context,
                                                    text = briefingText,
                                                    language = replyLanguage,
                                                    speechRate = ttsSpeechRate,
                                                    usageAlarm = false,
                                                    onComplete = { isSpeakingBriefing = false },
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("home_briefing_speak"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isSpeakingBriefing) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = if (isSpeakingBriefing) "Stop reading" else "Read aloud",
                                                tint = if (isSpeakingBriefing) cs.onPrimary else cs.onSurface,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = if (isSpeakingBriefing) "Stop" else "Read aloud",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSpeakingBriefing) cs.onPrimary else cs.onSurface,
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = cs.background,
                                        border = BorderStroke(1.dp, sem.border),
                                        onClick = onOpenAssistant,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("home_briefing_ask_max"),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                        ) {
                                            Text(
                                                text = "Follow up in AI",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = cs.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = sem.border)
                }
            }

            // Quiet workspace & memory switcher strip with personality accent dots
            item(key = "workspaces") {
                Column(modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WorkspaceMode.entries.forEach { mode ->
                            val selected = activeWorkspace == mode
                            val accentDot = MaxColorPalette.forProfile(mode.name).dark.primary
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) cs.onSurface else cs.background,
                                border = BorderStroke(1.dp, if (selected) cs.onSurface else sem.border),
                                onClick = { onSelectWorkspace(mode) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_workspace_${mode.name.lowercase()}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(accentDot, CircleShape),
                                    )
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) cs.background else cs.onSurface,
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = cs.background,
                            border = BorderStroke(1.dp, sem.border),
                            onClick = onOpenMemoryManager,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_open_memory_manager"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Psychology,
                                    contentDescription = null,
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Memories",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Secondary quiet metrics / Focus progress card
            if (weeklyStats != null) {
                item(key = "weekly_progress") {
                    Spacer(modifier = Modifier.height(12.dp))
                    WeeklyProgressCard(
                        stats = weeklyStats,
                        onStartFocus = onOpenFocus,
                    )
                }
            }

            // Slipped quick reschedule hint
            if (overdueActions.isNotEmpty()) {
                item(key = "slipped_hint") {
                    val firstSlipped = overdueActions.first()
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, cs.primary.copy(alpha = 0.5f), MaterialTheme.shapes.small)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Slipped: ${firstSlipped.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onRescheduleTomorrow(firstSlipped) }) {
                            Text("Tomorrow", color = cs.primary)
                        }
                    }
                }
            }

            // Recent voice ideas (editorial hairline list)
            item(key = "vault_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 28.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Recent ideas",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurfaceVariant,
                    )
                    TextButton(onClick = onOpenVault) {
                        Text("Open Vault", color = cs.onSurface)
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = sem.border)
            }

            if (recentNotes.isEmpty()) {
                item(key = "vault_empty") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onQuickCapture() }
                            .padding(vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Capture your first voice idea",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface,
                            )
                            Text(
                                text = "Original audio stays private on this device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = sem.border)
                }
            } else {
                items(
                    items = recentNotes,
                    key = { "note_${it.id}" },
                ) { note ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenNote(note.id) }
                            .padding(vertical = 14.dp)
                            .testTag("home_note_card_${note.id}"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = cs.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (note.durationMs > 0L) {
                            WaveformCanvas(
                                samples = note.waveformSamples,
                                activeColor = sem.waveformInactive,
                                inactiveColor = sem.waveformInactive,
                                progressFraction = 1f,
                                barCountOverride = 32,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp),
                            )
                        }
                        val metaParts = buildList {
                            if (note.durationMs > 0L) add(TimeFormatters.formatDurationMs(note.durationMs))
                            else if (note.launchRoute == "LIVE_VOICE") add("Live voice")
                            add(TimeFormatters.formatDateTime(note.createdAtMs))
                            if (note.isPinned) add("pinned")
                        }
                        Text(
                            text = metaParts.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = sem.border)
                }
            }

            if (pendingSuggestionsCount + unprocessedCount > 0 || dueStudyCount > 0 || openClientsCount > 0) {
                item(key = "quiet_meta_footer") {
                    Text(
                        text = "${pendingSuggestionsCount + unprocessedCount} TO REVIEW · $dueStudyCount STUDY · $openClientsCount CLIENTS",
                        style = MaxMonoLabel,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 18.dp)
                            .clickable { onOpenAssistant() },
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialStat(
    value: String,
    label: String,
    accent: Boolean,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 34.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = if (accent) cs.primary else cs.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                lineHeight = 16.sp,
            ),
            color = cs.onSurfaceVariant,
        )
    }
}

@Composable
private fun EditorialActionRow(
    action: ActionItem,
    isSlipped: Boolean,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isUrgentRing = isSlipped || action.priority == Priority.HIGH
    val subtitle = remember(action, isSlipped) {
        buildList {
            if (isSlipped) {
                add("Slipped from earlier")
            } else {
                action.dueAtMs?.let { add(TimeFormatters.formatTime(it)) }
            }
            if (action.subtasks.isNotEmpty()) {
                val done = action.subtasks.count { it.isDone }
                add("subtasks $done of ${action.subtasks.size}")
            }
            if (action.isAlarmGrade) add("alarm on")
            if (action.sourceNoteDeleted) add("original deleted")
        }.joinToString(", ").ifBlank { action.type.label }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = action.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (action.isCompleted) cs.onSurfaceVariant else cs.onSurface,
                textDecoration = if (action.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                ),
                color = if (isSlipped) cs.primary else cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Right-aligned circular stroke checkbox (22dp ring inside 48dp touch target)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleComplete)
                .testTag("home_action_toggle_${action.id}"),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(22.dp)
                    .background(
                        color = if (action.isCompleted) cs.primary else cs.background,
                        shape = CircleShape,
                    )
                    .border(
                        width = 2.dp,
                        color = when {
                            action.isCompleted -> cs.primary
                            isUrgentRing -> cs.primary
                            else -> cs.onSurfaceVariant
                        },
                        shape = CircleShape,
                    ),
            ) {
                if (action.isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Completed",
                        tint = cs.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}
