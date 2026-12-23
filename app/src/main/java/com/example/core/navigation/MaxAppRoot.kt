package com.example.core.navigation

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.example.core.design.MaxNavItem
import com.example.core.design.MaxNavigationBar
import com.example.core.design.MaxNavigationRail
import com.example.ui.theme.MaxColorPalette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.alarms.AlarmHealthMonitor
import com.example.core.common.MaxConstants
import com.example.core.common.TimeFormatters
import com.example.core.datastore.MaxUserPreferences
import com.example.core.notifications.MaxNotificationHelper
import com.example.di.MaxAppContainer
import com.example.domain.models.ActionType
import com.example.domain.models.SuggestionStatus
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.features.actions.ActionsScreen
import com.example.core.database.entities.StudyItemEntity
import com.example.features.assistant.AssistantScreen
import com.example.features.assistant.AssistantViewModel
import com.example.features.assistant.FlashcardDeckDialog
import com.example.features.assistant.MaxHubViewModel
import com.example.features.calendar.CalendarScreen
import com.example.data.repository.DirectGeminiApiClient
import com.example.data.repository.FocusRepository
import com.example.features.capture.QuickCaptureActivity
import com.example.features.focus.FocusScreen
import com.example.features.home.HomeScreen
import com.example.features.memory.MemoryManagementScreen
import com.example.features.memory.MemoryManagementViewModel
import com.example.features.note_details.NoteAddProjectDialog
import com.example.features.note_details.NoteClientReviewDialog
import com.example.features.note_details.NoteDetailScreen
import com.example.features.note_details.NoteSaveMemoryDialog
import com.example.features.note_details.NoteStudyReviewDialog
import com.example.features.onboarding.OnboardingScreen
import com.example.features.settings.AppearanceScreen
import com.example.features.settings.SettingsScreen
import com.example.features.vault.VaultScreen
import com.example.services.briefing.DailyBriefingScheduler
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_VAULT = "vault"
const val ROUTE_ASSISTANT = "assistant"
const val ROUTE_ACTIONS = "actions"
const val ROUTE_CALENDAR = "calendar"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_APPEARANCE = "appearance"
const val ROUTE_MEMORY = "memory"
const val ROUTE_FOCUS = "focus"

