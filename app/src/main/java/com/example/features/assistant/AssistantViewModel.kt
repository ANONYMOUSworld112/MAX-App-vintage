package com.example.features.assistant

import android.annotation.SuppressLint
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.database.dao.ChatDao
import com.example.core.database.entities.ChatMessageEntity
import com.example.core.database.entities.ChatThreadEntity
import com.example.core.database.entities.PersonalityProfileEntity
import com.example.core.datastore.ReplyLanguage
import com.example.core.datastore.WorkspaceMode
import com.example.core.memory.MaxMemoryEngine
import com.example.core.memory.SaveMemoryResult
import com.example.domain.personality.PersonalityRegistry
import com.example.data.repository.AssistantChatTurn
import com.example.data.repository.AssistantModel
import com.example.data.repository.AssistantRole
import com.example.data.repository.ExecutedCommandResult
import com.example.data.repository.GroundingCitation
import com.example.data.repository.MaxAppCommandEngine
import com.example.data.repository.MaxAssistantRepository
import com.example.data.repository.MaxIntelligenceRepository
import com.example.data.repository.NoteRepository
import com.example.data.repository.PendingCommandConfirmation
import com.example.data.repository.ResearchEvent
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ChatUiState(
    val activeThreadId: String? = null,
    val activeThreadTitle: String = "",
    val messages: List<AssistantChatTurn> = emptyList(),
    val selectedModel: AssistantModel = AssistantModel.GEMINI_HELIUM,
    val selectedRole: AssistantRole = AssistantRole.COACH,
    val webSearchEnabled: Boolean = false,
    val includeMemories: Boolean = false,
    val appControlEnabled: Boolean = true,
    val attachedNoteId: String? = null,
    val attachedNoteTitle: String? = null,
    val isStreaming: Boolean = false,
    val streamingText: String = "",
    val streamingCitations: List<GroundingCitation> = emptyList(),
    val streamingQueries: List<String> = emptyList(),
    val streamingModelLabel: String = "",
    val statusNotice: String? = null,
    val error: String? = null,
)

data class VoiceTranscriptLine(
    val id: Long,
    val speaker: String, // "You" or "MAX"
    val text: String,
)

enum class VoiceSessionStatus { IDLE, CONNECTING, ACTIVE, ERROR }

data class VoiceUiState(
    val status: VoiceSessionStatus = VoiceSessionStatus.IDLE,
    val transcripts: List<VoiceTranscriptLine> = emptyList(),
    val statusMessage: String = "Tap Start to speak with MAX live (gemini-4-live).",
    val isSavingSummary: Boolean = false,
    val lastSavedNoteId: String? = null,
    val lastSavedTitle: String? = null,
    val lastSavedSummary: String? = null,
    val error: String? = null,
)

data class ResearchUiState(
    val topic: String = "",
    val isRunning: Boolean = false,
    val stepIndex: Int = 0,
    val totalSteps: Int = 5,
    val phaseLabel: String = "",
    val phaseDetail: String = "",
    val subQuestions: List<String> = emptyList(),
    val reportMarkdown: String = "",
    val citations: List<GroundingCitation> = emptyList(),
    val searchQueries: List<String> = emptyList(),
    val savedNoteId: String? = null,
    val error: String? = null,
)

