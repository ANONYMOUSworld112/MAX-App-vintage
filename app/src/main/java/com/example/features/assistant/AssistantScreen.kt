package com.example.features.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.size
import com.example.core.database.entities.StudyItemEntity
import com.example.core.datastore.ReplyLanguage
import com.example.core.datastore.WorkspaceMode
import com.example.domain.models.VaultNote
import com.example.ui.theme.MaxMonoLabel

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

    LaunchedEffect(activeProfileId) {
        viewModel.switchProfile(activeProfileId)
    }

    val activeProfileName = remember(profiles, activeProfileId) {
        profiles.firstOrNull { it.id == activeProfileId }?.displayName ?: "MAX ${activeWorkspace.label}"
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
                .widthIn(max = 760.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeProfileName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "ISOLATED MEMORY NAMESPACE",
                            style = MaxMonoLabel,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    AssistChip(
                        onClick = onOpenMemoryManager,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text("Memory") },
                        modifier = Modifier.testTag("assistant_open_memory_manager"),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    profiles.forEach { profile ->
                        FilterChip(
                            selected = activeProfileId == profile.id,
                            onClick = {
                                onSelectProfile(profile.id)
                                viewModel.switchProfile(profile.id)
                            },
                            label = { Text(profile.displayName.removePrefix("MAX ").trim()) },
                            modifier = Modifier.testTag("assistant_profile_${profile.id.lowercase()}"),
                        )
                    }
                }
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    val modes = listOf("Chat", "Voice", "Research", "Hub")
                    modes.forEachIndexed { idx, label ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                            selected = modeIndex == idx,
                            onClick = { modeIndex = idx },
                            modifier = Modifier.testTag("assistant_mode_$idx"),
                        ) {
                            Text(label, maxLines = 1)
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
