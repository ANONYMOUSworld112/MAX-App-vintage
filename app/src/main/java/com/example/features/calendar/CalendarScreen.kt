package com.example.features.calendar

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.common.TimeFormatters
import com.example.core.database.entities.ClientRecordEntity
import com.example.core.database.entities.FocusSessionEntity
import com.example.core.database.entities.StudyItemEntity
import com.example.domain.models.ActionItem
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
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
    var selectedDay by remember { androidx.compose.runtime.mutableLongStateOf(todayDay) }
    var monthOffset by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var filterIndex by remember { androidx.compose.runtime.mutableIntStateOf(0) } // 0=All, 1=Tasks, 2=Study, 3=Clients, 4=Focus
    var showQuickAddDialog by remember { mutableStateOf(false) }
    var quickAddTitle by remember { mutableStateOf("") }
    var quickAddHour by remember { androidx.compose.runtime.mutableIntStateOf(9) }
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
        SimpleDateFormat("MMMM", Locale.getDefault()).format(monthCalendar.time)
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

    // Monday-first grid (Mo Tu We Th Fr Sa Su) matching mockup
    val dayCells = remember(monthCalendar) {
        val cal = monthCalendar.clone() as Calendar
        val dow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
        val leadingEmpty = (dow + 5) % 7 // Mon=0, Tue=1, ..., Sun=6
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<Pair<Int, Long>?>()
        repeat(leadingEmpty) { cells.add(null) }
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

    val selectedDateLabel = remember(selectedDay) {
        val ms = selectedDay * 86_400_000L + 43_200_000L
        SimpleDateFormat("EEEE d", Locale.getDefault()).format(Date(ms))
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
            // Bold month header with quiet prev/next controls
            item(key = "cal_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 40.sp,
                            lineHeight = 41.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-1.2).sp,
                        ),
                        color = cs.onSurface,
                    )
                    Row {
                        IconButton(
                            onClick = { monthOffset -= 1 },
                            modifier = Modifier.testTag("calendar_prev_month"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous month",
                                tint = cs.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { monthOffset += 1 },
                            modifier = Modifier.testTag("calendar_next_month"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next month",
                                tint = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Borderless Monday-first calendar grid
            item(key = "cal_grid") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEach { d ->
                            Text(
                                text = d,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(bottom = 8.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }

                    dayCells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (i in 0 until 7) {
                                val cell = week.getOrNull(i)
                                if (cell == null) {
                                    Box(modifier = Modifier.weight(1f).height(46.dp))
                                } else {
                                    val (dayNum, epochDay) = cell
                                    val isSelected = epochDay == selectedDay
                                    val isToday = epochDay == todayDay
                                    val hasEvents = !actionsByDay[epochDay].isNullOrEmpty() ||
                                        !studyByDay[epochDay].isNullOrEmpty() ||
                                        !clientsByDay[epochDay].isNullOrEmpty() ||
                                        !focusByDay[epochDay].isNullOrEmpty()

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .padding(1.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> cs.primary
                                                    else -> cs.background
                                                }
                                            )
                                            .clickable { selectedDay = epochDay },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = 14.sp,
                                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                                                ),
                                                color = when {
                                                    isSelected -> cs.onPrimary
                                                    isToday -> cs.primary
                                                    else -> cs.onSurface
                                                },
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .background(
                                                        color = when {
                                                            !hasEvents -> androidx.compose.ui.graphics.Color.Transparent
                                                            isSelected -> cs.onPrimary
                                                            else -> cs.secondary
                                                        },
                                                        shape = CircleShape,
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Quiet filter chips
            item(key = "cal_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 12.dp),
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

            // Section header: "Monday 21" + compact Add button over hairline divider
            item(key = "agenda_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = selectedDateLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = cs.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = {
                            quickAddTitle = ""
                            quickAddHour = 9
                            quickAddAlarm = false
                            showQuickAddDialog = true
                        },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, sem.border),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("calendar_quick_add_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = cs.onSurface)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", color = cs.onSurface)
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = sem.border)
            }

            if (selectedAgenda.isEmpty() && selectedStudy.isEmpty() && selectedClients.isEmpty() && selectedFocus.isEmpty()) {
                item(key = "agenda_empty") {
                    Text(
                        text = "No scheduled tasks, revisions, client follow-ups, or focus logs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                    HorizontalDivider(thickness = 1.dp, color = sem.border)
                }
            } else {
                items(items = selectedAgenda, key = { "act_${it.id}" }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                item.sourceNoteId?.takeIf { !item.sourceNoteDeleted }?.let(onOpenSourceNote)
                                    ?: onToggleComplete(item)
                            }
                            .padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 16.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (item.isCompleted) cs.onSurfaceVariant else cs.onSurface,
                                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.dueAtMs?.let { TimeFormatters.formatTime(it) } ?: "Task",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                ),
                                color = cs.onSurfaceVariant,
                            )
                        }
                        if (item.isAlarmGrade) {
                            Icon(
                                Icons.Rounded.Alarm,
                                contentDescription = "Alarm",
                                tint = cs.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = sem.border)
                }

                items(items = selectedStudy, key = { "study_${it.id}" }) { s ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenStudyItem(s) }
                            .padding(vertical = 13.dp)
                            .testTag("calendar_study_${s.id}"),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "${s.subject}: ${s.topic}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 16.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = cs.onSurface,
                        )
                        Text(
                            text = "Study revision, ${s.confidence.lowercase()}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                            ),
                            color = cs.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = sem.border)
                }

                items(items = selectedClients, key = { "client_${it.id}" }) { c ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val src = c.sourceNoteId
                                if (!src.isNullOrBlank()) onOpenSourceNote(src) else onOpenFounderHub()
                            }
                            .padding(vertical = 13.dp)
                            .testTag("calendar_client_${c.id}"),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = c.clientName,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 16.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = cs.onSurface,
                        )
                        Text(
                            text = listOfNotNull("Client follow-up", c.nextAction.takeIf { it.isNotBlank() }).joinToString(", "),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                            ),
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = sem.border)
                }

                items(items = selectedFocus, key = { "focus_${it.id}" }) { fs ->
                    val mins = ((fs.actualSeconds + 59) / 60).coerceAtLeast(1)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 13.dp)
                            .testTag("calendar_focus_${fs.id}"),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "Focus: ${fs.title}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 16.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = cs.onSurface,
                        )
                        Text(
                            text = "${TimeFormatters.formatTime(fs.completedAtMs)}, $mins minutes",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                            ),
                            color = cs.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = sem.border)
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
                    Text("Time", style = MaxMonoLabel, color = cs.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(9 to "9 AM", 13 to "1 PM", 18 to "6 PM", 20 to "8 PM").forEach { (hr, label) ->
                            FilterChip(selected = quickAddHour == hr, onClick = { quickAddHour = hr }, label = { Text(label) })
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
