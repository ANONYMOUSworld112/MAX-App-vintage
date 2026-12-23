package com.example.features.assistant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.database.entities.StudyItemEntity
import com.example.core.datastore.ReplyLanguage
import com.example.core.datastore.WorkspaceMode
import com.example.domain.models.VaultNote
import com.example.ui.theme.MaxMonoLabel
import com.example.ui.theme.MaxThemeDefaults

@Composable
fun AssistantScreen(
    viewModel: AssistantViewModel,
    hubViewModel: MaxHubViewModel,
    activeWorkspace: WorkspaceMode,
    activeProfileId: String,
    memoryPaused: Boolean,
    replyLanguage: ReplyLanguage,
    availableNotes: List<VaultNote>,
    studyStreakCount: Int,
    studyReviewsToday: Int,
    onSelectProfile: (String) -> Unit = {},
    onOpenMemoryManager: () -> Unit = {},
    onOpenStudyDeck: (List<StudyItemEntity>) -> Unit,
    onRecordStudyReviewWithStreak: (String, String) -> Unit,
    onSetMemoryPaused: (Boolean) -> Unit,
    onResearchSavedToVault: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    initialModeIndex: Int = 0,
    modifier: Modifier = Modifier,
) {
    var modeIndex by remember(initialModeIndex) { mutableIntStateOf(initialModeIndex) } // 0=Chat, 1=Voice, 2=Research, 3=Hub
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val savedThreads by viewModel.savedThreads.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val researchState by viewModel.researchState.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val lastUndoDescription by viewModel.lastUndoDescription.collectAsStateWithLifecycle()

    LaunchedEffect(activeProfileId) {
        viewModel.switchProfile(activeProfileId)
    }

    val activeProfileName = remember(profiles, activeProfileId) {
        profiles.firstOrNull { it.id == activeProfileId }?.displayName ?: "MAX ${activeWorkspace.label}"
    }
    val cs = MaterialTheme.colorScheme
    val sem = MaxThemeDefaults.semanticColors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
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
                    .padding(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Ask MAX",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 40.sp,
                            lineHeight = 41.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-1.2).sp,
                        ),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        var profileMenuExpanded by remember { mutableStateOf(false) }
                        Box {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = cs.background,
                                border = BorderStroke(1.dp, cs.primary),
                                onClick = { profileMenuExpanded = true },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("assistant_personality_pill"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(cs.primary, androidx.compose.foundation.shape.CircleShape),
                                    )
                                    Text(
                                        text = activeProfileName.removePrefix("MAX ").trim(),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                    )
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Switch personality",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            androidx.compose.material3.DropdownMenu(
                                expanded = profileMenuExpanded,
                                onDismissRequest = { profileMenuExpanded = false },
                                containerColor = cs.surfaceContainer,
                            ) {
                                val menuItems = if (profiles.isNotEmpty()) {
                                    profiles.map { it.id to it.displayName.removePrefix("MAX ").trim() }
                                } else {
                                    WorkspaceMode.entries.map { it.name to it.label }
                                }
                                menuItems.forEach { (id, label) ->
                                    val selected = activeProfileId.equals(id, ignoreCase = true)
                                    val dotColor = com.example.ui.theme.MaxColorPalette
                                        .forProfile(id)
                                        .dark.primary
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .background(dotColor, androidx.compose.foundation.shape.CircleShape),
                                                )
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                    ),
                                                    color = if (selected) cs.primary else cs.onSurface,
                                                )
                                            }
                                        },
                                        onClick = {
                                            profileMenuExpanded = false
                                            onSelectProfile(id)
                                            viewModel.switchProfile(id)
                                        },
                                        modifier = Modifier.testTag("assistant_profile_${id.lowercase()}"),
                                    )
                                }
                                androidx.compose.material3.HorizontalDivider(color = sem.border)
                                androidx.compose.material3.DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Psychology,
                                                contentDescription = null,
                                                tint = cs.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "Manage isolated memories",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant,
                                            )
                                        }
                                    },
                                    onClick = {
                                        profileMenuExpanded = false
                                        onOpenMemoryManager()
                                    },
                                    modifier = Modifier.testTag("assistant_open_memory_manager"),
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "${activeProfileName.uppercase()} · ISOLATED MEMORY",
                    style = MaxMonoLabel,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // Crisp rectangular mode tabs: Chat, Voice, Research, Hub
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val modes = listOf("Chat", "Voice", "Research", "Hub")
                    modes.forEachIndexed { idx, label ->
                        val selected = modeIndex == idx
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) cs.onSurface else cs.background,
                            border = BorderStroke(
                                width = 1.dp,
                                color = cs.onSurface,
                            ),
                            onClick = { modeIndex = idx },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("assistant_mode_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = if (selected) cs.background else cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (modeIndex) {
                    0 -> ChatTab(
                        state = chatState,
                        savedThreads = savedThreads,
                        activeWorkspace = activeWorkspace,
                        activeProfileId = activeProfileId,
                        memoryPaused = memoryPaused,
                        replyLanguage = replyLanguage,
                        availableNotes = availableNotes,
                        onSelectModel = viewModel::selectModel,
                        onSelectRole = viewModel::selectRole,
                        onToggleSearch = viewModel::toggleWebSearch,
                        onToggleMemories = viewModel::toggleIncludeMemories,
                        onToggleAppControl = viewModel::toggleAppControl,
                        onAttachNote = viewModel::attachNote,
                        onLoadThread = viewModel::loadThread,
                        onDeleteThread = viewModel::deleteThread,
                        onPinReplyToMemory = viewModel::pinReplyToMemory,
                        onSaveReplyToVault = { turn ->
                            viewModel.saveReplyToVault(turn, onResearchSavedToVault)
                        },
                        onSendMessage = { text ->
                            viewModel.sendChatMessage(
                                rawText = text,
                                activeWorkspace = activeWorkspace,
                                memoryPaused = memoryPaused,
                                replyLanguage = replyLanguage,
                            )
                        },
                        onClearChat = viewModel::clearChat,
                        onOpenResearch = { modeIndex = 2 },
                        lastUndoDescription = lastUndoDescription,
                        onUndoLastCommand = viewModel::undoLastCommand,
                        onConfirmPendingCommand = viewModel::confirmPendingCommand,
                        onDismissPendingCommand = viewModel::dismissPendingCommand,
                    )
                    1 -> VoiceLiveTab(
                        state = voiceState,
                        onStartVoice = { viewModel.startVoiceConversation(replyLanguage, memoryPaused) },
                        onStopVoice = { viewModel.stopVoiceConversation(replyLanguage) },
                        onSendText = viewModel::sendLiveTextMessage,
                        onOpenSavedNote = onOpenNote,
                    )
                    2 -> ResearchTab(
                        state = researchState,
                        onTopicChange = viewModel::updateResearchTopic,
                        onStartResearch = { viewModel.startDeepResearch(replyLanguage = replyLanguage) },
                        onCancelResearch = viewModel::cancelDeepResearch,
                        onSaveToVault = { viewModel.saveResearchToVault(onResearchSavedToVault) },
                    )
                    else -> MaxHubTab(
                        hubViewModel = hubViewModel,
                        activeWorkspace = activeWorkspace,
                        memoryPaused = memoryPaused,
                        replyLanguage = replyLanguage,
                        studyStreakCount = studyStreakCount,
                        studyReviewsToday = studyReviewsToday,
                        onOpenStudyDeck = onOpenStudyDeck,
                        onRecordStudyReviewWithStreak = onRecordStudyReviewWithStreak,
                        onSetMemoryPaused = onSetMemoryPaused,
                        onOpenNote = onOpenNote,
                        onOpenMemoryManager = onOpenMemoryManager,
                    )
                }
            }
        }
    }
}
