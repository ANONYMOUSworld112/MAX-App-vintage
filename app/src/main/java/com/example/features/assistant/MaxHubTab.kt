package com.example.features.assistant

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.TimeFormatters
import com.example.core.database.entities.ClientRecordEntity
import com.example.core.database.entities.MemoryItemEntity
import com.example.core.database.entities.ProjectEntity
import com.example.core.database.entities.StudyItemEntity
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Style
import com.example.core.datastore.ReplyLanguage
import com.example.core.datastore.WorkspaceMode
import com.example.core.design.MaxCard
import com.example.ui.theme.MaxMonoLabel

@Composable
fun MaxHubTab(
    hubViewModel: MaxHubViewModel,
    activeWorkspace: WorkspaceMode,
    memoryPaused: Boolean,
    replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    studyStreakCount: Int = 0,
    studyReviewsToday: Int = 0,
    onOpenStudyDeck: (List<StudyItemEntity>) -> Unit = {},
    onRecordStudyReviewWithStreak: (String, String) -> Unit = { id, conf -> hubViewModel.recordStudyReview(id, conf) },
    onSetMemoryPaused: (Boolean) -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenMemoryManager: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by hubViewModel.uiState.collectAsStateWithLifecycle()
    val memories by hubViewModel.memories.collectAsStateWithLifecycle()
    val studyItems by hubViewModel.studyItems.collectAsStateWithLifecycle()
    val projects by hubViewModel.projects.collectAsStateWithLifecycle()
    val clients by hubViewModel.clients.collectAsStateWithLifecycle()

    val defaultSection = remember(activeWorkspace) {
        when (activeWorkspace) {
            WorkspaceMode.STUDENT -> 2
            WorkspaceMode.FOUNDER -> 3
            WorkspaceMode.PERSONAL, WorkspaceMode.DEVELOPER -> 0
        }
    }
    var sectionIndex by remember(defaultSection) { mutableIntStateOf(defaultSection) } // 0=Ask, 1=Memory, 2=Student, 3=Founder
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxSize()) {
        val cs = MaterialTheme.colorScheme
        val sem = com.example.ui.theme.MaxThemeDefaults.semanticColors
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val sections = listOf(
                0 to ("Ask MAX" to Icons.Rounded.Search),
                1 to ("Memory" to Icons.Rounded.Psychology),
                2 to ("Student" to Icons.Rounded.School),
                3 to ("Founder" to Icons.Rounded.WorkOutline),
            )
            sections.forEach { (idx, pair) ->
                val selected = sectionIndex == idx
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (selected) cs.onSurface else cs.background,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (selected) cs.onSurface else sem.border,
                    ),
                    onClick = { sectionIndex = idx },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hub_section_$idx"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Icon(
                            pair.second,
                            contentDescription = null,
                            tint = if (selected) cs.background else cs.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = pair.first,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) cs.background else cs.onSurface,
                        )
                    }
                }
            }
            AssistChip(
                onClick = onOpenMemoryManager,
                leadingIcon = { Icon(Icons.Rounded.Psychology, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Manage profiles") },
                modifier = Modifier.testTag("hub_open_memory_manager"),
            )
        }

        if (state.isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        state.error?.let { err ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        state.statusMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (sectionIndex) {
                0 -> askMaxSection(
                    state = state,
                    workspace = activeWorkspace,
                    memoryPaused = memoryPaused,
                    onAsk = { q -> hubViewModel.askKnowledge(q, activeWorkspace, memoryPaused, replyLanguage) },
                    onOpenNote = onOpenNote,
                )
                1 -> memorySection(
                    memories = memories,
                    memoryPaused = memoryPaused,
                    activeWorkspace = activeWorkspace,
                    onSetPaused = onSetMemoryPaused,
                    onAddMemory = { ws, cat, text -> hubViewModel.addMemory(ws, cat, text) },
                    onToggleActive = hubViewModel::toggleMemoryActive,
                    onDeleteMemory = hubViewModel::deleteMemory,
                )
                2 -> studentSection(
                    state = state,
                    studyItems = studyItems,
                    studyStreakCount = studyStreakCount,
                    studyReviewsToday = studyReviewsToday,
                    onOpenStudyDeck = onOpenStudyDeck,
                    onGeneratePackage = { text, hint -> hubViewModel.generateStudyPackage(text, hint, replyLanguage) },
                    onSavePackage = { pkg -> hubViewModel.saveStudyPackageToRevision(pkg) },
                    onRecordReview = onRecordStudyReviewWithStreak,
                    onDeleteStudy = hubViewModel::deleteStudyItem,
                    onGenerateExamPlan = { subj, days, hrs -> hubViewModel.generateExamPlan(subj, days, hrs, replyLanguage) },
                )
                else -> founderSection(
                    state = state,
                    workspace = activeWorkspace,
                    projects = projects,
                    clients = clients,
                    onExtractClient = { text -> hubViewModel.extractClientBrief(text, replyLanguage) },
                    onApproveClient = { brief -> hubViewModel.approveExtractedClient(brief) },
                    onDismissClient = hubViewModel::dismissExtractedClient,
                    onDeleteClient = hubViewModel::deleteClient,
                    onDraftDocument = { docType, client -> hubViewModel.draftClientDocument(docType, client, replyLanguage) },
                    onShareDraft = { title, text ->
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, title)
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share draft"))
                    },
                    onAddProject = { ws, name, obj, blk, dec -> hubViewModel.addManualProject(ws, name, obj, blk, dec) },
                    onDeleteProject = hubViewModel::deleteProject,
                    onAnalyzeDiscovery = { notes -> hubViewModel.analyzeCustomerDiscovery(notes, replyLanguage) },
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.askMaxSection(
    state: HubUiState,
    workspace: WorkspaceMode,
    memoryPaused: Boolean,
    onAsk: (String) -> Unit,
    onOpenNote: (String) -> Unit,
) {
    item(key = "ask_card") {
        var query by remember { mutableStateOf("") }
        MaxCard {
            Text("Ask MAX · Universal Search", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Searches your Idea Vault, Actions, Projects, Clients, Study queue${if (memoryPaused) "" else ", and ${workspace.label} memories"} — grounded strictly in your saved data.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Ask across your notes & commitments") },
                placeholder = { Text("e.g., What did the client ask for? / My OS revision topics") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ask_max_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onAsk(query) },
                enabled = query.isNotBlank() && !state.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ask_max_button"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Search my knowledge")
            }
        }
    }

    state.askResult?.let { result ->
        item(key = "ask_result") {
            MaxCard {
                Text("ANSWER", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(result.answer, style = MaterialTheme.typography.bodyMedium)
                if (result.sources.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("MATCHED SOURCES", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        result.sources.forEach { src ->
                            AssistChip(
                                onClick = { if (src.kind == "NOTE") onOpenNote(src.id) },
                                label = { Text("${src.kind}: ${src.title.take(28)}") },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.memorySection(
    memories: List<MemoryItemEntity>,
    memoryPaused: Boolean,
    activeWorkspace: WorkspaceMode,
    onSetPaused: (Boolean) -> Unit,
    onAddMemory: (String, String, String) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit,
) {
    item(key = "mem_controls") {
        var newText by remember { mutableStateOf("") }
        var selectedScope by remember { mutableStateOf(activeWorkspace.name) }
        var selectedCategory by remember { mutableStateOf("GOAL") }
        MaxCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Personal Memory", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (memoryPaused) "Paused — MAX will not inject memories." else "Only approved items guide briefings & Ask MAX.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = !memoryPaused,
                    onCheckedChange = { onSetPaused(!it) },
                    modifier = Modifier.testTag("memory_active_switch"),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf("ALL", "PERSONAL", "STUDENT", "FOUNDER").forEach { sc ->
                    FilterChip(selected = selectedScope == sc, onClick = { selectedScope = sc }, label = { Text(sc) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf("GOAL", "PREFERENCE", "COMMITMENT", "CONTEXT").forEach { cat ->
                    FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = newText,
                onValueChange = { newText = it },
                label = { Text("Add approved memory") },
                placeholder = { Text("e.g., OS exam on Jan 15; prefer concise bullet summaries") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onAddMemory(selectedScope, selectedCategory, newText)
                    newText = ""
                },
                enabled = newText.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save memory")
            }
        }
    }

    items(memories, key = { it.id }) { mem ->
        MaxCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("${mem.workspace} · ${mem.category}", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = mem.isActive, onCheckedChange = { onToggleActive(mem.id, it) })
                    IconButton(onClick = { onDeleteMemory(mem.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory")
                    }
                }
            }
            Text(mem.content, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.studentSection(
    state: HubUiState,
    studyItems: List<StudyItemEntity>,
    studyStreakCount: Int,
    studyReviewsToday: Int,
    onOpenStudyDeck: (List<StudyItemEntity>) -> Unit,
    onGeneratePackage: (String, String) -> Unit,
    onSavePackage: (com.example.data.repository.StudyPackageResult) -> Unit,
    onRecordReview: (String, String) -> Unit,
    onDeleteStudy: (String) -> Unit,
    onGenerateExamPlan: (String, Int, Float) -> Unit,
) {
    item(key = "study_streak_banner") {
        val now = remember { System.currentTimeMillis() }
        val dueItems = remember(studyItems, now) {
            studyItems.filter { it.nextReviewAtMs <= TimeFormatters.endOfDayMs(now) }
        }
        val deckTarget = dueItems.ifEmpty { studyItems }
        val cardCount = remember(deckTarget) { buildFlashcardDeck(deckTarget).size }
        MaxCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = if (studyStreakCount > 0) "$studyStreakCount-day study streak" else "Start your study streak",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "$studyReviewsToday reviewed today · ${dueItems.size} topic${if (dueItems.size == 1) "" else "s"} due",
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Button(
                    onClick = { onOpenStudyDeck(deckTarget) },
                    enabled = studyItems.isNotEmpty(),
                    modifier = Modifier.testTag("student_start_deck_button"),
                ) {
                    Icon(Icons.Rounded.Style, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Deck ($cardCount)")
                }
            }
        }
    }

    item(key = "study_gen") {
        var subject by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        MaxCard {
            Text("AI Study Coach", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Generate structured lecture summaries, concepts, formulas, flashcards, and active-recall questions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject (e.g., Operating Systems)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Lecture notes or topic") },
                placeholder = { Text("Paste notes or type 'Deadlocks & Banker's Algorithm'") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onGeneratePackage(content, subject) },
                enabled = content.isNotBlank() && !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Build study package") }
        }
    }

    state.studyPackage?.let { pkg ->
        item(key = "study_pkg_out") {
            MaxCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${pkg.subject}: ${pkg.topic}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { onSavePackage(pkg) }) { Text("Save to queue") }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(pkg.summary, style = MaterialTheme.typography.bodySmall)
                if (pkg.keyConcepts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("CONCEPTS", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                    pkg.keyConcepts.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                }
                if (pkg.flashcards.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("FLASHCARDS (${pkg.flashcards.size})", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                    pkg.flashcards.forEach { fc ->
                        Text("Q: ${fc.question}\nA: ${fc.answer}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 3.dp))
                    }
                }
            }
        }
    }

    item(key = "exam_planner") {
        var subjects by remember { mutableStateOf("") }
        var daysStr by remember { mutableStateOf("10") }
        var hoursStr by remember { mutableStateOf("3") }
        MaxCard {
            Text("Exam Prep Planner", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = subjects,
                onValueChange = { subjects = it },
                label = { Text("Subjects / syllabus topics") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = daysStr,
                    onValueChange = { daysStr = it.filter(Char::isDigit) },
                    label = { Text("Days left") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = hoursStr,
                    onValueChange = { hoursStr = it },
                    label = { Text("Hours/day") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    onGenerateExamPlan(
                        subjects,
                        daysStr.toIntOrNull()?.coerceIn(1, 180) ?: 10,
                        hoursStr.toFloatOrNull()?.coerceIn(0.5f, 16f) ?: 3f,
                    )
                },
                enabled = subjects.isNotBlank() && !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Generate revision schedule") }
            state.examPlanText?.let { plan ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(plan, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    if (studyItems.isNotEmpty()) {
        item(key = "rev_header") {
            Text("SMART REVISION QUEUE (${studyItems.size})", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
        }
        items(studyItems, key = { it.id }) { item ->
            MaxCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${item.subject} · ${item.topic}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Confidence: ${item.confidence} · Next: ${TimeFormatters.formatShortDate(item.nextReviewAtMs)}",
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { onOpenStudyDeck(listOf(item)) },
                            modifier = Modifier.testTag("study_review_item_${item.id}"),
                        ) { Text("Review") }
                        IconButton(onClick = { onDeleteStudy(item.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete study item")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("WEAK" to "Weak (+1d)", "MEDIUM" to "OK (+3d)", "STRONG" to "Strong (+7d)").forEach { (key, label) ->
                        OutlinedButton(onClick = { onRecordReview(item.id, key) }, modifier = Modifier.weight(1f)) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.founderSection(
    state: HubUiState,
    workspace: WorkspaceMode,
    projects: List<ProjectEntity>,
    clients: List<ClientRecordEntity>,
    onExtractClient: (String) -> Unit,
    onApproveClient: (com.example.data.repository.ExtractedClientBrief) -> Unit,
    onDismissClient: () -> Unit,
    onDeleteClient: (String) -> Unit,
    onDraftDocument: (String, ClientRecordEntity) -> Unit,
    onShareDraft: (String, String) -> Unit,
    onAddProject: (WorkspaceMode, String, String, String, String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onAnalyzeDiscovery: (String) -> Unit,
) {
    item(key = "client_extract") {
        var meetingNotes by remember { mutableStateOf("") }
        MaxCard {
            Text("Client & Meeting Manager", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Extract client brief from consented meeting notes. Nothing is saved until you approve.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = meetingNotes,
                onValueChange = { meetingNotes = it },
                label = { Text("Meeting notes or transcript") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onExtractClient(meetingNotes) },
                enabled = meetingNotes.isNotBlank() && !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Extract client brief") }
        }
    }

    state.extractedClient?.let { brief ->
        item(key = "client_approve") {
            MaxCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Text("REVIEW BEFORE SAVING", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("${brief.clientName}", style = MaterialTheme.typography.titleSmall)
                Text("Requirement: ${brief.requirement}", style = MaterialTheme.typography.bodySmall)
                Text("Budget: ${brief.budgetNote} · Deadline: ${brief.deadlineText}", style = MaterialTheme.typography.bodySmall)
                if (brief.concerns.isNotBlank()) Text("Concerns: ${brief.concerns}", style = MaterialTheme.typography.bodySmall)
                Text("Next action: ${brief.nextAction}", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismissClient, modifier = Modifier.weight(1f)) { Text("Dismiss") }
                    Button(onClick = { onApproveClient(brief) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Approve & save")
                    }
                }
            }
        }
    }

    if (clients.isNotEmpty()) {
        item(key = "clients_header") {
            Text("CLIENTS & FOLLOW-UPS (${clients.size})", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
        }
        items(clients, key = { it.id }) { c ->
            MaxCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.clientName, style = MaterialTheme.typography.titleSmall)
                        Text("${c.status} · Budget: ${c.budgetNote.ifBlank { "TBD" }}", style = MaxMonoLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteClient(c.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete client")
                    }
                }
                if (c.requirement.isNotBlank()) Text(c.requirement, style = MaterialTheme.typography.bodySmall)
                if (c.nextAction.isNotBlank()) Text("Next: ${c.nextAction}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    AssistChip(onClick = { onDraftDocument("Follow-up Message", c) }, label = { Text("Draft follow-up") })
                    AssistChip(onClick = { onDraftDocument("Business Proposal", c) }, label = { Text("Draft proposal") })
                    AssistChip(onClick = { onDraftDocument("Statement of Work", c) }, label = { Text("Draft SOW") })
                }
            }
        }
    }

    state.draftedDocument?.let { doc ->
        item(key = "draft_doc") {
            MaxCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(state.draftedDocumentTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onShareDraft(state.draftedDocumentTitle, doc) }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share draft")
                    }
                }
                Text(doc, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    item(key = "project_add") {
        var name by remember { mutableStateOf("") }
        var obj by remember { mutableStateOf("") }
        var blockers by remember { mutableStateOf("") }
        var decisions by remember { mutableStateOf("") }
        MaxCard {
            Text("Project Tracker", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = obj, onValueChange = { obj = it }, label = { Text("Objective") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = blockers, onValueChange = { blockers = it }, label = { Text("Blockers (optional)") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(value = decisions, onValueChange = { decisions = it }, label = { Text("Key decisions (optional)") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    onAddProject(workspace, name, obj, blockers, decisions)
                    name = ""; obj = ""; blockers = ""; decisions = ""
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save project") }
        }
    }

    items(projects, key = { it.id }) { p ->
        MaxCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(p.name, style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = { onDeleteProject(p.id) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete project")
                }
            }
            if (p.objective.isNotBlank()) Text(p.objective, style = MaterialTheme.typography.bodySmall)
            if (p.blockers.isNotBlank()) Text("Blockers: ${p.blockers}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            if (p.decisions.isNotBlank()) Text("Decisions: ${p.decisions}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    item(key = "discovery") {
        var interviewNotes by remember { mutableStateOf("") }
        MaxCard {
            Text("Customer Discovery Analyzer", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = interviewNotes,
                onValueChange = { interviewNotes = it },
                label = { Text("Paste interview notes") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onAnalyzeDiscovery(interviewNotes) },
                enabled = interviewNotes.isNotBlank() && !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Find repeated problems") }
            state.discoveryReport?.let { rep ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(rep, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
