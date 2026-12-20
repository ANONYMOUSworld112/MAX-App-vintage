package com.example.features.actions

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.TimeFormatters
import com.example.core.datastore.NotificationAlertMode
import com.example.core.datastore.ReplyLanguage
import com.example.core.design.AlarmHealthBanner
import com.example.core.design.EmptyStateView
import com.example.core.design.MaxCard
import com.example.core.notifications.MaxAlertTtsPlayer
import com.example.domain.models.ActionItem
import com.example.domain.models.ActionType
import com.example.domain.models.AlarmHealthStatus
import com.example.domain.models.DismissChallenge
import com.example.domain.models.Priority
import com.example.domain.models.ReminderAlertMode
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapVert
import com.example.domain.models.RepeatRule
import com.example.domain.models.SubtaskItem
import com.example.domain.models.VaultNote
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults
import java.util.UUID
import java.util.Calendar
import java.util.concurrent.TimeUnit

@Composable
fun ActionsScreen(
    actions: List<ActionItem>,
    availableNotes: List<VaultNote>,
    alarmHealth: AlarmHealthStatus,
    defaultAlertMode: NotificationAlertMode = NotificationAlertMode.SOUND,
    defaultSoundTitle: String = "System default",
    defaultSoundUri: String? = null,
    replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ttsSpeechRate: Float = 1.0f,
    preLinkedNoteId: String? = null,
    onConsumePreLink: () -> Unit = {},
    onSaveAction: (
        id: String?,
        type: ActionType,
        title: String,
        notes: String,
        dueAtMs: Long?,
        repeatRule: RepeatRule,
        priority: Priority,
        isAlarmGrade: Boolean,
        dismissChallenge: DismissChallenge,
        sourceNoteId: String?,
        sourceNoteTitle: String?,
        alertMode: ReminderAlertMode,
        customSoundUri: String?,
        customSoundTitle: String?,
        spokenText: String,
        subtasks: List<SubtaskItem>,
    ) -> Unit,
    onToggleComplete: (ActionItem) -> Unit,
    onToggleSubtask: (actionId: String, subtaskId: String) -> Unit = { _, _ -> },
    onDeleteAction: (ActionItem) -> Unit,
    onOpenSourceNote: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onStartFocus: (ActionItem) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var tabIndex by remember { mutableIntStateOf(0) } // 0=Upcoming/All, 1=Today, 2=Overdue, 3=Done
    var priorityFilter by remember { mutableStateOf<Priority?>(null) } // null = All
    var sortByPriority by remember { mutableStateOf(false) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingAction by remember { mutableStateOf<ActionItem?>(null) }
    var editorPreLinkedNote by remember { mutableStateOf<VaultNote?>(null) }

    LaunchedEffect(preLinkedNoteId, availableNotes) {
        if (!preLinkedNoteId.isNullOrBlank()) {
            editorPreLinkedNote = availableNotes.firstOrNull { it.id == preLinkedNoteId }
            editingAction = null
            showEditorSheet = true
            onConsumePreLink()
        }
    }

    val nowMs = remember { System.currentTimeMillis() }
    val startToday = remember(nowMs) { TimeFormatters.startOfDayMs(nowMs) }
    val endToday = remember(nowMs) { TimeFormatters.endOfDayMs(nowMs) }

    val filtered = remember(actions, tabIndex, priorityFilter, sortByPriority, startToday, endToday) {
        val base = when (tabIndex) {
            1 -> actions.filter { !it.isCompleted && (it.dueAtMs == null || it.dueAtMs in startToday..endToday) }
            2 -> actions.filter { !it.isCompleted && it.dueAtMs != null && it.dueAtMs < startToday }
            3 -> actions.filter { it.isCompleted }
            else -> actions.filter { !it.isCompleted }
        }.let { list ->
            if (priorityFilter != null) list.filter { it.priority == priorityFilter } else list
        }
        if (sortByPriority) {
            base.sortedWith(
                compareByDescending<ActionItem> { it.priority.ordinal }
                    .thenBy { it.dueAtMs ?: Long.MAX_VALUE }
            )
        } else {
            base.sortedWith(
                compareBy<ActionItem> { it.dueAtMs ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority.ordinal }
            )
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Action Engine",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Button(
                        onClick = {
                            editingAction = null
                            editorPreLinkedNote = null
                            showEditorSheet = true
                        },
                        modifier = Modifier.testTag("actions_new_button"),
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New")
                    }
                }

                if (!alarmHealth.allCriticalReady) {
                    AlarmHealthBanner(health = alarmHealth, onFixClick = onOpenSettings)
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf("Open", "Today", "Overdue", "Done")
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            selected = tabIndex == idx,
                            onClick = { tabIndex = idx },
                            modifier = Modifier.testTag("actions_tab_$idx"),
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = sortByPriority,
                        onClick = { sortByPriority = !sortByPriority },
                        leadingIcon = {
                            Icon(Icons.Rounded.SwapVert, null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(if (sortByPriority) "Sort: Priority" else "Sort: Due") },
                        modifier = Modifier.testTag("actions_sort_priority"),
                    )
                    Priority.entries.reversed().forEach { pri ->
                        FilterChip(
                            selected = priorityFilter == pri,
                            onClick = { priorityFilter = if (priorityFilter == pri) null else pri },
                            label = { Text(pri.label) },
                            modifier = Modifier.testTag("actions_filter_${pri.name.lowercase()}"),
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.TaskAlt,
                    title = when (tabIndex) {
                        2 -> "Nothing overdue"
                        3 -> "No completed items yet"
                        else -> "Your slate is clear"
                    },
                    subtitle = "Create manual tasks or alarm-grade reminders anytime — completely independent of AI.",
                    actionLabel = "Add reminder",
                    onAction = {
                        editingAction = null
                        editorPreLinkedNote = null
                        showEditorSheet = true
                    },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = filtered,
                        key = { it.id },
                        contentType = { "action_item" },
                    ) { item ->
                        ActionItemCard(
                            item = item,
                            onToggleComplete = { onToggleComplete(item) },
                            onToggleSubtask = { subId -> onToggleSubtask(item.id, subId) },
                            onEdit = {
                                editingAction = item
                                editorPreLinkedNote = null
                                showEditorSheet = true
                            },
                            onDelete = { onDeleteAction(item) },
                            onStartFocus = { onStartFocus(item) },
                            onOpenSourceNote = {
                                item.sourceNoteId?.takeIf { !item.sourceNoteDeleted }?.let(onOpenSourceNote)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        ActionEditorBottomSheet(
            existing = editingAction,
            preLinkedNote = editorPreLinkedNote,
            availableNotes = availableNotes,
            exactAlarmsAllowed = alarmHealth.exactAlarmsAllowed,
            defaultAlertMode = defaultAlertMode,
            defaultSoundTitle = defaultSoundTitle,
            defaultSoundUri = defaultSoundUri,
            replyLanguage = replyLanguage,
            ttsSpeechRate = ttsSpeechRate,
            onDismiss = { showEditorSheet = false },
            onSave = { type, title, notes, dueMs, repeat, priority, alarmGrade, challenge, note, alertMode, soundUri, soundTitle, spokenText, subtasks ->
                onSaveAction(
                    editingAction?.id,
                    type,
                    title,
                    notes,
                    dueMs,
                    repeat,
                    priority,
                    alarmGrade,
                    challenge,
                    note?.id ?: editingAction?.sourceNoteId,
                    note?.title ?: editingAction?.sourceNoteTitle,
                    alertMode,
                    soundUri,
                    soundTitle,
                    spokenText,
                    subtasks,
                )
                showEditorSheet = false
            },
        )
    }
}

@Composable
private fun ActionItemCard(
    item: ActionItem,
    onToggleComplete: () -> Unit,
    onToggleSubtask: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStartFocus: () -> Unit,
    onOpenSourceNote: () -> Unit,
) {
    val sem = MaxThemeDefaults.semanticColors
    MaxCard(
        onClick = onEdit,
        modifier = Modifier.testTag("action_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.testTag("action_check_${item.id}"),
            ) {
                Icon(
                    imageVector = if (item.isCompleted) Icons.Rounded.CheckCircle
                    else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (item.isCompleted) "Completed" else "Complete action",
                    tint = if (item.isCompleted) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = item.type.label,
                        style = MaxMonoLabel,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    val priColor = when (item.priority) {
                        Priority.HIGH -> MaterialTheme.colorScheme.error
                        Priority.MEDIUM -> sem.warning
                        Priority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = priColor.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = item.priority.label.uppercase(),
                            style = MaxMonoLabel,
                            color = priColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    item.dueAtMs?.let { due ->
                        Text(
                            text = TimeFormatters.formatDateTime(due),
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (item.isAlarmGrade) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = "Alarm-grade reminder",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (item.alertMode == ReminderAlertMode.SPEAK || item.alertMode == ReminderAlertMode.SOUND_AND_SPEAK) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Reads text aloud",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp),
                        )
                    } else if (!item.customSoundUri.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = "Custom alert sound",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            if (!item.isCompleted) {
                IconButton(
                    onClick = onStartFocus,
                    modifier = Modifier.testTag("action_focus_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Start focus timer",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("action_delete_${item.id}"),
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete action", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (item.subtasks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            val doneCount = item.subtasks.count { it.isDone }
            Text(
                text = "Subtasks $doneCount/${item.subtasks.size}",
                style = MaxMonoLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp, bottom = 2.dp),
            )
            item.subtasks.forEach { sub ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { onToggleSubtask(sub.id) },
                        modifier = Modifier.testTag("subtask_toggle_${sub.id}"),
                    ) {
                        Icon(
                            imageVector = if (sub.isDone) Icons.Rounded.CheckCircle
                            else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (sub.isDone) "Subtask completed" else "Complete subtask",
                            tint = if (sub.isDone) sem.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = sub.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (sub.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (sub.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (item.sourceNoteId != null) {
            Spacer(modifier = Modifier.height(8.dp))
            if (item.sourceNoteDeleted) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Text(
                        text = "Original deleted",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    onClick = onOpenSourceNote,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Link, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Hear idea: ${item.sourceNoteTitle ?: "Source note"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionEditorBottomSheet(
    existing: ActionItem?,
    preLinkedNote: VaultNote?,
    availableNotes: List<VaultNote>,
    exactAlarmsAllowed: Boolean,
    defaultAlertMode: NotificationAlertMode,
    defaultSoundTitle: String,
    defaultSoundUri: String?,
    replyLanguage: ReplyLanguage,
    ttsSpeechRate: Float,
    onDismiss: () -> Unit,
    onSave: (
        ActionType,
        String,
        String,
        Long?,
        RepeatRule,
        Priority,
        Boolean,
        DismissChallenge,
        VaultNote?,
        ReminderAlertMode,
        String?,
        String?,
        String,
        List<SubtaskItem>,
    ) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: ActionType.REMINDER) }
    var repeat by remember { mutableStateOf(existing?.repeatRule ?: RepeatRule.NONE) }
    var priority by remember { mutableStateOf(existing?.priority ?: Priority.MEDIUM) }
    var isAlarmGrade by remember { mutableStateOf(existing?.isAlarmGrade ?: true) }
    var challenge by remember { mutableStateOf(existing?.dismissChallenge ?: DismissChallenge.TAP) }
    var selectedNote by remember { mutableStateOf(preLinkedNote) }
    var alertMode by remember { mutableStateOf(existing?.alertMode ?: ReminderAlertMode.DEFAULT) }
    var customSoundUri by remember { mutableStateOf(existing?.customSoundUri) }
    var customSoundTitle by remember { mutableStateOf(existing?.customSoundTitle) }
    var spokenText by remember { mutableStateOf(existing?.spokenText ?: "") }
    var subtasks by remember { mutableStateOf(existing?.subtasks ?: emptyList()) }
    var newSubtaskText by remember { mutableStateOf("") }
    var isPreviewPlaying by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val pickedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (pickedUri == null) {
                customSoundUri = null
                customSoundTitle = null
            } else {
                customSoundUri = pickedUri.toString()
                customSoundTitle = MaxAlertTtsPlayer.resolveSoundTitle(context, pickedUri)
            }
        }
    }

    val audioFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { pickedUri ->
        if (pickedUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    pickedUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            customSoundUri = pickedUri.toString()
            customSoundTitle = MaxAlertTtsPlayer.resolveSoundTitle(context, pickedUri)
        }
    }

    DisposableEffect(Unit) {
        onDispose { MaxAlertTtsPlayer.stopAll() }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    // Quick time presets + exact Date/Time pickers
    var dueAtMs by remember {
        mutableStateOf<Long?>(
            existing?.dueAtMs ?: (System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1))
        )
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = dueAtMs ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedUtc = dateState.selectedDateMillis
                        if (pickedUtc != null) {
                            val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = pickedUtc
                            }
                            val localCal = Calendar.getInstance().apply {
                                timeInMillis = dueAtMs ?: (System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1))
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            dueAtMs = localCal.timeInMillis
                        }
                        showDatePicker = false
                        showTimePicker = true
                    }
                ) { Text("Pick time") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        val baseCal = Calendar.getInstance().apply {
            timeInMillis = dueAtMs ?: (System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(5))
        }
        val timeState = rememberTimePickerState(
            initialHour = baseCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = baseCal.get(Calendar.MINUTE),
        )
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = Calendar.getInstance().apply {
                            timeInMillis = dueAtMs ?: System.currentTimeMillis()
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        dueAtMs = updated.timeInMillis
                        showTimePicker = false
                    }
                ) { Text("Set time") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            title = { Text("Choose alarm time") },
            text = { TimePicker(state = timeState) },
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (existing == null) "New task or reminder" else "Edit action",
                style = MaterialTheme.typography.titleLarge,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.label) },
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text("What needs to happen?") },
                isError = validationError != null,
                supportingText = validationError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("action_editor_title_input"),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Priority", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Priority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.label) },
                        modifier = Modifier.testTag("action_editor_priority_${p.name.lowercase()}"),
                    )
                }
            }

            Text("Subtasks", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
            subtasks.forEach { sub ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            subtasks = subtasks.map { if (it.id == sub.id) it.copy(isDone = !it.isDone) else it }
                        },
                    ) {
                        Icon(
                            imageVector = if (sub.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Toggle subtask",
                            tint = if (sub.isDone) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = sub.title,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { subtasks = subtasks.filterNot { it.id == sub.id } },
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove subtask")
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newSubtaskText,
                    onValueChange = { newSubtaskText = it },
                    label = { Text("Add subtask step") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("action_editor_subtask_input"),
                )
                OutlinedButton(
                    onClick = {
                        val trimmed = newSubtaskText.trim()
                        if (trimmed.isNotEmpty()) {
                            subtasks = subtasks + SubtaskItem(id = UUID.randomUUID().toString(), title = trimmed)
                            newSubtaskText = ""
                        }
                    },
                    modifier = Modifier.testTag("action_editor_add_subtask_btn"),
                ) { Text("Add") }
            }

            Text("Schedule", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = dueAtMs?.let { TimeFormatters.formatDateTime(it) } ?: "No due date",
                    style = MaterialTheme.typography.titleSmall,
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.testTag("action_editor_pick_datetime"),
                ) { Text("Pick date & time") }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val quickPresets = listOf(
                    "+1 min" to (System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(1)),
                    "+15 min" to (System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(15)),
                    "+1 hour" to (System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1)),
                    "Tonight 8 PM" to Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
                    }.timeInMillis,
                    "Tomorrow 9 AM" to Calendar.getInstance().apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                        set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                    }.timeInMillis,
                    "No date" to null,
                )
                quickPresets.forEach { (label, ms) ->
                    OutlinedButton(onClick = { dueAtMs = ms }) { Text(label) }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Alarm-grade reminder", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (exactAlarmsAllowed) "Uses exact AlarmManager precision."
                        else "Exact alarms disabled in OS; delivery may be delayed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = isAlarmGrade,
                    onCheckedChange = { isAlarmGrade = it },
                    modifier = Modifier.testTag("action_editor_alarm_switch"),
                )
            }

            if (isAlarmGrade) {
                Text("Dismiss mode", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DismissChallenge.entries.forEach { ch ->
                        FilterChip(
                            selected = challenge == ch,
                            onClick = { challenge = ch },
                            label = { Text(ch.label) },
                        )
                    }
                }
            }

            // Per-reminder custom sound or AI read-aloud text
            val effectivePreviewMode = MaxAlertTtsPlayer.resolveEffectiveAlertMode(alertMode, defaultAlertMode)
            Text("Alert sound or read aloud", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReminderAlertMode.entries.forEach { mode ->
                    FilterChip(
                        selected = alertMode == mode,
                        onClick = { alertMode = mode },
                        label = {
                            Text(
                                if (mode == ReminderAlertMode.DEFAULT) {
                                    "Default (${defaultAlertMode.label})"
                                } else mode.label
                            )
                        },
                        modifier = Modifier.testTag("action_editor_alert_mode_${mode.name.lowercase()}"),
                    )
                }
            }

            if (effectivePreviewMode == NotificationAlertMode.SOUND || effectivePreviewMode == NotificationAlertMode.SOUND_AND_SPEAK) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Sound: ${customSoundTitle ?: defaultSoundTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (!customSoundUri.isNullOrBlank()) {
                        TextButton(onClick = {
                            customSoundUri = null
                            customSoundTitle = null
                        }) { Text("Use default") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val existingUri = customSoundUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION or RingtoneManager.TYPE_ALARM)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Reminder sound")
                                if (existingUri != null) {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
                                }
                            }
                            runCatching { ringtonePickerLauncher.launch(intent) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("action_editor_pick_ringtone"),
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ringtone", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { runCatching { audioFilePickerLauncher.launch(arrayOf("audio/*")) } },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("action_editor_pick_audio"),
                    ) {
                        Icon(Icons.Rounded.AudioFile, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Audio file", maxLines = 1)
                    }
                }
            }

            if (effectivePreviewMode == NotificationAlertMode.SPEAK || effectivePreviewMode == NotificationAlertMode.SOUND_AND_SPEAK) {
                OutlinedTextField(
                    value = spokenText,
                    onValueChange = { spokenText = it },
                    label = { Text("Text to read aloud (optional)") },
                    supportingText = { Text("If blank, MAX reads the reminder title and notes aloud.") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("action_editor_spoken_text_input"),
                )
            }

            OutlinedButton(
                onClick = {
                    if (isPreviewPlaying) {
                        MaxAlertTtsPlayer.stopAll()
                        isPreviewPlaying = false
                    } else {
                        isPreviewPlaying = true
                        val soundUri = MaxAlertTtsPlayer.resolveSoundUri(
                            reminderSoundUri = customSoundUri,
                            globalDefaultSoundUri = defaultSoundUri,
                            fallbackRingtoneType = RingtoneManager.TYPE_NOTIFICATION,
                        )
                        val speak = MaxAlertTtsPlayer.resolveSpokenText(spokenText, title, notes)
                        when (effectivePreviewMode) {
                            NotificationAlertMode.SOUND -> MaxAlertTtsPlayer.playSoundOnce(
                                context = context,
                                soundUri = soundUri,
                                fallbackType = RingtoneManager.TYPE_NOTIFICATION,
                                usageAlarm = false,
                                onComplete = { isPreviewPlaying = false },
                            )
                            NotificationAlertMode.SPEAK -> MaxAlertTtsPlayer.speakOnce(
                                context = context,
                                text = speak,
                                language = replyLanguage,
                                speechRate = ttsSpeechRate,
                                usageAlarm = false,
                                onComplete = { isPreviewPlaying = false },
                            )
                            NotificationAlertMode.SOUND_AND_SPEAK -> MaxAlertTtsPlayer.playSoundOnce(
                                context = context,
                                soundUri = soundUri,
                                fallbackType = RingtoneManager.TYPE_NOTIFICATION,
                                usageAlarm = false,
                                onComplete = {
                                    MaxAlertTtsPlayer.speakOnce(
                                        context = context,
                                        text = speak,
                                        language = replyLanguage,
                                        speechRate = ttsSpeechRate,
                                        usageAlarm = false,
                                        onComplete = { isPreviewPlaying = false },
                                    )
                                },
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("action_editor_preview_alert"),
            ) {
                Icon(
                    imageVector = if (isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isPreviewPlaying) "Stop preview" else "Preview alert")
            }

            Text("Repeat", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RepeatRule.entries.forEach { r ->
                    FilterChip(
                        selected = repeat == r,
                        onClick = { repeat = r },
                        label = { Text(r.label) },
                    )
                }
            }

            if (availableNotes.isNotEmpty()) {
                Text("Link source idea (optional)", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedNote == null,
                        onClick = { selectedNote = null },
                        label = { Text("None") },
                    )
                    availableNotes.take(6).forEach { note ->
                        FilterChip(
                            selected = selectedNote?.id == note.id,
                            onClick = { selectedNote = note },
                            label = { Text(note.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) { Text("Cancel") }
                Button(
                    onClick = {
                        if (title.trim().isBlank()) {
                            validationError = "Please enter a title."
                        } else {
                            MaxAlertTtsPlayer.stopAll()
                            onSave(
                                type,
                                title,
                                notes,
                                dueAtMs,
                                repeat,
                                priority,
                                isAlarmGrade,
                                challenge,
                                selectedNote,
                                alertMode,
                                customSoundUri,
                                customSoundTitle,
                                spokenText,
                                subtasks,
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("action_editor_save_button"),
                ) {
                    Text(if (existing == null) "Save" else "Update")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