private val TopDestinations = listOf(
    MaxNavItem(ROUTE_HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_$ROUTE_HOME"),
    MaxNavItem(ROUTE_VAULT, "Vault", Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen, "nav_$ROUTE_VAULT"),
    MaxNavItem(ROUTE_ASSISTANT, "AI", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_$ROUTE_ASSISTANT"),
    MaxNavItem(ROUTE_ACTIONS, "Actions", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, "nav_$ROUTE_ACTIONS"),
    MaxNavItem(ROUTE_CALENDAR, "Calendar", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_$ROUTE_CALENDAR"),
)

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@Composable
fun MaxAppRoot(
    container: MaxAppContainer,
    prefs: MaxUserPreferences,
    deepLinkNoteId: String? = null,
    deepLinkStartMs: Long = 0L,
    deepLinkEndMs: Long? = null,
    initialNavTarget: String? = null,
    onConsumeDeepLink: () -> Unit = {},
    onLockAppNow: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    if (!prefs.onboardingCompleted) {
        OnboardingScreen(
            selectedPaletteId = prefs.themePaletteId,
            onSelectPalette = { paletteId ->
                scope.launch { container.preferencesRepository.setThemePaletteId(paletteId) }
            },
            onComplete = { aiEnabled, oemDone ->
                scope.launch {
                    container.preferencesRepository.completeOnboarding(aiEnabled, oemDone)
                }
            }
        )
        return
    }

    var currentRoute by remember { mutableStateOf(ROUTE_HOME) }
    var openedNoteId by remember { mutableStateOf<String?>(null) }
    var openedStartMs by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    var openedEndMs by remember { mutableStateOf<Long?>(null) }
    var preLinkedActionNoteId by remember { mutableStateOf<String?>(null) }
    var focusPreselectLinkType by remember { mutableStateOf<String?>(null) }
    var focusPreselectLinkId by remember { mutableStateOf<String?>(null) }
    var alarmHealth by remember { mutableStateOf(AlarmHealthMonitor.inspect(context)) }
    var backupStatusText by remember { mutableStateOf<String?>(null) }
    var isBackupBusy by remember { mutableStateOf(false) }
    val assistantViewModel: AssistantViewModel = viewModel(
        factory = AssistantViewModel.factory(
            assistantRepo = container.assistantRepository,
            noteRepo = container.noteRepository,
            intelRepo = container.intelligenceRepository,
            chatDao = container.database.chatDao(),
            memoryEngine = container.memoryEngine,
            appCommandEngine = container.appCommandEngine,
        )
    )
    val hubViewModel: MaxHubViewModel = viewModel(
        factory = MaxHubViewModel.factory(
            intelRepo = container.intelligenceRepository,
        )
    )
    val hubUiState by hubViewModel.uiState.collectAsStateWithLifecycle()
    val allStudyItems by hubViewModel.studyItems.collectAsStateWithLifecycle()
    val dueStudyItems by hubViewModel.dueStudyItems.collectAsStateWithLifecycle()
    val allClients by hubViewModel.clients.collectAsStateWithLifecycle()
    val lastUndoDescription by container.appCommandEngine.lastUndoDescription.collectAsStateWithLifecycle()
    var flashcardDeckItems by remember { mutableStateOf<List<StudyItemEntity>?>(null) }
    var assistantInitialMode by remember { androidx.compose.runtime.mutableIntStateOf(0) }

    // Keep WorkManager daily briefing schedules aligned with persisted opt-in preferences
    LaunchedEffect(
        prefs.morningBriefingEnabled,
        prefs.morningBriefingHour,
        prefs.morningBriefingMinute,
        prefs.eveningShutdownEnabled,
        prefs.eveningShutdownHour,
        prefs.eveningShutdownMinute,
    ) {
        DailyBriefingScheduler.sync(context, prefs)
    }

    LaunchedEffect(deepLinkNoteId, initialNavTarget) {
        when (initialNavTarget) {
            "actions" -> {
                currentRoute = ROUTE_ACTIONS
                onConsumeDeepLink()
            }
            MaxConstants.NAV_TARGET_ASSISTANT -> {
                assistantInitialMode = 0
                currentRoute = ROUTE_ASSISTANT
                onConsumeDeepLink()
            }
            MaxConstants.NAV_TARGET_FOCUS -> {
                currentRoute = ROUTE_FOCUS
                onConsumeDeepLink()
            }
            "add_reminder_for_note" -> {
                if (!deepLinkNoteId.isNullOrBlank()) {
                    currentRoute = ROUTE_ACTIONS
                    preLinkedActionNoteId = deepLinkNoteId
                }
                onConsumeDeepLink()
            }
            "note_detail", null -> {
                if (!deepLinkNoteId.isNullOrBlank()) {
                    openedNoteId = deepLinkNoteId
                    openedStartMs = deepLinkStartMs
                    openedEndMs = deepLinkEndMs
                    onConsumeDeepLink()
                }
            }
        }
    }

    val searchQueryFlow = remember { MutableStateFlow("") }
    val searchQuery by searchQueryFlow.collectAsStateWithLifecycle()

    val activeNotesFlow = remember {
        searchQueryFlow
            .debounce(150L)
            .flatMapLatest { q -> container.noteRepository.searchActiveNotes(q) }
    }
    val activeNotes by activeNotesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val allNotes by remember { container.noteRepository.observeActiveNotes(200) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val archivedNotes by remember { container.noteRepository.observeArchivedNotes() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val trashedNotes by remember { container.noteRepository.observeTrashedNotes() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val availableTags by remember { container.noteRepository.observeAllTags() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val actions by remember { container.actionRepository.observeAllActions() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val pendingSuggestionsCount by remember { container.noteRepository.observePendingSuggestionsCount() }
        .collectAsStateWithLifecycle(initialValue = 0)
    val unprocessedCount by remember { container.noteRepository.observeUnprocessedCount() }
        .collectAsStateWithLifecycle(initialValue = 0)
    val totalAudioBytes by remember { container.noteRepository.observeTotalAudioBytes() }
        .collectAsStateWithLifecycle(initialValue = 0L)

    val startToday = remember { TimeFormatters.startOfDayMs(System.currentTimeMillis()) }
    val endToday = remember { TimeFormatters.endOfDayMs(System.currentTimeMillis()) }
    val completedTodayCount by remember(startToday, endToday) {
        container.actionRepository.observeCompletedCountInRange(startToday, endToday)
    }.collectAsStateWithLifecycle(initialValue = 0)
    val recentFocusSessions by remember {
        container.focusRepository.observeRecentSessions(50)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val weekFocusSessions by remember {
        container.focusRepository.observeSessionsLast7Days()
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val sevenDaysStartMs = remember(startToday) { startToday - 6L * 86_400_000L }
    val weeklyStats = remember(weekFocusSessions, actions, allStudyItems, sevenDaysStartMs, prefs.dailyFocusGoalMinutes) {
        val completedThisWeek = actions.count { it.isCompleted && (it.completedAtMs ?: 0L) >= sevenDaysStartMs }
        val reviewsThisWeek = allStudyItems.count { (it.lastReviewedAtMs ?: 0L) >= sevenDaysStartMs }
        FocusRepository.computeWeeklyStats(
            sessions = weekFocusSessions,
            tasksCompletedThisWeek = completedThisWeek,
            studyReviewsThisWeek = reviewsThisWeek,
            dailyGoalMinutes = prefs.dailyFocusGoalMinutes,
        )
    }

    fun launchQuickCapture() {
        context.startActivity(
            Intent(context, QuickCaptureActivity::class.java).apply {
                action = MaxConstants.ACTION_QUICK_CAPTURE
                putExtra(MaxConstants.EXTRA_LAUNCH_ROUTE, "IN_APP")
            }
        )
    }

    // Full-screen Note Detail destination
    openedNoteId?.let { noteId ->
        val detailNote by remember(noteId) { container.noteRepository.observeNoteById(noteId) }
            .collectAsStateWithLifecycle(initialValue = null)
        val keyPoints by remember(noteId) { container.noteRepository.observeKeyPoints(noteId) }
            .collectAsStateWithLifecycle(initialValue = emptyList())
        val bookmarks by remember(noteId) { container.noteRepository.observeBookmarks(noteId) }
            .collectAsStateWithLifecycle(initialValue = emptyList())
        val suggestions by remember(noteId) { container.noteRepository.observeSuggestions(noteId) }
            .collectAsStateWithLifecycle(initialValue = emptyList())
        val linkedActions by remember(noteId) { container.actionRepository.observeActionsForNote(noteId) }
            .collectAsStateWithLifecycle(initialValue = emptyList())
        var showStudyDialog by remember(noteId) { mutableStateOf(false) }
        var showClientDialog by remember(noteId) { mutableStateOf(false) }
        var memoryInitialText by remember(noteId) { mutableStateOf<String?>(null) }
        var projectDraft by remember(noteId) { mutableStateOf<Pair<String, String>?>(null) }

        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            NoteDetailScreen(
                note = detailNote,
                keyPoints = keyPoints,
                bookmarks = bookmarks,
                suggestions = suggestions,
                linkedActions = linkedActions,
                quotaRemaining = (prefs.aiMonthlyLimit - prefs.aiUsageCount).coerceAtLeast(0),
                initialStartMs = openedStartMs,
                initialEndMs = openedEndMs,
                onBack = {
                    openedNoteId = null
                    openedStartMs = 0L
                    openedEndMs = null
                },
                onTogglePin = {
                    detailNote?.let { n -> scope.launch { container.noteRepository.setPinned(n.id, !n.isPinned) } }
                },
                onEditSummary = { t, tldr, tags ->
                    detailNote?.let { n -> scope.launch { container.noteRepository.updateSummaryOverlay(n.id, t, tldr, tags) } }
                },
                onEditTranscriptSegment = { idx, newText ->
                    detailNote?.let { n -> scope.launch { container.noteRepository.editTranscriptSegment(n.id, idx, newText) } }
                },
                onAddBookmark = { ts ->
                    detailNote?.let { n ->
                        scope.launch {
                            container.noteRepository.addBookmark(n.id, ts)
                            snackbarHostState.showSnackbar("Bookmark saved at ${TimeFormatters.formatDurationMs(ts)}")
                        }
                    }
                },
                onRegenerateSummary = {
                    detailNote?.let { n ->
                        container.noteRepository.enqueueAiProcessing(n.id, forceRegenerate = true)
                        scope.launch { snackbarHostState.showSnackbar("Queued summary regeneration") }
                    }
                },
                onAcceptSuggestion = { sug ->
                    detailNote?.let { n ->
                        scope.launch {
                            val actionId = container.actionRepository.createOrUpdateAction(
                                type = sug.kind,
                                title = sug.title,
                                dueAtMs = sug.parsedDueAtMs,
                                isAlarmGrade = sug.kind == ActionType.REMINDER && sug.parsedDueAtMs != null,
                                sourceNoteId = n.id,
                                sourceNoteTitle = n.title,
                                sourceStartMs = sug.sourceStartMs,
                                sourceEndMs = sug.sourceEndMs,
                            )
                            container.noteRepository.markSuggestionStatus(sug.id, SuggestionStatus.ACCEPTED, actionId)
                            snackbarHostState.showSnackbar("Added to Action Engine")
                        }
                    }
                },
                onDismissSuggestion = { sug ->
                    scope.launch { container.noteRepository.markSuggestionStatus(sug.id, SuggestionStatus.DISMISSED) }
                },
                onAddManualReminder = {
                    preLinkedActionNoteId = noteId
                    openedNoteId = null
                    currentRoute = ROUTE_ACTIONS
                },
                onShareAudio = {
                    detailNote?.let { n ->
                        container.exportRepository.shareOriginalAudio(n)?.let {
                            context.startActivity(Intent.createChooser(it, "Share original audio"))
                        }
                    }
                },
                onShareTranscriptTxt = {
                    detailNote?.let { n ->
                        scope.launch {
                            val intent = container.exportRepository.createTranscriptTextShareIntent(n)
                            context.startActivity(Intent.createChooser(intent, "Share transcript"))
                        }
                    }
                },
                onShareSummaryMd = {
                    detailNote?.let { n ->
                        scope.launch {
                            val intent = container.exportRepository.createMarkdownShareIntent(n, keyPoints)
                            context.startActivity(Intent.createChooser(intent, "Share Markdown summary"))
                        }
                    }
                },
                onShareSummaryPdf = {
                    detailNote?.let { n ->
                        scope.launch {
                            val intent = container.exportRepository.createPdfShareIntent(n, keyPoints)
                            context.startActivity(Intent.createChooser(intent, "Share PDF summary"))
                        }
                    }
                },
                onDeleteNote = {
                    scope.launch {
                        container.noteRepository.deleteNotePermanently(noteId)
                        openedNoteId = null
                    }
                },
                onSendToStudyPackage = { noteText, noteTitle ->
                    showStudyDialog = true
                    hubViewModel.generateStudyPackage(noteText, noteTitle, prefs.replyLanguage)
                },
                onSendToClientBrief = { noteText ->
                    showClientDialog = true
                    hubViewModel.extractClientBrief(noteText, prefs.replyLanguage)
                },
                onSendToMemory = { initialText ->
                    memoryInitialText = initialText
                },
                onSendToProject = { title, objective ->
                    projectDraft = title to objective
                },
            )
            if (showStudyDialog) {
                NoteStudyReviewDialog(
                    isLoading = hubUiState.isLoading,
                    error = hubUiState.error,
                    studyPackage = hubUiState.studyPackage,
                    onSave = { pkg ->
                        hubViewModel.saveStudyPackageToRevision(pkg, sourceNoteId = noteId)
                        showStudyDialog = false
                    },
                    onDismiss = {
                        showStudyDialog = false
                        hubViewModel.clearBanner()
                    },
                )
            }
            if (showClientDialog) {
                NoteClientReviewDialog(
                    isLoading = hubUiState.isLoading,
                    error = hubUiState.error,
                    clientBrief = hubUiState.extractedClient,
                    onApprove = { brief ->
                        hubViewModel.approveExtractedClient(brief, sourceNoteId = noteId)
                        showClientDialog = false
                    },
                    onDismiss = {
                        showClientDialog = false
                        hubViewModel.dismissExtractedClient()
                        hubViewModel.clearBanner()
                    },
                )
            }
            memoryInitialText?.let { initial ->
                NoteSaveMemoryDialog(
                    initialText = initial,
                    defaultWorkspace = prefs.activeWorkspace,
                    onSave = { ws, cat, text ->
                        scope.launch {
                            container.memoryEngine.saveMemory(
                                profileId = ws,
                                category = cat,
                                content = text,
                                sourceType = "VAULT_NOTE",
                                sourceRefId = noteId,
                            )
                            snackbarHostState.showSnackbar("Saved to $ws isolated memory")
                        }
                        memoryInitialText = null
                    },
                    onDismiss = { memoryInitialText = null },
                )
            }
            projectDraft?.let { (initialName, initialObj) ->
                NoteAddProjectDialog(
                    initialName = initialName,
                    initialObjective = initialObj,
                    defaultWorkspace = prefs.activeWorkspace,
                    onSave = { ws, name, obj, blk, dec ->
                        hubViewModel.addManualProject(ws, name, obj, blk, dec, sourceNoteId = noteId)
                        projectDraft = null
                    },
                    onDismiss = { projectDraft = null },
                )
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            floatingActionButton = {
                if (currentRoute != ROUTE_SETTINGS &&
                    currentRoute != ROUTE_APPEARANCE &&
                    currentRoute != ROUTE_ASSISTANT &&
                    currentRoute != ROUTE_MEMORY &&
                    currentRoute != ROUTE_FOCUS
                ) {
                    FloatingActionButton(
                        onClick = { launchQuickCapture() },
                        shape = androidx.compose.foundation.shape.CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp,
                        ),
                        modifier = Modifier
                            .padding(end = 4.dp, bottom = 2.dp)
                            .size(64.dp)
                            .testTag("fab_quick_capture"),
                    ) {
                        Icon(
                            Icons.Rounded.Mic,
                            contentDescription = "Quick voice capture",
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            },
            bottomBar = {
                if (!isExpanded && currentRoute != ROUTE_APPEARANCE && currentRoute != ROUTE_FOCUS) {
                    MaxNavigationBar(
                        items = TopDestinations,
                        selectedRoute = currentRoute,
                        onSelect = { currentRoute = it },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isExpanded && currentRoute != ROUTE_APPEARANCE && currentRoute != ROUTE_FOCUS) {
                    MaxNavigationRail(
                        items = TopDestinations,
                        selectedRoute = currentRoute,
                        onSelect = { currentRoute = it },
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentRoute) {
                        ROUTE_HOME -> HomeScreen(
                            notes = allNotes,
                            actions = actions,
                            completedTodayCount = completedTodayCount,
                            pendingSuggestionsCount = pendingSuggestionsCount,
                            unprocessedCount = unprocessedCount,
                            alarmHealth = alarmHealth,
                            activeWorkspace = prefs.activeWorkspace,
                            dueStudyCount = dueStudyItems.size,
                            openClientsCount = allClients.count { it.status != "CLOSED" },
                            briefingText = hubUiState.briefingText,
                            isBriefingLoading = hubUiState.isLoading,
                            replyLanguage = prefs.replyLanguage,
                            ttsSpeechRate = prefs.ttsSpeechRate,
                            weeklyStats = weeklyStats,
                            onOpenFocus = {
                                focusPreselectLinkType = null
                                focusPreselectLinkId = null
                                currentRoute = ROUTE_FOCUS
                            },
                            onSelectWorkspace = { mode ->
                                scope.launch { container.preferencesRepository.setActiveWorkspace(mode) }
                            },
                            onGenerateBriefing = { isEvening ->
                                hubViewModel.generateBriefing(prefs.activeWorkspace, isEvening, prefs.memoryPaused, prefs.replyLanguage)
                            },
                            dailyFocusGoalMinutes = prefs.dailyFocusGoalMinutes,
                            onDraftAiAgenda = { isEvening ->
                                container.appCommandEngine.draftMorningAgenda(
                                    activeProfileId = prefs.activeProfileId,
                                    replyLanguage = prefs.replyLanguage,
                                    isEvening = isEvening,
                                )
                            },
                            onOpenAssistant = { currentRoute = ROUTE_ASSISTANT },
                            onOpenMemoryManager = { currentRoute = ROUTE_MEMORY },
                            onQuickCapture = { launchQuickCapture() },
                            onOpenNote = { id ->
                                openedNoteId = id
                                openedStartMs = 0L
                                openedEndMs = null
                            },
                            onToggleActionComplete = { item ->
                                scope.launch { container.actionRepository.setCompleted(item.id, !item.isCompleted) }
                            },
                            onRescheduleTomorrow = { item ->
                                scope.launch { container.actionRepository.rescheduleToTomorrow(item.id) }
                            },
                            onOpenVault = { currentRoute = ROUTE_VAULT },
                            onOpenActions = { currentRoute = ROUTE_ACTIONS },
                            onOpenSettings = { currentRoute = ROUTE_SETTINGS },
                        )

                        ROUTE_VAULT -> VaultScreen(
                            activeNotes = activeNotes,
                            archivedNotes = archivedNotes,
                            trashedNotes = trashedNotes,
                            availableTags = availableTags,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQueryFlow.value = it },
                            onOpenNote = { id ->
                                openedNoteId = id
                                openedStartMs = 0L
                                openedEndMs = null
                            },
                            onTogglePin = { n -> scope.launch { container.noteRepository.setPinned(n.id, !n.isPinned) } },
                            onToggleArchive = { n -> scope.launch { container.noteRepository.setArchived(n.id, !n.isArchived) } },
                            onMoveToTrash = { n -> scope.launch { container.noteRepository.moveToTrash(n.id) } },
                            onRestoreFromTrash = { n -> scope.launch { container.noteRepository.restoreFromTrash(n.id) } },
                            onDeletePermanently = { n -> scope.launch { container.noteRepository.deleteNotePermanently(n.id) } },
                            onRetryAi = { n -> container.noteRepository.enqueueAiProcessing(n.id, forceRegenerate = false) },
                            onQuickCapture = { launchQuickCapture() },
                            onBatchPin = { selected, pin ->
                                scope.launch {
                                    selected.forEach { container.noteRepository.setPinned(it.id, pin) }
                                    val label = if (pin) "Pinned" else "Unpinned"
                                    snackbarHostState.showSnackbar("$label ${selected.size} note${if (selected.size == 1) "" else "s"}")
                                }
                            },
                            onBatchArchive = { selected, archive ->
                                scope.launch {
                                    selected.forEach { container.noteRepository.setArchived(it.id, archive) }
                                    val label = if (archive) "Archived" else "Unarchived"
                                    snackbarHostState.showSnackbar("$label ${selected.size} note${if (selected.size == 1) "" else "s"}")
                                }
                            },
                            onBatchTrash = { selected ->
                                scope.launch {
                                    selected.forEach { container.noteRepository.moveToTrash(it.id) }
                                    snackbarHostState.showSnackbar("Moved ${selected.size} note${if (selected.size == 1) "" else "s"} to Trash")
                                }
                            },
                            onBatchRestore = { selected ->
                                scope.launch {
                                    selected.forEach { container.noteRepository.restoreFromTrash(it.id) }
                                    snackbarHostState.showSnackbar("Restored ${selected.size} note${if (selected.size == 1) "" else "s"}")
                                }
                            },
                            onBatchDeleteForever = { selected ->
                                scope.launch {
                                    selected.forEach { container.noteRepository.deleteNotePermanently(it.id) }
                                    snackbarHostState.showSnackbar("Deleted ${selected.size} note${if (selected.size == 1) "" else "s"}")
                                }
                            },
                        )

                        ROUTE_ASSISTANT -> AssistantScreen(
                            viewModel = assistantViewModel,
                            hubViewModel = hubViewModel,
                            activeWorkspace = prefs.activeWorkspace,
                            activeProfileId = prefs.activeProfileId,
                            memoryPaused = prefs.memoryPaused,
                            replyLanguage = prefs.replyLanguage,
                            availableNotes = allNotes,
                            studyStreakCount = prefs.studyStreakCount,
                            studyReviewsToday = prefs.studyReviewsToday,
                            onSelectProfile = { profileId ->
                                scope.launch { container.preferencesRepository.setActiveProfileId(profileId) }
                            },
                            onOpenMemoryManager = { currentRoute = ROUTE_MEMORY },
                            onOpenStudyDeck = { items -> flashcardDeckItems = items },
                            onRecordStudyReviewWithStreak = { id, conf ->
                                hubViewModel.recordStudyReview(id, conf)
                                scope.launch { container.preferencesRepository.recordStudyReviewForStreak() }
                            },
                            onSetMemoryPaused = { paused ->
                                scope.launch { container.preferencesRepository.setMemoryPaused(paused) }
                            },
                            onResearchSavedToVault = { savedId ->
                                scope.launch {
                                    snackbarHostState.showSnackbar("Saved to Idea Vault")
                                }
                                openedNoteId = savedId
                                openedStartMs = 0L
                                openedEndMs = null
                            },
                            onOpenNote = { id ->
                                openedNoteId = id
                                openedStartMs = 0L
                                openedEndMs = null
                            },
                            initialModeIndex = assistantInitialMode,
                        )

                        ROUTE_ACTIONS -> ActionsScreen(
                            actions = actions,
                            availableNotes = allNotes,
                            alarmHealth = alarmHealth,
                            defaultAlertMode = prefs.defaultAlertMode,
                            defaultSoundTitle = prefs.defaultNotificationSoundTitle,
                            defaultSoundUri = prefs.defaultNotificationSoundUri,
                            replyLanguage = prefs.replyLanguage,
                            ttsSpeechRate = prefs.ttsSpeechRate,
                            preLinkedNoteId = preLinkedActionNoteId,
                            onConsumePreLink = { preLinkedActionNoteId = null },
                            onSaveAction = { id, type, title, notes, dueMs, repeat, priority, alarmGrade, challenge, srcId, srcTitle, alertMode, soundUri, soundTitle, spokenText, subtasks ->
                                scope.launch {
                                    container.actionRepository.createOrUpdateAction(
                                        id = id,
                                        type = type,
                                        title = title,
                                        notes = notes,
                                        dueAtMs = dueMs,
                                        repeatRule = repeat,
                                        priority = priority,
                                        isAlarmGrade = alarmGrade,
                                        dismissChallenge = challenge,
                                        sourceNoteId = srcId,
                                        sourceNoteTitle = srcTitle,
                                        alertMode = alertMode,
                                        customSoundUri = soundUri,
                                        customSoundTitle = soundTitle,
                                        spokenText = spokenText,
                                        subtasks = subtasks,
                                    )
                                    if (alarmGrade) {
                                        val phrase = com.example.core.notifications.MaxAlertTtsPlayer.resolveSpokenText(
                                            customSpokenText = spokenText,
                                            title = title,
                                            notes = notes,
                                        )
                                        com.example.core.notifications.MaxAlertTtsPlayer.precacheAlarmVoice(context, prefs, phrase)
                                    }
                                }
                            },
                            onToggleComplete = { item ->
                                scope.launch { container.actionRepository.setCompleted(item.id, !item.isCompleted) }
                            },
                            onToggleSubtask = { actionId, subtaskId ->
                                scope.launch { container.actionRepository.toggleSubtask(actionId, subtaskId) }
                            },
                            onDeleteAction = { item ->
                                scope.launch { container.actionRepository.deleteAction(item.id) }
                            },
                            onOpenSourceNote = { id ->
                                openedNoteId = id
                                openedStartMs = 0L
                                openedEndMs = null
                            },
                            onOpenSettings = { currentRoute = ROUTE_SETTINGS },
                            onStartFocus = { item ->
                                focusPreselectLinkType = FocusRepository.LINK_TASK
                                focusPreselectLinkId = item.id
                                currentRoute = ROUTE_FOCUS
                            },
                        )

                        ROUTE_CALENDAR -> CalendarScreen(
                            actions = actions,
                            studyItems = allStudyItems,
                            clients = allClients,
                            focusSessions = recentFocusSessions,
                            onToggleComplete = { item ->
                                scope.launch { container.actionRepository.setCompleted(item.id, !item.isCompleted) }
                            },
                            onQuickAddTask = { title, dueAtMs, isAlarmGrade ->
                                scope.launch {
                                    container.actionRepository.createOrUpdateAction(
                                        type = if (isAlarmGrade) ActionType.REMINDER else ActionType.TASK,
                                        title = title,
                                        dueAtMs = dueAtMs,
                                        isAlarmGrade = isAlarmGrade,
                                    )
                                    snackbarHostState.showSnackbar("Scheduled \"$title\"")
                                }
                            },
                            onOpenSourceNote = { id ->
                                openedNoteId = id
                                openedStartMs = 0L
                                openedEndMs = null
                            },
                            onOpenStudyItem = { item ->
                                flashcardDeckItems = listOf(item)
                            },
                            onOpenFounderHub = {
                                scope.launch {
                                    container.preferencesRepository.setActiveWorkspace(com.example.core.datastore.WorkspaceMode.FOUNDER)
                                }
                                assistantInitialMode = 3
                                currentRoute = ROUTE_ASSISTANT
                            },
                        )

                        ROUTE_SETTINGS -> SettingsScreen(
                            prefs = prefs,
                            alarmHealth = alarmHealth,
                            totalAudioBytes = totalAudioBytes,
                            onThemeModeChange = { mode ->
                                scope.launch { container.preferencesRepository.setThemeMode(mode) }
                            },
                            onReplyLanguageChange = { lang ->
                                scope.launch { container.preferencesRepository.setReplyLanguage(lang) }
                            },
                            onMorningBriefingEnabledChange = { enabled ->
                                scope.launch { container.preferencesRepository.setMorningBriefingEnabled(enabled) }
                            },
                            onMorningBriefingTimeChange = { hour, minute ->
                                scope.launch { container.preferencesRepository.setMorningBriefingTime(hour, minute) }
                            },
                            onEveningShutdownEnabledChange = { enabled ->
                                scope.launch { container.preferencesRepository.setEveningShutdownEnabled(enabled) }
                            },
                            onEveningShutdownTimeChange = { hour, minute ->
                                scope.launch { container.preferencesRepository.setEveningShutdownTime(hour, minute) }
                            },
                            onDefaultAlertModeChange = { mode ->
                                scope.launch { container.preferencesRepository.setDefaultAlertMode(mode) }
                            },
                            onDefaultNotificationSoundChange = { uri, title ->
                                scope.launch { container.preferencesRepository.setDefaultNotificationSound(uri, title) }
                            },
                            onReadBriefingsAloudChange = { enabled ->
                                scope.launch { container.preferencesRepository.setReadBriefingsAloud(enabled) }
                            },
                            onTtsSpeechRateChange = { rate ->
                                scope.launch { container.preferencesRepository.setTtsSpeechRate(rate) }
                            },
                            onAiEnabledChange = { enabled ->
                                scope.launch { container.preferencesRepository.setAiProcessingEnabled(enabled) }
                            },
                            onPersistentNotifChange = { enabled ->
                                scope.launch {
                                    container.preferencesRepository.setPersistentCaptureNotification(enabled)
                                    MaxNotificationHelper.updatePersistentCaptureShortcut(context, enabled)
                                }
                            },
                            onScheduleTestAlarm = {
                                scope.launch { container.alarmScheduler.scheduleTestAlarm(5) }
                            },
                            onRefreshHealth = { alarmHealth = AlarmHealthMonitor.inspect(context) },
                            onOpenAppearance = { currentRoute = ROUTE_APPEARANCE },
                            onOpenMemoryManager = { currentRoute = ROUTE_MEMORY },
                            onDailyFocusGoalChange = { mins ->
                                scope.launch { container.preferencesRepository.setDailyFocusGoalMinutes(mins) }
                            },
                            onPomodoroEnabledChange = { enabled ->
                                scope.launch { container.preferencesRepository.setPomodoroEnabled(enabled) }
                            },
                            onPomodoroBreakLengthsChange = { shortMin, longMin ->
                                scope.launch { container.preferencesRepository.setPomodoroBreakLengths(shortMin, longMin) }
                            },
                            onBiometricAppLockChange = { enabled ->
                                scope.launch { container.preferencesRepository.setBiometricAppLockEnabled(enabled) }
                            },
                            onAutoPersonalityAccentChange = { enabled ->
                                scope.launch { container.preferencesRepository.setAutoPersonalityAccent(enabled) }
                            },
                            suggestedBackupFileName = remember { container.backupRepository.suggestedFileName() },
                            backupStatusText = backupStatusText,
                            isBackupBusy = isBackupBusy,
                            onExportBackup = { uri ->
                                scope.launch {
                                    isBackupBusy = true
                                    backupStatusText = "Exporting backup…"
                                    container.backupRepository.exportToUri(uri)
                                        .onSuccess { s ->
                                            val msg = "Exported ${s.notesCount} notes, ${s.actionsCount} tasks, ${s.memoriesCount} memories."
                                            backupStatusText = msg
                                            snackbarHostState.showSnackbar(msg)
                                        }
                                        .onFailure { err ->
                                            val msg = "Export failed: ${err.message ?: "unknown error"}"
                                            backupStatusText = msg
                                            snackbarHostState.showSnackbar(msg)
                                        }
                                    isBackupBusy = false
                                }
                            },
                            onImportBackup = { uri ->
                                scope.launch {
                                    isBackupBusy = true
                                    backupStatusText = "Restoring backup…"
                                    container.backupRepository.importFromUri(uri)
                                        .onSuccess { s ->
                                            val msg = "Restored ${s.notesCount} notes, ${s.actionsCount} tasks, ${s.memoriesCount} memories."
                                            backupStatusText = msg
                                            snackbarHostState.showSnackbar(msg)
                                        }
                                        .onFailure { err ->
                                            val msg = "Restore failed: ${err.message ?: "invalid file"}"
                                            backupStatusText = msg
                                            snackbarHostState.showSnackbar(msg)
                                        }
                                    isBackupBusy = false
                                }
                            },
                            onSaveCustomApiKey = { rawKey ->
                                container.preferencesRepository.saveCustomGeminiApiKey(rawKey, enableImmediately = true)
                            },
                            onClearCustomApiKey = {
                                container.preferencesRepository.clearCustomGeminiApiKey()
                            },
                            onToggleUseCustomApiKey = { enabled ->
                                scope.launch { container.preferencesRepository.setUseCustomGeminiApiKey(enabled) }
                            },
                            onSelectCustomModel = { modelId ->
                                scope.launch { container.preferencesRepository.setCustomGeminiModel(modelId) }
                            },
                            onTestCustomApiKey = { draftKey, modelId ->
                                val effectiveKey = draftKey.trim().ifBlank {
                                    container.preferencesRepository.getSnapshot().decryptedCustomGeminiApiKey()
                                }
                                DirectGeminiApiClient.testConnection(
                                    rawApiKey = effectiveKey,
                                    preferredModel = modelId,
                                )
                            },
                            onRunAiCommand = { history, prompt, draftKey ->
                                val snap = container.preferencesRepository.getSnapshot()
                                val overrideKey = draftKey.trim().takeIf { it.isNotBlank() }
                                container.appCommandEngine.runCommandTurn(
                                    history = history,
                                    userMessage = prompt,
                                    activeProfileId = snap.activeProfileId,
                                    replyLanguage = snap.replyLanguage,
                                    overrideCustomKey = overrideKey,
                                )
                            },
                            lastUndoDescription = lastUndoDescription,
                            onUndoLastAiCommand = {
                                container.appCommandEngine.undoLastTurn()
                            },
                            onConfirmPendingAiCommands = { pending ->
                                val snap = container.preferencesRepository.getSnapshot()
                                container.appCommandEngine.confirmPendingCommands(pending, snap.activeProfileId)
                            },
                            onDefaultSnoozeMinutesChange = { mins ->
                                scope.launch { container.preferencesRepository.setDefaultSnoozeMinutes(mins) }
                            },
                            onSelectVoiceProvider = { provider ->
                                scope.launch { container.preferencesRepository.setVoiceProvider(provider) }
                            },
                            onSelectGeminiVoice = { voice ->
                                scope.launch { container.preferencesRepository.setGeminiTtsVoice(voice) }
                            },
                            onSaveElevenLabsKey = { rawKey ->
                                container.preferencesRepository.saveElevenLabsApiKey(rawKey)
                            },
                            onClearElevenLabsKey = {
                                container.preferencesRepository.clearElevenLabsApiKey()
                            },
                            onSaveElevenLabsVoiceId = { voiceId ->
                                scope.launch { container.preferencesRepository.setElevenLabsVoiceId(voiceId) }
                            },
                            onSaveOpenAiKey = { rawKey ->
                                container.preferencesRepository.saveOpenAiApiKey(rawKey)
                            },
                            onClearOpenAiKey = {
                                container.preferencesRepository.clearOpenAiApiKey()
                            },
                            onSelectOpenAiVoice = { voice ->
                                scope.launch { container.preferencesRepository.setOpenAiTtsVoice(voice) }
                            },
                            onLockAppNow = onLockAppNow,
                            onBack = { currentRoute = ROUTE_HOME },
                        )

                        ROUTE_APPEARANCE -> AppearanceScreen(
                            currentThemeMode = prefs.themeMode,
                            currentPaletteId = prefs.themePaletteId,
                            autoPersonalityAccent = prefs.autoPersonalityAccent,
                            onToggleAutoPersonalityAccent = { enabled ->
                                scope.launch { container.preferencesRepository.setAutoPersonalityAccent(enabled) }
                            },
                            onApply = { mode, paletteId ->
                                val paletteName = MaxColorPalette.fromId(paletteId).displayName
                                scope.launch {
                                    container.preferencesRepository.setThemeMode(mode)
                                    container.preferencesRepository.setThemePaletteId(paletteId)
                                    snackbarHostState.showSnackbar("Applied $paletteName theme")
                                }
                                currentRoute = ROUTE_SETTINGS
                            },
                            onBack = { currentRoute = ROUTE_SETTINGS },
                        )

                        ROUTE_MEMORY -> {
                            val memoryViewModel: MemoryManagementViewModel = viewModel(
                                factory = MemoryManagementViewModel.factory(
                                    memoryEngine = container.memoryEngine,
                                    initialProfileId = prefs.activeProfileId,
                                )
                            )
                            MemoryManagementScreen(
                                viewModel = memoryViewModel,
                                activeProfileId = prefs.activeProfileId,
                                onActivateProfile = { profileId ->
                                    scope.launch {
                                        container.preferencesRepository.setActiveProfileId(profileId)
                                        assistantViewModel.switchProfile(profileId)
                                        snackbarHostState.showSnackbar("Active personality set to $profileId")
                                    }
                                },
                                onOpenNote = { id ->
                                    openedNoteId = id
                                    openedStartMs = 0L
                                    openedEndMs = null
                                },
                                onBack = { currentRoute = ROUTE_HOME },
                            )
                        }

                        ROUTE_FOCUS -> FocusScreen(
                            stats = weeklyStats,
                            recentSessions = recentFocusSessions,
                            openTasks = actions.filter { !it.isCompleted },
                            studyItems = allStudyItems,
                            pomodoroEnabled = prefs.pomodoroEnabled,
                            shortBreakMinutes = prefs.pomodoroShortBreakMinutes,
                            longBreakMinutes = prefs.pomodoroLongBreakMinutes,
                            preselectedLinkType = focusPreselectLinkType,
                            preselectedLinkId = focusPreselectLinkId,
                            onBack = {
                                focusPreselectLinkType = null
                                focusPreselectLinkId = null
                                currentRoute = ROUTE_HOME
                            },
                        )
                    }
                }
            }
        }
    }

    flashcardDeckItems?.let { deckItems ->
        FlashcardDeckDialog(
            items = deckItems,
            replyLanguage = prefs.replyLanguage,
            streakCount = prefs.studyStreakCount,
            reviewsToday = prefs.studyReviewsToday,
            onGradeStudyItem = { id, confidence ->
                hubViewModel.recordStudyReview(id, confidence)
                scope.launch { container.preferencesRepository.recordStudyReviewForStreak() }
            },
            onDismiss = { flashcardDeckItems = null },
        )
    }
}
