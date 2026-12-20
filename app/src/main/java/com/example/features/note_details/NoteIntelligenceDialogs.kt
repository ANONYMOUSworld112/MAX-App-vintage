package com.example.features.note_details

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.datastore.WorkspaceMode
import com.example.core.design.MaxCard
import com.example.data.repository.ExtractedClientBrief
import com.example.data.repository.StudyPackageResult
import com.example.ui.theme.MaxMonoLabel

@Composable
fun NoteSendToHubCard(
    onGenerateStudyPackage: () -> Unit,
    onExtractClientBrief: () -> Unit,
    onSaveToMemory: () -> Unit,
    onAddToProject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MaxCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "SEND TO MAX 2.0",
                style = MaxMonoLabel,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Turn this recording into linked study, client, memory, or project records. Nothing saves until you approve.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AssistChip(
                onClick = onGenerateStudyPackage,
                leadingIcon = { Icon(Icons.Rounded.School, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Study package") },
                modifier = Modifier.testTag("note_to_study_chip"),
            )
            AssistChip(
                onClick = onExtractClientBrief,
                leadingIcon = { Icon(Icons.Rounded.WorkOutline, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Client brief") },
                modifier = Modifier.testTag("note_to_client_chip"),
            )
            AssistChip(
                onClick = onSaveToMemory,
                leadingIcon = { Icon(Icons.Rounded.Psychology, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Save memory") },
                modifier = Modifier.testTag("note_to_memory_chip"),
            )
            AssistChip(
                onClick = onAddToProject,
                leadingIcon = { Icon(Icons.Rounded.FolderSpecial, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Add project") },
                modifier = Modifier.testTag("note_to_project_chip"),
            )
        }
    }
}

@Composable
fun NoteStudyReviewDialog(
    isLoading: Boolean,
    error: String?,
    studyPackage: StudyPackageResult?,
    onSave: (StudyPackageResult) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Study package from note") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    isLoading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text("Generating flashcards and summary from this voice note…")
                        }
                    }
                    error != null -> {
                        Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    studyPackage != null -> {
                        Text("${studyPackage.subject}: ${studyPackage.topic}", style = MaterialTheme.typography.titleSmall)
                        Text(studyPackage.summary, style = MaterialTheme.typography.bodySmall)
                        if (studyPackage.keyConcepts.isNotEmpty()) {
                            Text("KEY CONCEPTS", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                            studyPackage.keyConcepts.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        }
                        if (studyPackage.flashcards.isNotEmpty()) {
                            Text("FLASHCARDS (${studyPackage.flashcards.size})", style = MaxMonoLabel, color = MaterialTheme.colorScheme.primary)
                            studyPackage.flashcards.take(5).forEach { fc ->
                                Text("Q: ${fc.question}\nA: ${fc.answer}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isLoading && studyPackage != null) {
                Button(
                    onClick = { onSave(studyPackage) },
                    modifier = Modifier.testTag("note_study_save_button"),
                ) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save to Revision Queue")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun NoteClientReviewDialog(
    isLoading: Boolean,
    error: String?,
    clientBrief: ExtractedClientBrief?,
    onApprove: (ExtractedClientBrief) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Review client brief") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    isLoading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text("Extracting factual client brief for your review…")
                        }
                    }
                    error != null -> {
                        Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    clientBrief != null -> {
                        Text(clientBrief.clientName, style = MaterialTheme.typography.titleSmall)
                        Text("Requirement: ${clientBrief.requirement}", style = MaterialTheme.typography.bodySmall)
                        Text("Budget: ${clientBrief.budgetNote} · Deadline: ${clientBrief.deadlineText}", style = MaterialTheme.typography.bodySmall)
                        if (clientBrief.concerns.isNotBlank()) {
                            Text("Concerns: ${clientBrief.concerns}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Next action: ${clientBrief.nextAction}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Linked back to this voice note. Nothing is saved until you approve.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!isLoading && clientBrief != null) {
                Button(
                    onClick = { onApprove(clientBrief) },
                    modifier = Modifier.testTag("note_client_approve_button"),
                ) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Approve & Save Client")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun NoteSaveMemoryDialog(
    initialText: String,
    defaultWorkspace: WorkspaceMode,
    onSave: (workspace: String, category: String, text: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    var selectedScope by remember(defaultWorkspace) { mutableStateOf(defaultWorkspace.name) }
    var selectedCategory by remember { mutableStateOf("CONTEXT") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save to Personal Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("PERSONAL", "STUDENT", "FOUNDER", "DEVELOPER", "SHARED_GLOBAL").forEach { sc ->
                        FilterChip(
                            selected = selectedScope == sc,
                            onClick = {
                                selectedScope = sc
                                if (sc == "SHARED_GLOBAL" && selectedCategory !in listOf("PREFERRED_LANGUAGE", "RESPONSE_STYLE", "ACCESSIBILITY", "INTERACTION_PREF")) {
                                    selectedCategory = "INTERACTION_PREF"
                                }
                            },
                            label = { Text(if (sc == "SHARED_GLOBAL") "SHARED" else sc) },
                        )
                    }
                }
                val categoryOptions = if (selectedScope == "SHARED_GLOBAL") {
                    listOf("PREFERRED_LANGUAGE", "RESPONSE_STYLE", "ACCESSIBILITY", "INTERACTION_PREF")
                } else {
                    listOf("GOAL", "PREFERENCE", "COMMITMENT", "CONTEXT")
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categoryOptions.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                        )
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Approved memory") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedScope, selectedCategory, text) },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("note_memory_save_button"),
            ) { Text("Save memory") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun NoteAddProjectDialog(
    initialName: String,
    initialObjective: String,
    defaultWorkspace: WorkspaceMode,
    onSave: (workspace: WorkspaceMode, name: String, objective: String, blockers: String, decisions: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var objective by remember(initialObjective) { mutableStateOf(initialObjective) }
    var blockers by remember { mutableStateOf("") }
    var decisions by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add project from note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = objective,
                    onValueChange = { objective = it },
                    label = { Text("Objective") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = blockers,
                    onValueChange = { blockers = it },
                    label = { Text("Blockers (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = decisions,
                    onValueChange = { decisions = it },
                    label = { Text("Key decisions (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(defaultWorkspace, name, objective, blockers, decisions) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("note_project_save_button"),
            ) { Text("Save project") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
