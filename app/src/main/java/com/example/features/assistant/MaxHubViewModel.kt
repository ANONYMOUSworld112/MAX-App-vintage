package com.example.features.assistant

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.database.entities.ClientRecordEntity
import com.example.core.database.entities.MemoryItemEntity
import com.example.core.database.entities.ProjectEntity
import com.example.core.database.entities.StudyItemEntity
import com.example.core.datastore.ReplyLanguage
import com.example.core.datastore.WorkspaceMode
import com.example.data.repository.AskMaxResult
import com.example.data.repository.ExtractedClientBrief
import com.example.data.repository.MaxIntelligenceRepository
import com.example.data.repository.StudyPackageResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HubUiState(
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val error: String? = null,
    val askResult: AskMaxResult? = null,
    val briefingText: String? = null,
    val studyPackage: StudyPackageResult? = null,
    val examPlanText: String? = null,
    val extractedClient: ExtractedClientBrief? = null,
    val draftedDocument: String? = null,
    val draftedDocumentTitle: String = "",
    val discoveryReport: String? = null,
)

class MaxHubViewModel(
    private val intelRepo: MaxIntelligenceRepository,
) : ViewModel() {

    val memories: StateFlow<List<MemoryItemEntity>> = intelRepo.observeMemories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val studyItems: StateFlow<List<StudyItemEntity>> = intelRepo.observeStudyItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dueStudyItems: StateFlow<List<StudyItemEntity>> = intelRepo.observeDueStudyItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val projects: StateFlow<List<ProjectEntity>> = intelRepo.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val clients: StateFlow<List<ClientRecordEntity>> = intelRepo.observeClients()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uiState = MutableStateFlow(HubUiState())
    val uiState: StateFlow<HubUiState> = _uiState.asStateFlow()

    fun clearBanner() {
        _uiState.update { it.copy(error = null, statusMessage = null) }
    }

    // --- Ask MAX Universal Knowledge Search ---
    fun askKnowledge(
        query: String,
        workspace: WorkspaceMode,
        memoryPaused: Boolean,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, statusMessage = "Searching your MAX knowledge...") }
            val result = intelRepo.askMyKnowledge(query, workspace, memoryPaused, replyLanguage)
            result.onSuccess { res ->
                _uiState.update { it.copy(isLoading = false, statusMessage = null, askResult = res) }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                Log.e(TAG, "Ask MAX failed", e)
                _uiState.update { it.copy(isLoading = false, statusMessage = null, error = e.localizedMessage ?: "Search failed.") }
            }
        }
    }

    // --- Daily Chief of Staff ---
    fun generateBriefing(
        workspace: WorkspaceMode,
        isEvening: Boolean,
        memoryPaused: Boolean,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, statusMessage = "Preparing daily briefing...") }
            val res = intelRepo.generateDailyBriefing(workspace, isEvening, memoryPaused, replyLanguage)
            res.onSuccess { text ->
                _uiState.update { it.copy(isLoading = false, statusMessage = null, briefingText = text) }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                Log.e(TAG, "Briefing failed", e)
                _uiState.update { it.copy(isLoading = false, statusMessage = null, error = e.localizedMessage ?: "Briefing failed.") }
            }
        }
    }

    // --- Personal Memory ---
    fun addMemory(workspace: String, category: String, text: String, sourceNoteId: String? = null) {
        if (text.isBlank()) return
        viewModelScope.launch {
            intelRepo.saveMemory(workspace = workspace, category = category, contentText = text, sourceNoteId = sourceNoteId)
            _uiState.update { it.copy(statusMessage = "Memory saved ($workspace)") }
        }
    }

    fun toggleMemoryActive(id: String, active: Boolean) {
        viewModelScope.launch { intelRepo.setMemoryActive(id, active) }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch { intelRepo.deleteMemory(id) }
    }

    // --- MAX Student ---
    fun generateStudyPackage(
        sourceText: String,
        subjectHint: String,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, statusMessage = "Building study package...") }
            val res = intelRepo.generateStudyPackage(sourceText, subjectHint, replyLanguage)
            res.onSuccess { pkg ->
                _uiState.update { it.copy(isLoading = false, statusMessage = null, studyPackage = pkg) }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                Log.e(TAG, "Study package failed", e)
                _uiState.update { it.copy(isLoading = false, statusMessage = null, error = e.localizedMessage ?: "Failed to create study package.") }
            }
        }
    }

    fun saveStudyPackageToRevision(
        pkg: StudyPackageResult,
        confidence: String = "WEAK",
        sourceNoteId: String? = null,
    ) {
        viewModelScope.launch {
            intelRepo.saveStudyItem(
                subject = pkg.subject,
                topic = pkg.topic,
                summary = pkg.summary,
                flashcards = pkg.flashcards,
                confidence = confidence,
                sourceNoteId = sourceNoteId,
            )
            _uiState.update { it.copy(statusMessage = "Saved '${pkg.topic}' to Smart Revision queue.") }
        }
    }

    fun recordStudyReview(id: String, confidence: String) {
        viewModelScope.launch { intelRepo.recordStudyReview(id, confidence) }
    }

    fun deleteStudyItem(id: String) {
        viewModelScope.launch { intelRepo.deleteStudyItem(id) }
    }

    fun generateExamPlan(
        subjects: String,
        daysRemaining: Int,
        hoursPerDay: Float,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, statusMessage = "Building exam prep plan...") }
            val res = intelRepo.generateExamPlan(subjects, daysRemaining, hoursPerDay, replyLanguage)
            res.onSuccess { plan ->
                _uiState.update { it.copy(isLoading = false, statusMessage = null, examPlanText = plan) }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _uiState.update { it.copy(isLoading = false, statusMessage = null, error = e.localizedMessage ?: "Exam plan failed.") }
            }
        }
    }

    // --- MAX Founder ---
    fun extractClientBrief(
        meetingText: String,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, statusMessage = "Extracting client brief for your review...") }
            val res = intelRepo.extractClientBrief(meetingText, replyLanguage)
            res.onSuccess { brief ->
                _uiState.update { it.copy(isLoading = false, statusMessage = null, extractedClient = brief) }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _uiState.update { it.copy(isLoading = false, statusMessage = null, error = e.localizedMessage ?: "Extraction failed.") }
            }
        }
    }

    fun approveExtractedClient(brief: ExtractedClientBrief, sourceNoteId: String? = null) {
        viewModelScope.launch {
            intelRepo.saveClient(
                clientName = brief.clientName,
                requirement = brief.requirement,
                budgetNote = brief.budgetNote,
                concerns = brief.concerns,
                nextAction = brief.nextAction,
                status = "LEAD",
                followUpAtMs = System.currentTimeMillis() + 2L * 24L * 60L * 60L * 1_000L,
                sourceNoteId = sourceNoteId,
            )
            _uiState.update {
                it.copy(
                    extractedClient = null,
                    statusMessage = "Client '${brief.clientName}' saved after your approval.",
                )
            }
        }
    }

    fun dismissExtractedClient() {
        _uiState.update { it.copy(extractedClient = null) }
    }

    fun addManualProject(
        workspace: WorkspaceMode,
        name: String,
        objective: String,
        blockers: String,
        decisions: String,
        sourceNoteId: String? = null,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            intelRepo.saveProject(
                workspace = workspace.name,
                name = name,
                objective = objective,
                blockers = blockers,
                decisions = decisions,
                sourceNoteId = sourceNoteId,
            )
            _uiState.update { it.copy(statusMessage = "Project '$name' saved.") }
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch { intelRepo.deleteProject(id) }
    }

    fun deleteClient(id: String) {
        viewModelScope.launch { intelRepo.deleteClient(id) }
    }

    fun draftClientDocument(
        docType: String,
        client: ClientRecordEntity,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, statusMessage = "Drafting $docType...") }
            val res = intelRepo.draftClientDocument(docType, client, replyLanguage)
            res.onSuccess { draft ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = null,
                        draftedDocument = draft,
                        draftedDocumentTitle = "$docType · ${client.clientName}",
                    )
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _uiState.update { it.copy(isLoading = false, statusMessage = null, error = e.localizedMessage ?: "Draft generation failed.") }
            }
        }
    }

    fun analyzeCustomerDiscovery(
        notes: String,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, statusMessage = "Analyzing customer interviews...") }
            val res = intelRepo.analyzeCustomerDiscovery(notes, replyLanguage)
            res.onSuccess { report ->
                _uiState.update { it.copy(isLoading = false, statusMessage = null, discoveryReport = report) }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _uiState.update { it.copy(isLoading = false, statusMessage = null, error = e.localizedMessage ?: "Analysis failed.") }
            }
        }
    }

    companion object {
        private const val TAG = "MaxHubViewModel"

        fun factory(intelRepo: MaxIntelligenceRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MaxHubViewModel(intelRepo) as T
                }
            }
    }
}
