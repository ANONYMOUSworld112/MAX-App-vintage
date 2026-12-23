package com.example.features.assistant

import android.content.Intent
import androidx.core.net.toUri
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.common.TimeFormatters
import com.example.core.database.entities.ChatThreadEntity
import com.example.core.datastore.ReplyLanguage
import com.example.core.datastore.WorkspaceMode
import com.example.core.notifications.MaxAlertTtsPlayer
import com.example.data.repository.AssistantChatTurn
import com.example.data.repository.AssistantModel
import com.example.data.repository.AssistantRole
import com.example.data.repository.GroundingCitation
import com.example.domain.models.VaultNote
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatTab(
    state: ChatUiState,
    savedThreads: List<ChatThreadEntity>,
    activeWorkspace: WorkspaceMode,
    activeProfileId: String = activeWorkspace.name,
    memoryPaused: Boolean,
    replyLanguage: ReplyLanguage,
    availableNotes: List<VaultNote>,
    onSelectModel: (AssistantModel) -> Unit,
    onSelectRole: (AssistantRole) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onToggleMemories: (Boolean) -> Unit,
    onAttachNote: (String?, String?) -> Unit,
    onLoadThread: (String) -> Unit,
    onDeleteThread: (String) -> Unit,
    onPinReplyToMemory: (workspace: String, category: String, text: String) -> Unit,
    onSaveReplyToVault: (AssistantChatTurn) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenResearch: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var showNotePicker by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var replyToPin by remember { mutableStateOf<String?>(null) }
    var speakingIndex by remember { mutableIntStateOf(-1) }
    val listState = rememberLazyListState()

    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors

    DisposableEffect(Unit) {
        onDispose { MaxAlertTtsPlayer.stopTts() }
    }

    LaunchedEffect(state.messages.size, state.streamingText.length) {
        val total = state.messages.size + if (state.isStreaming) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Compact utility strip: Role / Model / Search / Memory / Attach / History / New
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = state.webSearchEnabled,
                    onClick = { onToggleSearch(!state.webSearchEnabled) },
                    leadingIcon = { Icon(Icons.Rounded.Public, null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Web") },
                    modifier = Modifier.testTag("chat_search_toggle"),
                )
                FilterChip(
                    selected = state.includeMemories && !memoryPaused,
                    enabled = !memoryPaused,
                    onClick = { onToggleMemories(!state.includeMemories) },
                    leadingIcon = { Icon(Icons.Rounded.Psychology, null, modifier = Modifier.size(15.dp)) },
                    label = { Text(if (memoryPaused) "Paused" else "Memory") },
                    modifier = Modifier.testTag("chat_memory_toggle"),
                )
                if (state.attachedNoteId != null) {
                    AssistChip(
                        onClick = { onAttachNote(null, null) },
                        leadingIcon = { Icon(Icons.Rounded.Description, null, modifier = Modifier.size(15.dp)) },
                        trailingIcon = { Icon(Icons.Rounded.Close, "Remove note", modifier = Modifier.size(15.dp)) },
                        label = { Text(state.attachedNoteTitle.orEmpty().take(18).ifBlank { "Note" }, maxLines = 1) },
                        modifier = Modifier.testTag("chat_attached_note_chip"),
                    )
                } else {
                    AssistChip(
                        onClick = { showNotePicker = true },
                        enabled = availableNotes.isNotEmpty(),
                        leadingIcon = { Icon(Icons.Rounded.NoteAdd, null, modifier = Modifier.size(15.dp)) },
                        label = { Text("Attach") },
                        modifier = Modifier.testTag("chat_attach_note_button"),
                    )
                }
                AssistantRole.entries.forEach { role ->
                    FilterChip(
                        selected = state.selectedRole == role,
                        onClick = { onSelectRole(role) },
                        label = { Text(role.label) },
                        modifier = Modifier.testTag("chat_role_${role.name.lowercase()}"),
                    )
                }
                AssistantModel.entries.forEach { model ->
                    FilterChip(
                        selected = !state.webSearchEnabled && state.selectedModel == model,
                        onClick = {
                            onToggleSearch(false)
                            onSelectModel(model)
                        },
                        label = { Text(model.label) },
                        modifier = Modifier.testTag("chat_model_${model.name.lowercase()}"),
                    )
                }
            }
            IconButton(
                onClick = { showHistorySheet = true },
                modifier = Modifier.testTag("chat_history_button"),
            ) {
                Icon(Icons.Rounded.History, contentDescription = "Saved conversations", tint = cs.onSurfaceVariant)
            }
            if (state.messages.isNotEmpty() || state.activeThreadId != null) {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("chat_clear_button"),
                ) {
                    Icon(Icons.Rounded.AddComment, contentDescription = "New conversation", tint = cs.onSurfaceVariant)
                }
            }
        }

        if (state.isStreaming && state.streamingText.isBlank()) {
            LinearProgressIndicator(
                color = cs.primary,
                trackColor = sem.border,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        state.statusNotice?.let { notice ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, sem.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
            ) {
                Text(
                    text = notice,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        // Scrollable editorial conversation thread
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.messages.isEmpty() && !state.isStreaming) {
                item(key = "chat_empty") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Plan your afternoon, revise a topic, or search the web.",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 24.sp,
                                lineHeight = 30.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = cs.onSurface,
                        )
                        HorizontalDivider(thickness = 1.dp, color = sem.border)
                        listOf(
                            "Break my exam prep into a 5-day plan",
                            "Compare Room vs DataStore trade-offs",
                            "Latest Android alarm reliability guidelines",
                        ).forEach { prompt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (prompt.startsWith("Latest")) onToggleSearch(true)
                                        onSendMessage(prompt)
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = sem.border)
                        }
                    }
                }
            }

            itemsIndexed(
                items = state.messages,
                key = { idx, _ -> "msg_$idx" },
            ) { idx, turn ->
                val isSpeakingThis = speakingIndex == idx
                EditorialChatTurn(
                    turn = turn,
                    isSpeaking = isSpeakingThis,
                    onToggleSpeak = if (turn.role == "model") {
                        {
                            if (isSpeakingThis) {
                                MaxAlertTtsPlayer.stopTts()
                                speakingIndex = -1
                            } else {
                                speakingIndex = idx
                                MaxAlertTtsPlayer.speakOnce(
                                    context = context,
                                    text = turn.text,
                                    language = replyLanguage,
                                    usageAlarm = false,
                                    onComplete = { if (speakingIndex == idx) speakingIndex = -1 },
                                )
                            }
                        }
                    } else null,
                    onPinToMemory = if (turn.role == "model") {
                        { replyToPin = turn.text.take(400) }
                    } else null,
                    onSaveToVault = if (turn.role == "model") {
                        { onSaveReplyToVault(turn) }
                    } else null,
                )
            }

            if (state.isStreaming && state.streamingText.isNotBlank()) {
                item(key = "msg_streaming") {
                    EditorialChatTurn(
                        turn = AssistantChatTurn(
                            role = "model",
                            text = state.streamingText,
                            citations = state.streamingCitations,
                            searchQueries = state.streamingQueries,
                            modelLabel = state.streamingModelLabel,
                        )
                    )
                }
            }

            state.error?.let { errMsg ->
                item(key = "chat_error") {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = cs.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = cs.onErrorContainer)
                            Text(errMsg, style = MaterialTheme.typography.bodySmall, color = cs.onErrorContainer)
                        }
                    }
                }
            }
        }

        // Deep research shortcut + flat outlined Message MAX composer bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cs.background)
                .imePadding()
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.messages.size <= 2) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = cs.background,
                    border = BorderStroke(1.dp, cs.secondary),
                    onClick = onOpenResearch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_deep_research_shortcut"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Deep research",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = cs.secondary,
                        )
                        Text(
                            text = "Give a topic and get a report file.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                lineHeight = 17.5.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = cs.onSurface,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(
                            text = if (state.webSearchEnabled) "Search and ask MAX" else "Message MAX",
                            color = cs.onSurfaceVariant,
                        )
                    },
                    shape = MaterialTheme.shapes.small,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = cs.background,
                        unfocusedContainerColor = cs.background,
                        focusedBorderColor = cs.onSurface,
                        unfocusedBorderColor = sem.border,
                        cursorColor = cs.primary,
                    ),
                    maxLines = 4,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (draft.isNotBlank() && !state.isStreaming) cs.primary else cs.surfaceContainerHigh,
                    onClick = {
                        if (draft.isNotBlank() && !state.isStreaming) {
                            val text = draft
                            draft = ""
                            onSendMessage(text)
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("chat_send_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = if (draft.isNotBlank() && !state.isStreaming) cs.onPrimary else sem.textDisabled,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }

    if (showNotePicker) {
        ModalBottomSheet(onDismissRequest = { showNotePicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text("Attach Vault note as context", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Only the selected note's summary and transcript excerpt will be sent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                ) {
                    itemsIndexed(availableNotes.take(40), key = { _, n -> n.id }) { idx, note ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAttachNote(note.id, note.title)
                                    showNotePicker = false
                                }
                                .padding(vertical = 10.dp),
                        ) {
                            Text(note.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (note.tldr.isNotBlank()) {
                                Text(note.tldr, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (idx < availableNotes.lastIndex) HorizontalDivider(color = sem.border)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Saved chats (${savedThreads.size})", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = {
                        showHistorySheet = false
                        onClearChat()
                    }) { Text("+ New chat", color = cs.primary) }
                }
                if (savedThreads.isEmpty()) {
                    Text(
                        text = "Your Gemini conversations appear here automatically after you send a message.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                    ) {
                        itemsIndexed(savedThreads, key = { _, t -> t.id }) { idx, thread ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onLoadThread(thread.id)
                                        showHistorySheet = false
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(thread.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${thread.roleName} · ${TimeFormatters.formatDateTime(thread.updatedAtMs)}", style = MaxMonoLabel, color = cs.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteThread(thread.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete chat")
                                }
                            }
                            if (idx < savedThreads.lastIndex) HorizontalDivider(color = sem.border)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    replyToPin?.let { initialSnippet ->
        var text by remember(initialSnippet) { mutableStateOf(initialSnippet) }
        var scope by remember(activeProfileId) { mutableStateOf(activeProfileId) }
        var category by remember { mutableStateOf("CONTEXT") }
        AlertDialog(
            onDismissRequest = { replyToPin = null },
            title = { Text("Pin answer to Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("PERSONAL", "STUDENT", "FOUNDER", "DEVELOPER", "SHARED_GLOBAL").forEach { sc ->
                            FilterChip(
                                selected = scope == sc,
                                onClick = {
                                    scope = sc
                                    if (sc == "SHARED_GLOBAL" && category !in listOf("PREFERRED_LANGUAGE", "RESPONSE_STYLE", "ACCESSIBILITY", "INTERACTION_PREF")) {
                                        category = "INTERACTION_PREF"
                                    }
                                },
                                label = { Text(if (sc == "SHARED_GLOBAL") "SHARED" else sc) },
                            )
                        }
                    }
                    val cats = if (scope == "SHARED_GLOBAL") {
                        listOf("PREFERRED_LANGUAGE", "RESPONSE_STYLE", "ACCESSIBILITY", "INTERACTION_PREF")
                    } else {
                        listOf("GOAL", "PREFERENCE", "COMMITMENT", "CONTEXT")
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        cats.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Memory text") },
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPinReplyToMemory(scope, category, text)
                        replyToPin = null
                    },
                    enabled = text.isNotBlank(),
                    modifier = Modifier.testTag("chat_pin_memory_confirm"),
                ) { Text("Save to Memory") }
            },
            dismissButton = {
                TextButton(onClick = { replyToPin = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun EditorialChatTurn(
    turn: AssistantChatTurn,
    isSpeaking: Boolean = false,
    onToggleSpeak: (() -> Unit)? = null,
    onPinToMemory: (() -> Unit)? = null,
    onSaveToVault: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors
    val isUser = turn.role == "user"

    if (isUser) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = cs.primary,
                modifier = Modifier.widthIn(max = 310.dp),
            ) {
                Text(
                    text = turn.text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = cs.onPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (turn.modelLabel.isNotBlank()) {
                Text(
                    text = turn.modelLabel.uppercase(),
                    style = MaxMonoLabel,
                    color = cs.primary,
                )
            }
            Text(
                text = turn.text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    lineHeight = 25.sp,
                ),
                color = cs.onSurface,
            )
            if (turn.citations.isNotEmpty()) {
                CitationChipRow(citations = turn.citations)
            }
            if (onToggleSpeak != null || onPinToMemory != null || onSaveToVault != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onToggleSpeak != null) {
                        IconButton(
                            onClick = onToggleSpeak,
                            modifier = Modifier.testTag("chat_bubble_speak_toggle"),
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isSpeaking) "Stop reading answer" else "Read answer aloud",
                                tint = if (isSpeaking) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (onPinToMemory != null) {
                        IconButton(
                            onClick = onPinToMemory,
                            modifier = Modifier.testTag("chat_bubble_pin_memory"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pin answer to Memory",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (onSaveToVault != null) {
                        IconButton(
                            onClick = onSaveToVault,
                            modifier = Modifier.testTag("chat_bubble_save_vault"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = "Save answer to Idea Vault",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = sem.border)
        }
    }
}

@Composable
fun CitationChipRow(
    citations: List<GroundingCitation>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        citations.forEachIndexed { idx, cite ->
            AssistChip(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, cite.uri.toUri()))
                    }
                },
                leadingIcon = { Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(14.dp)) },
                label = { Text("[${idx + 1}] ${cite.domain}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}
