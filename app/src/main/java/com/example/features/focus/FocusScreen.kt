package com.example.features.focus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.TimeFormatters
import com.example.core.database.entities.FocusSessionEntity
import com.example.core.database.entities.StudyItemEntity
import com.example.core.design.MaxCard
import com.example.core.design.MaxIconButton
import com.example.core.design.MaxPrimaryButton
import com.example.core.design.MaxSecondaryButton
import com.example.core.design.MaxSectionHeader
import com.example.core.design.MaxStatusPill
import com.example.data.repository.DailyFocusBucket
import com.example.data.repository.FocusRepository
import com.example.data.repository.WeeklyProgressStats
import com.example.domain.models.ActionItem
import com.example.services.focus.FocusPhase
import com.example.services.focus.FocusTimerService
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxMonoTimer
import com.example.ui.theme.MaxThemeDefaults

@Composable
fun WeeklyProgressCard(
    stats: WeeklyProgressStats,
    onStartFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors
    val goalProgress = (stats.todayFocusMinutes.toFloat() / stats.dailyGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)

    MaxCard(
        modifier = modifier.testTag("home_weekly_progress_card"),
        containerColor = cs.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Weekly progress",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
                Text(
                    text = "${stats.totalFocusMinutes} min · ${stats.totalSessions} sessions · ${stats.tasksCompletedThisWeek} done",
                    style = MaxMonoLabel,
                    color = cs.onSurfaceVariant,
                )
            }
            if (stats.focusStreakDays > 0) {
                MaxStatusPill(
                    label = "${stats.focusStreakDays}d streak",
                    containerColor = sem.warningContainer,
                    contentColor = sem.warning,
                    showDot = false,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        WeeklyFocusBarChart(
            buckets = stats.dailyBuckets,
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Today's focus goal",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
            )
            Text(
                text = "${stats.todayFocusMinutes} / ${stats.dailyGoalMinutes} min",
                style = MaxMonoLabel,
                color = cs.primary,
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { goalProgress },
            color = cs.primary,
            trackColor = cs.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        MaxSecondaryButton(
            text = "Open focus timer",
            onClick = onStartFocus,
            icon = Icons.Rounded.Timer,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_open_focus_button"),
        )
    }
}

@Composable
fun WeeklyFocusBarChart(
    buckets: List<DailyFocusBucket>,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val maxMinutes = remember(buckets) {
        (buckets.maxOfOrNull { it.focusMinutes } ?: 0).coerceAtLeast(30)
    }

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            if (buckets.isEmpty()) return@Canvas
            val count = buckets.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())
            val maxH = size.height

            buckets.forEachIndexed { idx, bucket ->
                val isToday = idx == buckets.lastIndex
                val ratio = (bucket.focusMinutes.toFloat() / maxMinutes).coerceIn(0f, 1f)
                val barH = if (bucket.focusMinutes > 0) (maxH * ratio).coerceAtLeast(6.dp.toPx()) else 4.dp.toPx()
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                val y = maxH - barH

                drawRect(
                    color = cs.surfaceContainerHigh,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, maxH),
                )
                drawRect(
                    color = when {
                        bucket.focusMinutes == 0 -> cs.outlineVariant
                        isToday -> cs.primary
                        else -> cs.primary.copy(alpha = 0.65f)
                    },
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barH),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            buckets.forEachIndexed { idx, bucket ->
                val isToday = idx == buckets.lastIndex
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = bucket.dayLabel,
                        style = MaxMonoLabel,
                        color = if (isToday) cs.primary else cs.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun FocusScreen(
    stats: WeeklyProgressStats,
    recentSessions: List<FocusSessionEntity>,
    openTasks: List<ActionItem>,
    studyItems: List<StudyItemEntity>,
    pomodoroEnabled: Boolean = true,
    shortBreakMinutes: Int = 5,
    longBreakMinutes: Int = 15,
    preselectedLinkType: String? = null,
    preselectedLinkId: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors
    val presets = remember { listOf(15, 25, 45, 60) }
    val timerState by FocusTimerService.timerState.collectAsStateWithLifecycle()

    var selectedMinutes by remember { mutableIntStateOf(25) }
    var linkedType by remember(preselectedLinkType) {
        mutableStateOf(preselectedLinkType ?: FocusRepository.LINK_STANDALONE)
    }
    var linkedId by remember(preselectedLinkId) { mutableStateOf(preselectedLinkId) }
    var markLinkedDoneOnFinish by remember { mutableStateOf(false) }

    val isActive = timerState.isActive
    val isRunning = timerState.isRunning
    val activePhase = timerState.phase
    val isBreakPhase = isActive && activePhase != FocusPhase.FOCUS

    val activeTask = remember(linkedType, linkedId, openTasks) {
        if (linkedType == FocusRepository.LINK_TASK) openTasks.firstOrNull { it.id == linkedId } else null
    }
    val activeStudy = remember(linkedType, linkedId, studyItems) {
        if (linkedType == FocusRepository.LINK_STUDY) studyItems.firstOrNull { it.id == linkedId } else null
    }
    val draftTitle = when {
        activeTask != null -> activeTask.title
        activeStudy != null -> "${activeStudy.subject}: ${activeStudy.topic}"
        else -> "Deep focus session"
    }
    val displayTitle = if (isActive) timerState.title else draftTitle

    BackHandler { onBack() }

    val displayedRemaining = if (isActive) timerState.remainingSeconds else selectedMinutes * 60
    val totalSeconds = (if (isActive) timerState.totalPhaseSeconds else selectedMinutes * 60).coerceAtLeast(1)
    val progress = (1f - displayedRemaining.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val formattedClock = remember(displayedRemaining) {
        val m = displayedRemaining / 60
        val s = displayedRemaining % 60
        "%02d:%02d".format(m, s)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "focus_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Focus",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = androidx.compose.ui.unit.TextUnit(40f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    lineHeight = androidx.compose.ui.unit.TextUnit(41f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                    letterSpacing = androidx.compose.ui.unit.TextUnit(-1.2f, androidx.compose.ui.unit.TextUnitType.Sp),
                                ),
                                color = cs.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                text = "${if (isActive) activePhase.label else "FOCUS TIMER"} · $displayTitle",
                                style = MaxMonoLabel,
                                color = if (isBreakPhase) sem.success else cs.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = cs.background,
                            border = BorderStroke(1.dp, cs.onSurface),
                            onClick = onBack,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("focus_back_button"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            ) {
                                Text(
                                    text = "Back",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.onSurface,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 1.dp, color = cs.onSurface)
                    if (stats.focusStreakDays > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Focus streak",
                                tint = sem.warning,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "${stats.focusStreakDays}d",
                                style = MaxMonoLabel,
                                color = sem.warning,
                            )
                        }
                    }
                }
            }

            // Timer Ring Card
            item(key = "timer_card") {
                MaxCard(containerColor = cs.surfaceContainerLow) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(220.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 10.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                drawArc(
                                    color = cs.surfaceContainerHigh,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                )
                                drawArc(
                                    color = if (isBreakPhase) sem.success else cs.primary,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formattedClock,
                                    style = MaxMonoTimer,
                                    color = cs.onSurface,
                                    modifier = Modifier.testTag("focus_timer_clock"),
                                )
                                Text(
                                    text = when {
                                        isActive && isRunning -> activePhase.label
                                        isActive && !isRunning -> "PAUSED"
                                        else -> "READY"
                                    },
                                    style = MaxMonoLabel,
                                    color = when {
                                        isBreakPhase -> sem.success
                                        isRunning -> cs.primary
                                        else -> cs.onSurfaceVariant
                                    },
                                )
                                if (pomodoroEnabled) {
                                    Spacer(Modifier.height(6.dp))
                                    val cycleMod = timerState.completedCycles % 4
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        repeat(4) { idx ->
                                            Surface(
                                                modifier = Modifier.size(6.dp),
                                                shape = CircleShape,
                                                color = if (idx < cycleMod) cs.primary else cs.outlineVariant,
                                            ) {}
                                        }
                                    }
                                }
                            }
                        }

                        if (pomodoroEnabled) {
                            Text(
                                text = "Pomodoro: ${if (isActive) timerState.focusMinutes else selectedMinutes}m focus · ${shortBreakMinutes}m / ${longBreakMinutes}m breaks · runs in background",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                        }

                        // Duration presets
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            presets.forEach { mins ->
                                FilterChip(
                                    selected = selectedMinutes == mins,
                                    enabled = !isActive,
                                    onClick = {
                                        selectedMinutes = mins
                                        FocusTimerService.clearBanner()
                                    },
                                    label = { Text("${mins}m") },
                                    modifier = Modifier.testTag("focus_preset_$mins"),
                                )
                            }
                        }

                        // Primary timer controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MaxPrimaryButton(
                                text = when {
                                    isActive && isRunning -> "Pause"
                                    isActive && !isRunning -> "Resume"
                                    else -> "Start focus"
                                },
                                icon = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                onClick = {
                                    FocusTimerService.clearBanner()
                                    when {
                                        isActive && isRunning -> FocusTimerService.pause(context)
                                        isActive && !isRunning -> FocusTimerService.resume(context)
                                        else -> FocusTimerService.startFocus(
                                            context = context,
                                            title = draftTitle,
                                            linkedType = linkedType,
                                            linkedId = linkedId,
                                            focusMinutes = selectedMinutes,
                                            shortBreakMinutes = shortBreakMinutes,
                                            longBreakMinutes = longBreakMinutes,
                                            pomodoroEnabled = pomodoroEnabled,
                                            markLinkedDone = markLinkedDoneOnFinish && linkedId != null,
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("focus_toggle_button"),
                            )
                            if (isActive) {
                                MaxSecondaryButton(
                                    text = if (isBreakPhase) "End break" else "Stop & log",
                                    icon = Icons.Rounded.CheckCircle,
                                    onClick = {
                                        FocusTimerService.stop(
                                            context = context,
                                            savePartial = !isBreakPhase && timerState.elapsedFocusSeconds >= 10,
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("focus_log_button"),
                                )
                                if (pomodoroEnabled) {
                                    MaxIconButton(
                                        icon = Icons.Rounded.SkipNext,
                                        contentDescription = "Skip phase",
                                        onClick = { FocusTimerService.skipPhase(context) },
                                        modifier = Modifier.testTag("focus_skip_button"),
                                    )
                                }
                            } else {
                                MaxIconButton(
                                    icon = Icons.Rounded.Refresh,
                                    contentDescription = "Reset",
                                    enabled = false,
                                    onClick = {},
                                    modifier = Modifier.testTag("focus_reset_button"),
                                )
                            }
                        }

                        timerState.statusBanner?.let { msg ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = sem.successContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = sem.success,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Link to Task or Study item
            item(key = "link_target") {
                MaxCard(containerColor = cs.surfaceContainerLow) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Link to task or study item",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = linkedType == FocusRepository.LINK_STANDALONE,
                                onClick = {
                                    linkedType = FocusRepository.LINK_STANDALONE
                                    linkedId = null
                                },
                                label = { Text("Standalone") },
                                modifier = Modifier.testTag("focus_link_standalone"),
                            )
                            openTasks.take(6).forEach { task ->
                                val selected = linkedType == FocusRepository.LINK_TASK && linkedId == task.id
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        linkedType = FocusRepository.LINK_TASK
                                        linkedId = task.id
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.TaskAlt, null, modifier = Modifier.size(16.dp))
                                    },
                                    label = {
                                        Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    },
                                    modifier = Modifier.testTag("focus_link_task_${task.id}"),
                                )
                            }
                            studyItems.take(6).forEach { item ->
                                val selected = linkedType == FocusRepository.LINK_STUDY && linkedId == item.id
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        linkedType = FocusRepository.LINK_STUDY
                                        linkedId = item.id
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.School, null, modifier = Modifier.size(16.dp))
                                    },
                                    label = {
                                        Text(item.topic, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    },
                                    modifier = Modifier.testTag("focus_link_study_${item.id}"),
                                )
                            }
                        }

                        if (linkedId != null && linkedType != FocusRepository.LINK_STANDALONE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = markLinkedDoneOnFinish,
                                    onCheckedChange = { markLinkedDoneOnFinish = it },
                                    modifier = Modifier.testTag("focus_mark_done_checkbox"),
                                )
                                Text(
                                    text = if (linkedType == FocusRepository.LINK_TASK) {
                                        "Mark task complete when session finishes"
                                    } else {
                                        "Log a study review when session finishes"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Weekly Insights section
            item(key = "weekly_insights_card") {
                MaxCard(containerColor = cs.surfaceContainerLow) {
                    Text(
                        text = "7-day insights",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InsightMetric("${stats.totalFocusMinutes}m", "Focus", Modifier.weight(1f))
                        InsightMetric("${stats.totalSessions}", "Sessions", Modifier.weight(1f))
                        InsightMetric("${stats.tasksCompletedThisWeek}", "Tasks", Modifier.weight(1f))
                        InsightMetric("${stats.studyReviewsThisWeek}", "Reviews", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(14.dp))
                    WeeklyFocusBarChart(
                        buckets = stats.dailyBuckets,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp),
                    )
                }
            }

            // Recent Sessions
            if (recentSessions.isNotEmpty()) {
                item(key = "recent_sessions_header") {
                    MaxSectionHeader(title = "Recent focus sessions")
                }
                items(
                    items = recentSessions.take(10),
                    key = { "fs_${it.id}" },
                    contentType = { "focus_session" },
                ) { session ->
                    MaxCard(containerColor = cs.surfaceContainerLow) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${session.linkedType} · ${TimeFormatters.formatDateTime(session.completedAtMs)}",
                                    style = MaxMonoLabel,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            val mins = ((session.actualSeconds + 59) / 60).coerceAtLeast(1)
                            MaxStatusPill(
                                label = "${mins}m",
                                containerColor = if (session.wasCompleted) sem.successContainer else cs.primaryContainer,
                                contentColor = if (session.wasCompleted) sem.success else cs.primary,
                                showDot = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, MaxThemeDefaults.semanticColors.border),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurface,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
