package com.example.features.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.database.entities.PersonalityProfileEntity
import com.example.core.memory.DecryptedMemory
import com.example.core.memory.DecryptedMemoryRevision
import com.example.core.memory.MaxMemoryEngine
import com.example.core.memory.SaveMemoryResult
import com.example.domain.personality.PersonalityRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MemoryManagerUiState(
    val selectedProfileId: String = PersonalityRegistry.PROFILE_PERSONAL,
    val selectedCategory: String = "ALL",
    val searchQuery: String = "",
    val memories: List<DecryptedMemory> = emptyList(),
    val totalCount: Int = 0,
    val isLoading: Boolean = false,
    val revisions: List<DecryptedMemoryRevision> = emptyList(),
    val revisionsForTitle: String = "",
    val showRevisionsDialog: Boolean = false,
    val bannerMessage: String? = null,
    val isError: Boolean = false,
)

class MemoryManagementViewModel(
    private val memoryEngine: MaxMemoryEngine,
    initialProfileId: String = PersonalityRegistry.PROFILE_PERSONAL,
) : ViewModel() {

    val profiles: StateFlow<List<PersonalityProfileEntity>> = memoryEngine.observeProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PersonalityRegistry.builtInProfiles())

    private val _uiState = MutableStateFlow(
        MemoryManagerUiState(selectedProfileId = MaxMemoryEngine.normalizeProfileId(initialProfileId))
    )
    val uiState: StateFlow<MemoryManagerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            memoryEngine.ensureBuiltInProfiles()
            reloadMemories()
        }
    }

    fun selectProfile(profileId: String) {
        val norm = MaxMemoryEngine.normalizeProfileId(profileId)
        _uiState.update {
            it.copy(
                selectedProfileId = norm,
                selectedCategory = "ALL",
                searchQuery = "",
                bannerMessage = null,
                isError = false,
            )
        }
        reloadMemories()
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
        reloadMemories()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        reloadMemories()
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null, isError = false) }
    }

    fun dismissRevisions() {
        _uiState.update { it.copy(showRevisionsDialog = false, revisions = emptyList()) }
    }

    fun reloadMemories() {
        val snap = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val count = memoryEngine.getMemoryCount(snap.selectedProfileId)
            val rows = when {
                snap.searchQuery.isNotBlank() -> {
                    memoryEngine.retrieveRelevantMemories(
                        profileId = snap.selectedProfileId,
                        query = snap.searchQuery,
                        topK = MaxMemoryEngine.MAX_TOP_K,
                        includeSharedIfAllowed = false,
                    )
                }
                snap.selectedCategory != "ALL" -> {
                    memoryEngine.getByCategory(snap.selectedProfileId, snap.selectedCategory, limit = 100)
                }
                else -> {
                    memoryEngine.getPage(snap.selectedProfileId, limit = 100, offset = 0)
                }
            }
            _uiState.update {
                it.copy(
                    memories = rows,
                    totalCount = count,
                    isLoading = false,
                )
            }
        }
    }

    fun saveMemory(
        existingId: String? = null,
        category: String,
        title: String,
        content: String,
        importance: Int,
        encrypt: Boolean,
    ) {
        val profileId = _uiState.value.selectedProfileId
        viewModelScope.launch {
            when (val res = memoryEngine.saveMemory(
                profileId = profileId,
                category = category,
                title = title,
                content = content,
                importance = importance,
                encrypt = encrypt,
                sourceType = "MANUAL",
                existingId = existingId,
            )) {
                is SaveMemoryResult.Saved -> {
                    _uiState.update {
                        it.copy(
                            bannerMessage = if (res.wasUpdated) "Updated memory (v${res.memory.version})." else "Saved to $profileId memory.",
                            isError = false,
                        )
                    }
                    reloadMemories()
                }
                is SaveMemoryResult.DuplicateDetected -> {
                    _uiState.update {
                        it.copy(
                            bannerMessage = "Duplicate memory already exists in $profileId.",
                            isError = true,
                        )
                    }
                }
                is SaveMemoryResult.Rejected -> {
                    _uiState.update {
                        it.copy(bannerMessage = res.reason, isError = true)
                    }
                }
            }
        }
    }

    fun toggleMemoryActive(memoryId: String, active: Boolean) {
        val profileId = _uiState.value.selectedProfileId
        viewModelScope.launch {
            memoryEngine.setMemoryActive(profileId, memoryId, active)
            reloadMemories()
        }
    }

    fun deleteMemory(memoryId: String) {
        val profileId = _uiState.value.selectedProfileId
        viewModelScope.launch {
            memoryEngine.deleteMemory(profileId, memoryId)
            _uiState.update { it.copy(bannerMessage = "Memory deleted permanently.", isError = false) }
            reloadMemories()
        }
    }

    fun clearSelectedProfileMemory() {
        val profileId = _uiState.value.selectedProfileId
        viewModelScope.launch {
            memoryEngine.clearProfileMemory(profileId)
            _uiState.update { it.copy(bannerMessage = "Cleared all memories in $profileId.", isError = false) }
            reloadMemories()
        }
    }

    fun setAllowShared(profileId: String, allow: Boolean) {
        viewModelScope.launch {
            memoryEngine.setProfileAllowShared(profileId, allow)
            _uiState.update {
                it.copy(
                    bannerMessage = if (allow) "Shared global preferences enabled." else "Profile fully isolated from shared preferences.",
                    isError = false,
                )
            }
        }
    }

    fun setCollectionEnabled(profileId: String, enabled: Boolean) {
        viewModelScope.launch {
            memoryEngine.setProfileCollectionEnabled(profileId, enabled)
        }
    }

    fun loadRevisions(memory: DecryptedMemory) {
        viewModelScope.launch {
            val revs = memoryEngine.getRevisions(memory.profileId, memory.id)
            _uiState.update {
                it.copy(
                    revisions = revs,
                    revisionsForTitle = memory.title.ifBlank { memory.category },
                    showRevisionsDialog = true,
                )
            }
        }
    }

    fun createCustomProfile(
        name: String,
        tagline: String,
        tone: String,
        systemInstruction: String,
        categoriesCsv: String,
        onCreated: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            val created = memoryEngine.createCustomProfile(
                name = name,
                tagline = tagline,
                systemInstruction = systemInstruction,
                toneStyle = tone,
                categoriesCsv = categoriesCsv,
            )
            selectProfile(created.id)
            _uiState.update {
                it.copy(bannerMessage = "Created isolated profile ${created.displayName}.", isError = false)
            }
            onCreated(created.id)
        }
    }

    companion object {
        fun factory(
            memoryEngine: MaxMemoryEngine,
            initialProfileId: String,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MemoryManagementViewModel(memoryEngine, initialProfileId) as T
            }
        }
    }
}
