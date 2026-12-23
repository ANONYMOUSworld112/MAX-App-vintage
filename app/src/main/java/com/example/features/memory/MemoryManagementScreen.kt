package com.example.features.memory

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.common.TimeFormatters
import com.example.core.design.MaxCard
import com.example.core.memory.DecryptedMemory
import com.example.domain.personality.PersonalityRegistry
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults

@Composable
fun MemoryManagementScreen(
    viewModel: MemoryManagementViewModel,
    activeProfileId: String,
    onActivateProfile: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()

    var editingMemory by remember { mutableStateOf<DecryptedMemory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showNewProfileDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val isSharedTab = state.selectedProfileId == PersonalityRegistry.PROFILE_SHARED_GLOBAL
    val selectedProfile = remember(profiles, state.selectedProfileId) {
        profiles.firstOrNull { it.id == state.selectedProfileId }
    }
    val categoryChips = remember(selectedProfile, isSharedTab) {
        val list = if (isSharedTab) {
            PersonalityRegistry.SHARED_GLOBAL_ALLOWED_CATEGORIES.toList().sorted()
        } else {
            selectedProfile?.let { PersonalityRegistry.defaultCategories(it) }
                ?: listOf("GOAL", "PREFERENCE", "PROJECT", "CONTEXT")
        }
        listOf("ALL") + list
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingMemory = null
                    showAddDialog = true
                },
                modifier = Modifier.testTag("memory_add_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add memory")
            }
        },
        modifier = modifier.fillMaxSize(),
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Editorial header
                item(key = "mem_header") {
                    val cs = MaterialTheme.colorScheme
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Memory",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = androidx.compose.ui.unit.TextUnit(40f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    lineHeight = androidx.compose.ui.unit.TextUnit(41f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                    letterSpacing = androidx.compose.ui.unit.TextUnit(-1.2f, androidx.compose.ui.unit.TextUnitType.Sp),
                                ),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = cs.primary,
                                    onClick = { showNewProfileDialog = true },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("memory_new_profile_button"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                    ) {
                                        Text(
                                            text = "New",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = cs.onPrimary,
                                        )
                                    }
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = cs.background,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, cs.onSurface),
                                    onClick = onBack,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("memory_back_button"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                    ) {
                                        Text(
                                            text = "Back",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = cs.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "STRICT PER-PERSONALITY ISOLATION",
                            style = MaxMonoLabel,
                            color = cs.primary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(thickness = 1.dp, color = cs.onSurface)
                    }
                }

                // Profile Selector Strip with accent dots
                item(key = "profile_strip") {
                    val cs = MaterialTheme.colorScheme
                    val sem = MaxThemeDefaults.semanticColors
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        profiles.forEach { profile ->
                            val selected = state.selectedProfileId == profile.id
                            val dot = com.example.ui.theme.MaxColorPalette.forProfile(profile.id).dark.primary
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) cs.onSurface else cs.background,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (selected) cs.onSurface else sem.border,
                                ),
                                onClick = { viewModel.selectProfile(profile.id) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("memory_tab_${profile.id.lowercase()}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(dot, androidx.compose.foundation.shape.CircleShape),
                                    )
                                    Text(
                                        text = profile.displayName.removePrefix("MAX ").trim(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) cs.background else cs.onSurface,
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (isSharedTab) cs.onSurface else cs.background,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSharedTab) cs.onSurface else sem.border,
                            ),
                            onClick = { viewModel.selectProfile(PersonalityRegistry.PROFILE_SHARED_GLOBAL) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("memory_tab_shared_global"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = if (isSharedTab) cs.background else cs.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Shared",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSharedTab) cs.background else cs.onSurface,
                                )
                            }
                        }
                    }
                }

                if (state.isLoading) {
                    item(key = "mem_loading") {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }

                state.bannerMessage?.let { msg ->
                    item(key = "mem_banner") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (state.isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (state.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = viewModel::clearBanner) { Text("OK") }
                            }
                        }
                    }
                }

                // Profile Overview & Isolation Controls
                item(key = "profile_overview") {
                    MaxCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isSharedTab) "Shared Global Preferences" else (selectedProfile?.displayName ?: state.selectedProfileId),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = if (isSharedTab) {
                                        "Restricted strictly to language, tone, accessibility, and general interaction preferences. Private facts are blocked."
                                    } else {
                                        selectedProfile?.tagline.orEmpty()
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = "${state.totalCount} items",
                                    style = MaxMonoLabel,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "NAMESPACE: ${PersonalityRegistry.namespaceFor(state.selectedProfileId)}",
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        if (!isSharedTab && selectedProfile != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Allow Shared Global prefs", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "Turn off for 100% air-gapped profile isolation.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = selectedProfile.allowSharedMemory,
                                    onCheckedChange = { viewModel.setAllowShared(selectedProfile.id, it) },
                                    modifier = Modifier.testTag("memory_allow_shared_switch"),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Memory collection enabled", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = selectedProfile.memoryCollectionEnabled,
                                    onCheckedChange = { viewModel.setCollectionEnabled(selectedProfile.id, it) },
                                    modifier = Modifier.testTag("memory_collection_switch"),
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (activeProfileId != selectedProfile.id) {
                                    Button(
                                        onClick = { onActivateProfile(selectedProfile.id) },
                                        modifier = Modifier.weight(1f).testTag("memory_activate_profile_button"),
                                    ) { Text("Set active") }
                                } else {
                                    OutlinedButton(
                                        onClick = {},
                                        enabled = false,
                                        modifier = Modifier.weight(1f),
                                    ) { Text("Currently active") }
                                }
                                OutlinedButton(
                                    onClick = { showClearConfirm = true },
                                    enabled = state.totalCount > 0,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f).testTag("memory_clear_profile_button"),
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Clear all")
                                }
                            }
                        } else if (isSharedTab && state.totalCount > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { showClearConfirm = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth().testTag("memory_clear_shared_button"),
                            ) { Text("Clear Shared Global preferences") }
                        }
                    }
                }

                // Search & Category Filters
                item(key = "mem_search") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            leadingIcon = { Icon(Icons.Rounded.Search, null) },
                            placeholder = { Text("Search ${state.selectedProfileId} memories...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("memory_search_input"),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            categoryChips.forEach { cat ->
                                FilterChip(
                                    selected = state.selectedCategory == cat,
                                    onClick = { viewModel.selectCategory(cat) },
                                    label = { Text(cat) },
                                )
                            }
                        }
                    }
                }

                if (state.memories.isEmpty() && !state.isLoading) {
                    item(key = "mem_empty") {
                        MaxCard {
                            Text(
                                text = "No memories stored in ${state.selectedProfileId} yet.",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap + to save context strictly inside this namespace. Nothing crosses into other personalities unless explicitly placed in Shared Global.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(state.memories, key = { it.id }) { mem ->
                        MemoryEntryCard(
                            memory = mem,
                            onToggleActive = { viewModel.toggleMemoryActive(mem.id, it) },
                            onEdit = {
                                editingMemory = mem
                                showAddDialog = true
                            },
                            onViewHistory = { viewModel.loadRevisions(mem) },
                            onDelete = { viewModel.deleteMemory(mem.id) },
                            onOpenSourceNote = onOpenNote,
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddOrEditMemoryDialog(
            profileId = state.selectedProfileId,
            categoryOptions = categoryChips.filter { it != "ALL" },
            existing = editingMemory,
            onSave = { cat, title, content, importance, encrypt ->
                viewModel.saveMemory(
                    existingId = editingMemory?.id,
                    category = cat,
                    title = title,
                    content = content,
                    importance = importance,
                    encrypt = encrypt,
                )
                showAddDialog = false
                editingMemory = null
            },
            onDismiss = {
                showAddDialog = false
                editingMemory = null
            },
        )
    }

    if (showNewProfileDialog) {
        CreateCustomProfileDialog(
            onCreate = { name, tagline, tone, instruction, cats ->
                viewModel.createCustomProfile(name, tagline, tone, instruction, cats)
                showNewProfileDialog = false
            },
            onDismiss = { showNewProfileDialog = false },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear ${state.selectedProfileId} memory?") },
            text = {
                Text("This permanently deletes all ${state.totalCount} memories and preferences stored in ${state.selectedProfileId}. Other personalities will remain untouched.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearSelectedProfileMemory()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("memory_clear_confirm_button"),
                ) { Text("Delete all") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (state.showRevisionsDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissRevisions,
            title = { Text("Revision history · ${state.revisionsForTitle}") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.revisions.isEmpty()) {
                        Text("No prior revisions recorded yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        state.revisions.forEach { rev ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "v${rev.version} · ${TimeFormatters.formatDateTime(rev.changedAtMs)}",
                                        style = MaxMonoLabel,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (rev.previousTitle.isNotBlank()) {
                                        Text(rev.previousTitle, style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text(rev.previousContent, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissRevisions) { Text("Close") }
            },
        )
    }
}

@Composable
private fun MemoryEntryCard(
    memory: DecryptedMemory,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onViewHistory: () -> Unit,
    onDelete: () -> Unit,
    onOpenSourceNote: (String) -> Unit,
) {
    MaxCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "${memory.category} · v${memory.version}",
                    style = MaxMonoLabel,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (memory.isEncrypted) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Encrypted locally",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Switch(
                checked = memory.isActive,
                onCheckedChange = onToggleActive,
            )
        }
        if (memory.title.isNotBlank()) {
            Text(memory.title, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(2.dp))
        }
        Text(
            text = memory.content,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (memory.sourceType == "VAULT_NOTE" && !memory.sourceRefId.isNullOrBlank()) {
                AssistChip(
                    onClick = { onOpenSourceNote(memory.sourceRefId) },
                    leadingIcon = { Icon(Icons.Rounded.Description, null, modifier = Modifier.size(14.dp)) },
                    label = { Text("Source note") },
                )
            } else {
                Text(
                    text = "Source: ${memory.sourceType} · Imp ${memory.importance}/5",
                    style = MaxMonoLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row {
                IconButton(onClick = onViewHistory) {
                    Icon(Icons.Rounded.History, contentDescription = "View revision history", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit memory", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun AddOrEditMemoryDialog(
    profileId: String,
    categoryOptions: List<String>,
    existing: DecryptedMemory?,
    onSave: (category: String, title: String, content: String, importance: Int, encrypt: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val isShared = profileId == PersonalityRegistry.PROFILE_SHARED_GLOBAL
    var category by remember(existing, profileId) {
        mutableStateOf(existing?.category ?: categoryOptions.firstOrNull() ?: "CONTEXT")
    }
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var content by remember(existing) { mutableStateOf(existing?.content.orEmpty()) }
    var importance by remember(existing) { mutableIntStateOf(existing?.importance ?: 3) }
    var encrypt by remember(existing, category) {
        mutableStateOf(existing?.isEncrypted ?: (!isShared && PersonalityRegistry.isSensitiveCategory(category)))
    }
    val forceEncrypted = !isShared && PersonalityRegistry.isSensitiveCategory(category)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add to $profileId" else "Edit memory (creates v${existing.version + 1})") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categoryOptions.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (!isShared && PersonalityRegistry.isSensitiveCategory(cat)) encrypt = true
                            },
                            label = { Text(cat) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Memory content") },
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("memory_dialog_content_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Priority:", style = MaterialTheme.typography.labelSmall)
                    (1..5).forEach { lvl ->
                        FilterChip(
                            selected = importance == lvl,
                            onClick = { importance = lvl },
                            label = { Text("$lvl") },
                        )
                    }
                }
                if (!isShared) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Encrypt locally", style = MaterialTheme.typography.bodyMedium)
                            if (forceEncrypted) {
                                Text(
                                    "Required for sensitive category.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                        Switch(
                            checked = encrypt || forceEncrypted,
                            enabled = !forceEncrypted,
                            onCheckedChange = { encrypt = it },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(category, title, content, importance, encrypt || forceEncrypted) },
                enabled = content.isNotBlank(),
                modifier = Modifier.testTag("memory_dialog_save_button"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun CreateCustomProfileDialog(
    onCreate: (name: String, tagline: String, tone: String, systemInstruction: String, categoriesCsv: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var tone by remember { mutableStateOf("Clear, focused, supportive") }
    var instruction by remember { mutableStateOf("") }
    var categories by remember { mutableStateOf("PREFERENCE,GOAL,PROJECT,CONTEXT") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create custom personality") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Creates a brand-new isolated memory namespace without changing existing profiles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile name (e.g., Fitness, Researcher)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_profile_name_input"),
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Short description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tone,
                    onValueChange = { tone = it },
                    label = { Text("Tone & style") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = instruction,
                    onValueChange = { instruction = it },
                    label = { Text("System instructions") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = categories,
                    onValueChange = { categories = it },
                    label = { Text("Categories (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, tagline, tone, instruction, categories) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("custom_profile_create_button"),
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
