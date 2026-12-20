package com.example.features.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.common.TimeFormatters
import com.example.core.design.MaxCard
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import com.example.core.database.entities.ClientRecordEntity
import com.example.core.database.entities.FocusSessionEntity
import com.example.core.database.entities.StudyItemEntity
import com.example.domain.models.ActionItem
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarScreen(
    actions: List<ActionItem>,
    studyItems: List<StudyItemEntity> = emptyList(),
    clients: List<ClientRecordEntity> = emptyList(),
    focusSessions: List<FocusSessionEntity> = emptyList(),
    onToggleComplete: (ActionItem) -> Unit,
    onQuickAddTask: (title: String, dueAtMs: Long, isAlarmGrade: Boolean) -> Unit = { _, _, _ -> },
    onOpenSourceNote: (String) -> Unit,
    onOpenStudyItem: (StudyItemEntity) -> Unit = {},
    onOpenFounderHub: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val todayDay = remember { TimeFormatters.epochDay(System.currentTimeMillis()) }
    var selectedDay by remember { mutableStateOf(todayDay) }
    var monthOffset by remember { mutableStateOf(0) }
    var filterIndex by remember { mutableStateOf(0) } // 0=All, 1=Tasks, 2=Study, 3=Clients, 4=Focus
    var showQuickAddDialog by remember { mutableStateOf(false) }
    var quickAddTitle by remember { mutableStateOf("") }
    var quickAddHour by remember { mutableStateOf(9) }
    var quickAddAlarm by remember { mutableStateOf(false) }

    val monthCalendar = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, monthOffset)
        }
    }

    val monthTitle = remember(monthCalendar) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(monthCalendar.time)
    }

    val actionsByDay = remember(actions) {
        actions.mapNotNull { item ->
            val due = item.dueAtMs ?: return@mapNotNull null
            TimeFormatters.epochDay(due) to item
        }.groupBy({ it.first }, { it.second })
    }
    val studyByDay = remember(studyItems) {
        studyItems.groupBy { TimeFormatters.epochDay(it.nextReviewAtMs) }
    }
    val clientsByDay = remember(clients) {
        clients.filter { it.status != "CLOSED" && it.followUpAtMs != null }
            .groupBy { TimeFormatters.epochDay(it.followUpAtMs!!) }
    }
    val focusByDay = remember(focusSessions) {
        focusSessions.groupBy { TimeFormatters.epochDay(it.completedAtMs) }
    }

    val dayCells = remember(monthCalendar) {
        val cal = monthCalendar.clone() as Calendar
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // Sunday=0
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<Pair<Int, Long>?>()
        repeat(firstDayOfWeek) { cells.add(null) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            cells.add(day to TimeFormatters.epochDay(cal.timeInMillis))
        }
        cells
    }

    val selectedAgenda = remember(actionsByDay, selectedDay, filterIndex) {
        if (filterIndex == 0 || filterIndex == 1) {
            actionsByDay[selectedDay].orEmpty().sortedBy { it.dueAtMs ?: 0L }
        } else emptyList()
    }
    val selectedStudy = remember(studyByDay, selectedDay, filterIndex) {
        if (filterIndex == 0 || filterIndex == 2) studyByDay[selectedDay].orEmpty() else emptyList()
    }
    val selectedClients = remember(clientsByDay, selectedDay, filterIndex) {
        if (filterIndex == 0 || filterIndex == 3) clientsByDay[selectedDay].orEmpty() else emptyList()
    }
    val selectedFocus = remember(focusByDay, selectedDay, filterIndex) {
        if (filterIndex == 0 || filterIndex == 4) focusByDay[selectedDay].orEmpty() else emptyList()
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "cal_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Calendar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${actions.count { it.dueAtMs != null } + studyItems.size + clients.count { it.followUpAtMs != null }} EVENTS",
                        style = MaxMonoLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "cal_grid") {
                MaxCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = { monthOffset -= 1 },
                            modifier = Modifier.testTag("calendar_prev_month"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        IconButton(
                            onClick = { monthOffset += 1 },
                            modifier = Modifier.testTag("calendar_next_month"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                            Text(
                                text = d,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaxMonoLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    dayCells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (i in 0 until 7) {
                                val cell = week.getOrNull(i)
                                if (cell == null) {
                                    Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val (dayNum, epochDay) = cell
                                    val isSelected = epochDay == selectedDay
                                    val isToday = epochDay == todayDay
                                    val hasActions = !actionsByDay[epochDay].isNullOrEmpty()
                                    val hasStudy = !studyByDay[epochDay].isNullOrEmpty()
                                    val hasClients = !clientsByDay[epochDay].isNullOrEmpty()
                                    val hasFocus = !focusByDay[epochDay].isNullOrEmpty()
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                                }
                                            )
                                            .clickable { selectedDay = epochDay },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                            if (hasActions || hasStudy || hasClients || hasFocus) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    if (hasActions) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .background(
                                                                    if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                                    else MaterialTheme.colorScheme.primary,
                                                                    CircleShape,
                                                                )
                                                        )
                                                    }
                                                    if (hasStudy) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .background(
                                                                    if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                                                    else MaterialTheme.colorScheme.tertiary,
                                                                    CircleShape,
                                                                )
                                                        )
                                                    }
                                                    if (hasClients) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .background(
                                                                    if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                                                    else MaterialTheme.colorScheme.secondary,
                                                                    CircleShape,
                                                                )
                                                        )
                                                    }
                                                    if (hasFocus) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .background(
                                                                    if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)
                                                                    else MaxThemeDefaults.semanticColors.success,
                                                                    CircleShape,
                                                                )
                                                        )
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

            item(key = "cal_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("All", "Tasks", "Study", "Clients", "Focus").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = filterIndex == idx,
                            onClick = { filterIndex = idx },
                            label = { Text(label) },
                            modifier = Modifier.testTag("calendar_filter_$idx"),
                        )
                    }
                }
            }

            item(key = "agenda_header") {
                val agendaDateMs = selectedDay * 86_400_000L + 43_200_000L
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (selectedDay == todayDay) "Today's Agenda" else "Agenda · ${TimeFormatters.formatShortDate(agendaDateMs)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    OutlinedButton(
                        onClick = {
                            quickAddTitle = ""
                            quickAddHour = 9
                            quickAddAlarm = false
                            showQuickAddDialog = true
                        },
                        modifier = Modifier.testTag("calendar_quick_add_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            if (selectedAgenda.isEmpty() && selectedStudy.isEmpty() && selectedClients.isEmpty() && selectedFocus.isEmpty()) {
                item(key = "agenda_empty") {
                    MaxCard {
                        Text(
                            text = "No scheduled tasks, study revisions, client follow-ups, or focus logs on this date.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(items = selectedAgenda, key = { "act_${it.id}" }) { item ->
                    MaxCard(
                        onClick = {
                            item.sourceNoteId?.takeIf { !item.sourceNoteDeleted }?.let(onOpenSourceNote)
                        },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onToggleComplete(item) }) {
                                Icon(
                                    imageVector = if (item.isCompleted) Icons.Rounded.CheckCircle
                                    else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Toggle completion",
                                    tint = if (item.isCompleted) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                item.dueAtMs?.let {
                                    Text("TASK · ${TimeFormatters.formatTime(it)}", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            if (item.isAlarmGrade) {
                                Icon(Icons.Rounded.Alarm, contentDescription = "Alarm", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                        }
                    }
                }
                items(items = selectedStudy, key = { "study_${it.id}" }) { s ->
                    MaxCard(
                        onClick = { onOpenStudyItem(s) },
                        modifier = Modifier.testTag("calendar_study_${s.id}"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.School, contentDescription = "Study revision", tint = MaterialTheme.colorScheme.tertiary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${s.subject}: ${s.topic}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "STUDY REVISION · ${s.confidence} · Tap to review deck",
                                    style = MaxMonoLabel,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                    }
                }
                items(items = selectedClients, key = { "client_${it.id}" }) { c ->
                    MaxCard(
                        onClick = {
                            val src = c.sourceNoteId
                            if (!src.isNullOrBlank()) onOpenSourceNote(src) else onOpenFounderHub()
                        },
                        modifier = Modifier.testTag("calendar_client_${c.id}"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.WorkOutline, contentDescription = "Client follow-up", tint = MaterialTheme.colorScheme.secondary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.clientName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "CLIENT FOLLOW-UP · ${c.status}",
                                    style = MaxMonoLabel,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                if (c.nextAction.isNotBlank()) {
                                    Text(c.nextAction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                items(items = selectedFocus, key = { "focus_${it.id}" }) { fs ->
                    val mins = ((fs.actualSeconds + 59) / 60).coerceAtLeast(1)
                    val sem = MaxThemeDefaults.semanticColors
                    MaxCard(
                        modifier = Modifier.testTag("calendar_focus_${fs.id}"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Timer, contentDescription = "Focus session", tint = sem.success)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fs.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "FOCUS · ${mins}m · ${TimeFormatters.formatTime(fs.completedAtMs)}",
                                    style = MaxMonoLabel,
                                    color = sem.success,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickAddDialog) {
        val dateLabel = TimeFormatters.formatShortDate(selectedDay * 86_400_000L + 43_200_000L)
        AlertDialog(
            onDismissRequest = { showQuickAddDialog = false },
            title = { Text("Quick add · $dateLabel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = quickAddTitle,
                        onValueChange = { quickAddTitle = it },
                        label = { Text("Task or reminder title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calendar_quick_add_input"),
                    )
                    Text("Time", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(9 to "9 AM", 13 to "1 PM", 18 to "6 PM", 20 to "8 PM").forEach { (hr, label) ->
                            FilterChip(
                                selected = quickAddHour == hr,
                                onClick = { quickAddHour = hr },
                                label = { Text(label) },
                            )
                        }
                    }
                    FilterChip(
                        selected = quickAddAlarm,
                        onClick = { quickAddAlarm = !quickAddAlarm },
                        leadingIcon = { Icon(Icons.Rounded.Alarm, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (quickAddAlarm) "Alarm-grade ON" else "Standard task") },
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = quickAddTitle.trim().isNotEmpty(),
                    onClick = {
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = selectedDay * 86_400_000L + 43_200_000L
                            set(Calendar.HOUR_OF_DAY, quickAddHour)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onQuickAddTask(quickAddTitle.trim(), cal.timeInMillis, quickAddAlarm)
                        showQuickAddDialog = false
                    },
                    modifier = Modifier.testTag("calendar_quick_add_save"),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showQuickAddDialog = false }) { Text("Cancel") }
            },
        )
    }
}