@OptIn(PublicPreviewAPI::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AssistantViewModel(
    private val assistantRepo: MaxAssistantRepository,
    private val noteRepo: NoteRepository,
    private val intelRepo: MaxIntelligenceRepository,
    private val chatDao: ChatDao,
    private val memoryEngine: MaxMemoryEngine? = null,
    private val appCommandEngine: MaxAppCommandEngine? = null,
) : ViewModel() {

    private val _activeProfileId = MutableStateFlow(PersonalityRegistry.PROFILE_PERSONAL)
    val activeProfileId: StateFlow<String> = _activeProfileId.asStateFlow()

    val profiles: StateFlow<List<PersonalityProfileEntity>> =
        memoryEngine?.observeProfiles()
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PersonalityRegistry.builtInProfiles())
            ?: MutableStateFlow(PersonalityRegistry.builtInProfiles()).asStateFlow()

    // Strictly isolate saved conversation threads per active personality profile.
    val savedThreads: StateFlow<List<ChatThreadEntity>> = _activeProfileId
        .flatMapLatest { profileId -> chatDao.observeThreadsForProfile(profileId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            memoryEngine?.ensureBuiltInProfiles()
        }
    }

    private val _chatState = MutableStateFlow(ChatUiState())
    val chatState: StateFlow<ChatUiState> = _chatState.asStateFlow()

    private val _voiceState = MutableStateFlow(VoiceUiState())
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _researchState = MutableStateFlow(ResearchUiState())
    val researchState: StateFlow<ResearchUiState> = _researchState.asStateFlow()

    val lastUndoDescription: StateFlow<String?> =
        appCommandEngine?.lastUndoDescription ?: MutableStateFlow<String?>(null).asStateFlow()

    private var chatJob: Job? = null
    private var researchJob: Job? = null
    private var voiceJob: Job? = null
    private var liveSession: LiveSession? = null
    private var nextLineId = 1L

    fun switchProfile(profileId: String) {
        val norm = MaxMemoryEngine.normalizeProfileId(profileId)
        if (_activeProfileId.value == norm) return
        _activeProfileId.value = norm
        // Immediately isolate conversation context so prior profile messages never leak.
        chatJob?.cancel()
        _chatState.update {
            it.copy(
                activeThreadId = null,
                activeThreadTitle = "",
                messages = emptyList(),
                isStreaming = false,
                streamingText = "",
                streamingCitations = emptyList(),
                streamingQueries = emptyList(),
                statusNotice = "Switched to $norm isolated context.",
                error = null,
            )
        }
    }

    fun selectModel(model: AssistantModel) {
        _chatState.update { it.copy(selectedModel = model, error = null) }
    }

    fun selectRole(role: AssistantRole) {
        _chatState.update { it.copy(selectedRole = role, error = null) }
    }

    fun toggleWebSearch(enabled: Boolean) {
        _chatState.update {
            it.copy(
                webSearchEnabled = enabled,
                selectedModel = if (enabled) AssistantModel.GEMINI_HELIUM else it.selectedModel,
                error = null,
            )
        }
    }

    fun toggleIncludeMemories(enabled: Boolean) {
        _chatState.update { it.copy(includeMemories = enabled, error = null) }
    }

    fun toggleAppControl(enabled: Boolean) {
        _chatState.update { it.copy(appControlEnabled = enabled, error = null) }
    }

    fun attachNote(noteId: String?, noteTitle: String?) {
        _chatState.update { it.copy(attachedNoteId = noteId, attachedNoteTitle = noteTitle, error = null) }
    }

    fun clearChatNotice() {
        _chatState.update { it.copy(statusNotice = null) }
    }

    fun undoLastCommand() {
        val engine = appCommandEngine ?: return
        viewModelScope.launch {
            engine.undoLastTurn()
                .onSuccess { msg -> _chatState.update { it.copy(statusNotice = msg, error = null) } }
                .onFailure { err -> _chatState.update { it.copy(statusNotice = err.message ?: "Nothing to undo.") } }
        }
    }

    fun confirmPendingCommand(turnIndex: Int, item: PendingCommandConfirmation) {
        val engine = appCommandEngine ?: return
        viewModelScope.launch {
            val results = engine.confirmPendingCommands(listOf(item), _activeProfileId.value)
            _chatState.update { state ->
                val updated = state.messages.toMutableList()
                if (turnIndex in updated.indices) {
                    val turn = updated[turnIndex]
                    updated[turnIndex] = turn.copy(
                        executedCommands = turn.executedCommands + results,
                        pendingConfirmations = turn.pendingConfirmations.filterNot { it.id == item.id },
                    )
                }
                state.copy(
                    messages = updated,
                    statusNotice = results.firstOrNull()?.summary,
                )
            }
        }
    }

    fun dismissPendingCommand(turnIndex: Int, item: PendingCommandConfirmation) {
        _chatState.update { state ->
            val updated = state.messages.toMutableList()
            if (turnIndex in updated.indices) {
                val turn = updated[turnIndex]
                updated[turnIndex] = turn.copy(
                    pendingConfirmations = turn.pendingConfirmations.filterNot { it.id == item.id },
                )
            }
            state.copy(messages = updated, statusNotice = "Cancelled: ${item.label}")
        }
    }

    fun clearChat() {
        chatJob?.cancel()
        _chatState.update {
            it.copy(
                activeThreadId = null,
                activeThreadTitle = "",
                messages = emptyList(),
                isStreaming = false,
                streamingText = "",
                streamingCitations = emptyList(),
                streamingQueries = emptyList(),
                statusNotice = null,
                error = null,
            )
        }
    }

    fun loadThread(threadId: String) {
        chatJob?.cancel()
        viewModelScope.launch {
            val thread = chatDao.getThreadById(threadId) ?: return@launch
            val rows = chatDao.getMessagesForThread(threadId)
            val model = AssistantModel.entries.firstOrNull { it.modelId == thread.modelId } ?: AssistantModel.GEMINI_HELIUM
            val role = runCatching { AssistantRole.valueOf(thread.roleName) }.getOrDefault(AssistantRole.COACH)
            _chatState.update {
                it.copy(
                    activeThreadId = thread.id,
                    activeThreadTitle = thread.title,
                    selectedModel = model,
                    selectedRole = role,
                    messages = rows.map { row ->
                        AssistantChatTurn(
                            role = row.role,
                            text = row.text,
                            citations = deserializeCitations(row.citationsJson),
                            searchQueries = deserializeStringList(row.searchQueriesJson),
                            modelLabel = row.modelLabel,
                        )
                    },
                    isStreaming = false,
                    streamingText = "",
                    streamingCitations = emptyList(),
                    streamingQueries = emptyList(),
                    statusNotice = null,
                    error = null,
                )
            }
        }
    }

    fun deleteThread(threadId: String) {
        viewModelScope.launch {
            chatDao.deleteThreadById(threadId)
            if (_chatState.value.activeThreadId == threadId) {
                clearChat()
            }
        }
    }

    fun pinReplyToMemory(workspace: String, category: String, text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val targetProfile = if (workspace.equals("ALL", ignoreCase = true) || workspace.equals("SHARED_GLOBAL", ignoreCase = true)) {
            PersonalityRegistry.PROFILE_SHARED_GLOBAL
        } else {
            MaxMemoryEngine.normalizeProfileId(workspace)
        }
        viewModelScope.launch {
            if (memoryEngine != null) {
                when (val res = memoryEngine.saveMemory(
                    profileId = targetProfile,
                    category = category,
                    content = clean,
                    sourceType = "CHAT",
                    sourceRefId = _chatState.value.attachedNoteId,
                )) {
                    is SaveMemoryResult.Saved -> _chatState.update {
                        it.copy(statusNotice = "Pinned answer to $targetProfile isolated memory.")
                    }
                    is SaveMemoryResult.DuplicateDetected -> _chatState.update {
                        it.copy(statusNotice = "Similar memory already exists in $targetProfile.")
                    }
                    is SaveMemoryResult.Rejected -> _chatState.update {
                        it.copy(statusNotice = res.reason)
                    }
                }
            } else {
                intelRepo.saveMemory(
                    workspace = targetProfile,
                    category = category,
                    contentText = clean,
                    sourceNoteId = _chatState.value.attachedNoteId,
                )
                _chatState.update { it.copy(statusNotice = "Pinned answer to $targetProfile memory.") }
            }
        }
    }

    fun saveReplyToVault(turn: AssistantChatTurn, onSaved: (String) -> Unit) {
        val text = turn.text.trim()
        if (text.isBlank()) return
        viewModelScope.launch {
            val threadTitle = _chatState.value.activeThreadTitle.ifBlank { "AI Chat Note" }
            val firstLine = text.lineSequence().map { it.trim() }.firstOrNull { it.isNotBlank() && !it.startsWith("#") }.orEmpty()
            val sourcesBlock = if (turn.citations.isNotEmpty()) {
                "\n\nSources:\n" + turn.citations.mapIndexed { i, c -> "[${i + 1}] ${c.title} — ${c.uri}" }.joinToString("\n")
            } else ""
            val id = noteRepo.saveResearchNote(
                title = "Chat: ${threadTitle.take(40)}",
                tldr = firstLine.take(180),
                bodyText = text + sourcesBlock,
                tags = listOf("ai-chat"),
            )
            _chatState.update { it.copy(statusNotice = "Saved reply to Idea Vault.") }
            onSaved(id)
        }
    }

    fun sendChatMessage(
        rawText: String,
        activeWorkspace: WorkspaceMode = WorkspaceMode.PERSONAL,
        memoryPaused: Boolean = false,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ) {
        val prompt = rawText.trim()
        if (prompt.isBlank() || _chatState.value.isStreaming) return

        val snapshot = _chatState.value
        val priorHistory = snapshot.messages
        val userTurn = AssistantChatTurn(role = "user", text = prompt)

        _chatState.update {
            it.copy(
                messages = it.messages + userTurn,
                isStreaming = true,
                streamingText = "",
                streamingCitations = emptyList(),
                streamingQueries = emptyList(),
                streamingModelLabel = if (snapshot.webSearchEnabled) "Helium + Search" else snapshot.selectedModel.label,
                error = null,
            )
        }

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            val now = System.currentTimeMillis()
            val threadId = snapshot.activeThreadId ?: UUID.randomUUID().toString()
            val threadTitle = snapshot.activeThreadTitle.ifBlank { prompt.take(48) }
            val activeModel = if (snapshot.webSearchEnabled) AssistantModel.GEMINI_HELIUM else snapshot.selectedModel

            val activeProfile = _activeProfileId.value
            if (snapshot.activeThreadId == null) {
                chatDao.upsertThread(
                    ChatThreadEntity(
                        id = threadId,
                        title = threadTitle,
                        modelId = activeModel.modelId,
                        roleName = snapshot.selectedRole.name,
                        profileId = activeProfile,
                        createdAtMs = now,
                        updatedAtMs = now,
                    )
                )
                _chatState.update { it.copy(activeThreadId = threadId, activeThreadTitle = threadTitle) }
            } else {
                chatDao.touchThread(threadId, activeModel.modelId, snapshot.selectedRole.name, now)
            }
            chatDao.insertMessage(
                ChatMessageEntity(
                    id = UUID.randomUUID().toString(),
                    threadId = threadId,
                    role = "user",
                    text = prompt,
                    createdAtMs = now,
                )
            )

            try {
                val profileEntity = memoryEngine?.getProfile(activeProfile)
                val contextPrefix = buildContextPrefix(snapshot, activeProfile, activeWorkspace, memoryPaused, prompt)
                var finalModelText = ""
                var finalCitations: List<GroundingCitation> = emptyList()
                var finalQueries: List<String> = emptyList()
                var usedLabel = snapshot.selectedModel.label
                var finalExecutedCommands: List<ExecutedCommandResult> = emptyList()
                var finalPendingConfirmations: List<PendingCommandConfirmation> = emptyList()

                if (snapshot.appControlEnabled && !snapshot.webSearchEnabled && appCommandEngine != null) {
                    _chatState.update {
                        it.copy(streamingModelLabel = "App Control")
                    }
                    val cmdOutcome = appCommandEngine.runCommandTurn(
                        history = priorHistory,
                        userMessage = prompt,
                        activeProfileId = activeProfile,
                        replyLanguage = replyLanguage,
                    ).getOrThrow()
                    finalModelText = cmdOutcome.reply
                    usedLabel = cmdOutcome.modelLabel
                    finalExecutedCommands = cmdOutcome.executedCommands
                    finalPendingConfirmations = cmdOutcome.pendingConfirmations
                } else {
                    assistantRepo.streamChatTurn(
                        history = priorHistory,
                        userMessage = prompt,
                        selectedModel = snapshot.selectedModel,
                        role = snapshot.selectedRole,
                        useGoogleSearch = snapshot.webSearchEnabled,
                        replyLanguage = replyLanguage,
                        contextPrefix = contextPrefix,
                        personalitySystemInstruction = profileEntity?.systemInstruction.orEmpty(),
                    ).collect { update ->
                        finalModelText = update.accumulatedText
                        finalCitations = update.citations
                        finalQueries = update.searchQueries
                        usedLabel = update.usedModelLabel
                        _chatState.update {
                            it.copy(
                                streamingText = update.accumulatedText,
                                streamingCitations = update.citations,
                                streamingQueries = update.searchQueries,
                                streamingModelLabel = update.usedModelLabel,
                            )
                        }
                    }
                }

                val finishedMs = System.currentTimeMillis()
                chatDao.insertMessage(
                    ChatMessageEntity(
                        id = UUID.randomUUID().toString(),
                        threadId = threadId,
                        role = "model",
                        text = finalModelText,
                        citationsJson = serializeCitations(finalCitations),
                        searchQueriesJson = JSONArray(finalQueries).toString(),
                        modelLabel = usedLabel,
                        createdAtMs = finishedMs,
                    )
                )
                chatDao.touchThread(threadId, activeModel.modelId, snapshot.selectedRole.name, finishedMs)

                _chatState.update {
                    it.copy(
                        messages = it.messages + AssistantChatTurn(
                            role = "model",
                            text = finalModelText,
                            citations = finalCitations,
                            searchQueries = finalQueries,
                            modelLabel = usedLabel,
                            executedCommands = finalExecutedCommands,
                            pendingConfirmations = finalPendingConfirmations,
                        ),
                        isStreaming = false,
                        streamingText = "",
                        streamingCitations = emptyList(),
                        streamingQueries = emptyList(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat turn failed", e)
                _chatState.update {
                    it.copy(
                        isStreaming = false,
                        streamingText = "",
                        error = e.localizedMessage ?: "Failed to get a response from Gemini.",
                    )
                }
            }
        }
    }

    // --- Real-time Voice Live API (gemini-4-live) ---

    private suspend fun buildContextPrefix(
        snapshot: ChatUiState,
        activeProfileId: String,
        activeWorkspace: WorkspaceMode,
        memoryPaused: Boolean,
        userQuery: String,
    ): String = buildString {
        if (snapshot.includeMemories && !memoryPaused) {
            if (memoryEngine != null) {
                val block = memoryEngine.buildPromptContextPrefix(
                    profileId = activeProfileId,
                    query = userQuery,
                    memoryPaused = false,
                    topK = MaxMemoryEngine.DEFAULT_TOP_K,
                )
                if (block.isNotBlank()) appendLine(block)
            } else {
                val memories = intelRepo.getActiveMemories(activeWorkspace)
                if (memories.isNotEmpty()) {
                    appendLine("Active ${activeWorkspace.label} Memories (use naturally as background context):")
                    memories.take(15).forEach { mem ->
                        appendLine("- [${mem.category}] ${mem.content}")
                    }
                }
            }
        }
        snapshot.attachedNoteId?.let { noteId ->
            val note = noteRepo.getNoteById(noteId)
            if (note != null) {
                if (isNotEmpty()) appendLine()
                appendLine("Attached Vault Note: \"${note.title}\"")
                if (note.tldr.isNotBlank()) appendLine("TL;DR: ${note.tldr}")
                val tx = note.activeTranscriptText().take(2500)
                if (tx.isNotBlank()) appendLine("Transcript excerpt:\n$tx")
            }
        }
    }.trim()

    @SuppressLint("MissingPermission")
    fun startVoiceConversation(
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
        memoryPaused: Boolean = false,
    ) {
        if (_voiceState.value.status == VoiceSessionStatus.CONNECTING ||
            _voiceState.value.status == VoiceSessionStatus.ACTIVE
        ) return

        voiceJob?.cancel()
        _voiceState.update {
            it.copy(
                status = VoiceSessionStatus.CONNECTING,
                statusMessage = "Connecting to gemini-4-live...",
                transcripts = emptyList(),
                isSavingSummary = false,
                lastSavedNoteId = null,
                lastSavedTitle = null,
                lastSavedSummary = null,
                error = null,
            )
        }

        voiceJob = viewModelScope.launch {
            try {
                val activeProfile = _activeProfileId.value
                val profileEntity = memoryEngine?.getProfile(activeProfile)
                val memPrefix = if (!memoryPaused && memoryEngine != null) {
                    memoryEngine.buildPromptContextPrefix(activeProfile, "voice conversation context", memoryPaused = false, topK = 6)
                } else ""
                val model = assistantRepo.createLiveModel(
                    role = _chatState.value.selectedRole,
                    replyLanguage = replyLanguage,
                    personalitySystemInstruction = profileEntity?.systemInstruction.orEmpty(),
                    memoryContextPrefix = memPrefix,
                )
                val session = model.connect()
                liveSession = session
                _voiceState.update {
                    it.copy(
                        status = VoiceSessionStatus.ACTIVE,
                        statusMessage = "Listening live — speak naturally anytime.",
                        error = null,
                    )
                }
                session.startAudioConversation(
                    functionCallHandler = null,
                    transcriptHandler = { inputTx, outputTx ->
                        val userLine = inputTx?.text?.trim().orEmpty()
                        val modelLine = outputTx?.text?.trim().orEmpty()
                        if (userLine.isNotEmpty()) appendVoiceLine("You", userLine)
                        if (modelLine.isNotEmpty()) appendVoiceLine("MAX", modelLine)
                    },
                    enableInterruptions = true,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice Live API session failed", e)
                closeLiveSessionQuietly()
                _voiceState.update {
                    it.copy(
                        status = VoiceSessionStatus.ERROR,
                        statusMessage = "Live session disconnected.",
                        error = e.localizedMessage ?: "Unable to connect to gemini-4-live.",
                    )
                }
            }
        }
    }

    private fun appendVoiceLine(speaker: String, text: String) {
        _voiceState.update { state ->
            val current = state.transcripts
            val updated = if (current.isNotEmpty() && current.last().speaker == speaker && text.startsWith(current.last().text)) {
                current.dropLast(1) + current.last().copy(text = text)
            } else {
                current + VoiceTranscriptLine(id = nextLineId++, speaker = speaker, text = text)
            }
            state.copy(transcripts = updated.takeLast(60))
        }
    }

    fun sendLiveTextMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isBlank()) return
        val session = liveSession ?: return
        viewModelScope.launch {
            runCatching {
                session.sendTextRealtime(text)
                appendVoiceLine("You", text)
            }.onFailure { e ->
                Log.e(TAG, "Failed to send realtime text", e)
                _voiceState.update { it.copy(error = e.localizedMessage ?: "Failed to send message.") }
            }
        }
    }

    fun stopVoiceConversation(
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
        onSavedToVault: ((String) -> Unit)? = null,
    ) {
        val capturedLines = _voiceState.value.transcripts
        val wasAlreadySaving = _voiceState.value.isSavingSummary
        voiceJob?.cancel()
        voiceJob = null
        viewModelScope.launch {
            closeLiveSessionQuietly()
            if (capturedLines.isEmpty() || wasAlreadySaving) {
                _voiceState.update {
                    it.copy(
                        status = VoiceSessionStatus.IDLE,
                        statusMessage = "Voice conversation ended.",
                        error = null,
                    )
                }
                return@launch
            }

            _voiceState.update {
                it.copy(
                    status = VoiceSessionStatus.IDLE,
                    isSavingSummary = true,
                    statusMessage = "Extracting transcript & summarizing...",
                    error = null,
                )
            }

            runCatching {
                val formattedText = capturedLines.joinToString("\n") { "${it.speaker}: ${it.text}" }
                val segments = capturedLines.mapIndexed { idx, line ->
                    val startMs = idx * 1_000L
                    val text = "${line.speaker}: ${line.text}"
                    com.example.domain.models.TranscriptSegment(
                        startMs = startMs,
                        endMs = startMs + 1_000L,
                        text = text,
                        originalText = text,
                    )
                }
                val summary = assistantRepo.summarizeVoiceTranscript(
                    transcriptText = formattedText,
                    replyLanguage = replyLanguage,
                )
                val noteId = noteRepo.saveVoiceSessionNote(
                    title = summary.title,
                    tldr = summary.tldr,
                    segments = segments,
                    keyPoints = summary.keyPoints,
                    tags = summary.tags,
                )
                _voiceState.update {
                    it.copy(
                        isSavingSummary = false,
                        lastSavedNoteId = noteId,
                        lastSavedTitle = summary.title,
                        lastSavedSummary = summary.tldr,
                        statusMessage = "Transcript & summary saved to Idea Vault.",
                    )
                }
                onSavedToVault?.invoke(noteId)
            }.onFailure { e ->
                Log.e(TAG, "Failed to save/summarize Live Voice transcript", e)
                _voiceState.update {
                    it.copy(
                        isSavingSummary = false,
                        statusMessage = "Voice conversation ended.",
                        error = "Could not save transcript summary: ${e.localizedMessage ?: "unknown error"}",
                    )
                }
            }
        }
    }

    private suspend fun closeLiveSessionQuietly() {
        val s = liveSession
        liveSession = null
        if (s != null) {
            runCatching { s.stopAudioConversation() }
            runCatching { s.close() }
        }
    }

    // --- Multi-step Deep Web Research ---

    fun updateResearchTopic(topic: String) {
        _researchState.update { it.copy(topic = topic, error = null) }
    }

    fun startDeepResearch(
        topicOverride: String? = null,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ) {
        val topic = (topicOverride ?: _researchState.value.topic).trim()
        if (topic.isBlank()) {
            _researchState.update { it.copy(error = "Enter a research topic first.") }
            return
        }
        researchJob?.cancel()
        _researchState.value = ResearchUiState(
            topic = topic,
            isRunning = true,
            stepIndex = 1,
            totalSteps = 5,
            phaseLabel = "Starting research...",
        )

        researchJob = viewModelScope.launch {
            assistantRepo.runDeepResearch(topic, replyLanguage).collect { event ->
                when (event) {
                    is ResearchEvent.Phase -> _researchState.update {
                        it.copy(
                            stepIndex = event.stepIndex,
                            totalSteps = event.totalSteps,
                            phaseLabel = event.label,
                            phaseDetail = event.detail,
                        )
                    }
                    is ResearchEvent.PlanReady -> _researchState.update {
                        it.copy(subQuestions = event.subQuestions)
                    }
                    is ResearchEvent.PartialReport -> _researchState.update {
                        it.copy(reportMarkdown = event.markdown, citations = event.citations)
                    }
                    is ResearchEvent.Completed -> _researchState.update {
                        it.copy(
                            isRunning = false,
                            stepIndex = it.totalSteps,
                            phaseLabel = "Research complete",
                            phaseDetail = "${event.citations.size} cited web sources gathered",
                            reportMarkdown = event.markdown,
                            citations = event.citations,
                            searchQueries = event.searchQueries,
                        )
                    }
                    is ResearchEvent.Error -> _researchState.update {
                        it.copy(isRunning = false, error = event.message)
                    }
                }
            }
        }
    }

    fun cancelDeepResearch() {
        researchJob?.cancel()
        _researchState.update { it.copy(isRunning = false, phaseLabel = "Cancelled") }
    }

    fun saveResearchToVault(onSaved: (String) -> Unit) {
        val state = _researchState.value
        if (state.reportMarkdown.isBlank()) return
        viewModelScope.launch {
            val sourcesBlock = if (state.citations.isNotEmpty()) {
                "\n\nSources:\n" + state.citations.mapIndexed { idx, c ->
                    "[${idx + 1}] ${c.title} — ${c.uri}"
                }.joinToString("\n")
            } else {
                ""
            }
            val firstSummary = state.reportMarkdown
                .lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                .orEmpty()
                .ifBlank { "Web-grounded research brief on ${state.topic}" }

            val id = noteRepo.saveResearchNote(
                title = "Research: ${state.topic}",
                tldr = firstSummary,
                bodyText = state.reportMarkdown + sourcesBlock,
                tags = listOf("research", "web-grounded"),
            )
            _researchState.update { it.copy(savedNoteId = id) }
            onSaved(id)
        }
    }

    override fun onCleared() {
        chatJob?.cancel()
        researchJob?.cancel()
        voiceJob?.cancel()
        val s = liveSession
        liveSession = null
        if (s != null) {
            runCatching { s.stopAudioConversation() }
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { s.close() }
            }
        }
        super.onCleared()
    }

    companion object {
        private const val TAG = "AssistantViewModel"

        private fun serializeCitations(citations: List<GroundingCitation>): String {
            return JSONArray().apply {
                citations.forEach { c ->
                    put(
                        JSONObject().apply {
                            put("title", c.title)
                            put("domain", c.domain)
                            put("uri", c.uri)
                        }
                    )
                }
            }.toString()
        }

        private fun deserializeCitations(json: String): List<GroundingCitation> {
            if (json.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val uri = o.optString("uri").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    GroundingCitation(
                        title = o.optString("title", uri),
                        domain = o.optString("domain", uri),
                        uri = uri,
                    )
                }
            }.getOrDefault(emptyList())
        }

        private fun deserializeStringList(json: String): List<String> {
            if (json.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).mapNotNull { arr.optString(it)?.takeIf { s -> s.isNotBlank() } }
            }.getOrDefault(emptyList())
        }

        fun factory(
            assistantRepo: MaxAssistantRepository,
            noteRepo: NoteRepository,
            intelRepo: MaxIntelligenceRepository,
            chatDao: ChatDao,
            memoryEngine: MaxMemoryEngine? = null,
            appCommandEngine: MaxAppCommandEngine? = null,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AssistantViewModel(
                    assistantRepo = assistantRepo,
                    noteRepo = noteRepo,
                    intelRepo = intelRepo,
                    chatDao = chatDao,
                    memoryEngine = memoryEngine,
                    appCommandEngine = appCommandEngine,
                ) as T
            }
        }
    }
}
