package com.example.data.repository

import android.util.Log
import com.example.core.common.TimeFormatters
import com.example.core.database.dao.ActionDao
import com.example.core.database.dao.Max2Dao
import com.example.core.database.dao.NoteDao
import com.example.core.database.entities.ClientRecordEntity
import com.example.core.database.entities.MemoryItemEntity
import com.example.core.database.entities.ProjectEntity
import com.example.core.database.entities.StudyItemEntity
import com.example.core.datastore.ReplyLanguage
import com.example.core.datastore.WorkspaceMode
import com.example.core.memory.MaxMemoryEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class KnowledgeSourceRef(
    val kind: String, // "NOTE", "PROJECT", "CLIENT", "STUDY", "ACTION"
    val id: String,
    val title: String,
    val snippet: String,
)

data class AskMaxResult(
    val answer: String,
    val sources: List<KnowledgeSourceRef>,
)

data class StudyFlashcard(
    val question: String,
    val answer: String,
)

data class StudyPackageResult(
    val subject: String,
    val topic: String,
    val summary: String,
    val keyConcepts: List<String>,
    val formulas: List<String>,
    val flashcards: List<StudyFlashcard>,
    val revisionQuestions: List<String>,
    val doubts: List<String>,
)

data class ExtractedClientBrief(
    val clientName: String,
    val requirement: String,
    val budgetNote: String,
    val deadlineText: String,
    val concerns: String,
    val nextAction: String,
)

/**
 * Shared Personal Intelligence Layer for MAX 2.0:
 * Personal Memory, Ask MAX universal local-knowledge search, Daily Chief of Staff,
 * MAX Student (Study Coach, Spaced Repetition, Exam Planner), and
 * MAX Founder (Client Manager, Projects, Proposals, Customer Discovery).
 * Powered exclusively by Firebase AI Logic (App Check attested, no API key required).
 */
class MaxIntelligenceRepository(
    private val max2Dao: Max2Dao,
    private val noteDao: NoteDao,
    private val actionDao: ActionDao,
    private val memoryEngine: MaxMemoryEngine? = null,
) {
    // --- Reactive Local Streams ---
    fun observeMemories(): Flow<List<MemoryItemEntity>> = max2Dao.observeAllMemories()
    fun observeStudyItems(): Flow<List<StudyItemEntity>> = max2Dao.observeAllStudyItems()
    fun observeDueStudyItems(): Flow<List<StudyItemEntity>> =
        max2Dao.observeDueStudyItems(TimeFormatters.endOfDayMs(System.currentTimeMillis()))
    fun observeProjects(): Flow<List<ProjectEntity>> = max2Dao.observeAllProjects()
    fun observeClients(): Flow<List<ClientRecordEntity>> = max2Dao.observeAllClients()

    suspend fun getActiveMemories(workspace: WorkspaceMode): List<MemoryItemEntity> =
        withContext(Dispatchers.IO) { max2Dao.getActiveMemoriesForWorkspace(workspace.name) }

    // --- Personal Memory CRUD ---
    suspend fun saveMemory(
        id: String? = null,
        workspace: String,
        category: String,
        contentText: String,
        sourceNoteId: String? = null,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        max2Dao.upsertMemory(
            MemoryItemEntity(
                id = id ?: UUID.randomUUID().toString(),
                workspace = workspace,
                category = category,
                content = contentText.trim(),
                sourceNoteId = sourceNoteId,
                isActive = true,
                createdAtMs = now,
                updatedAtMs = now,
            )
        )
    }

    suspend fun setMemoryActive(id: String, active: Boolean) = withContext(Dispatchers.IO) {
        max2Dao.setMemoryActive(id, active, System.currentTimeMillis())
    }

    suspend fun deleteMemory(id: String) = withContext(Dispatchers.IO) {
        max2Dao.deleteMemoryById(id)
    }

    // --- Smart Revision / Spaced Repetition CRUD ---
    suspend fun saveStudyItem(
        subject: String,
        topic: String,
        summary: String,
        flashcards: List<StudyFlashcard> = emptyList(),
        confidence: String = "MEDIUM",
        sourceNoteId: String? = null,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val daysUntil = when (confidence) {
            "WEAK" -> 1L
            "STRONG" -> 7L
            else -> 3L
        }
        val fcJson = JSONArray().apply {
            flashcards.forEach { fc ->
                put(JSONObject().apply {
                    put("q", fc.question)
                    put("a", fc.answer)
                })
            }
        }.toString()

        max2Dao.upsertStudyItem(
            StudyItemEntity(
                id = UUID.randomUUID().toString(),
                subject = subject.trim().ifBlank { "General" },
                topic = topic.trim().ifBlank { "Study topic" },
                summary = summary.trim(),
                flashcardsJson = fcJson,
                confidence = confidence,
                reviewCount = 0,
                nextReviewAtMs = now + TimeUnit.DAYS.toMillis(daysUntil),
                sourceNoteId = sourceNoteId,
                createdAtMs = now,
            )
        )
    }

    suspend fun recordStudyReview(id: String, confidence: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val nextDays = when (confidence) {
            "WEAK" -> 1L
            "STRONG" -> 7L
            else -> 3L
        }
        max2Dao.recordStudyReview(id, confidence, now, now + TimeUnit.DAYS.toMillis(nextDays))
    }

    suspend fun deleteStudyItem(id: String) = withContext(Dispatchers.IO) {
        max2Dao.deleteStudyItemById(id)
    }

    // --- Projects CRUD ---
    suspend fun saveProject(
        id: String? = null,
        workspace: String,
        name: String,
        objective: String,
        status: String = "ACTIVE",
        blockers: String = "",
        decisions: String = "",
        sourceNoteId: String? = null,
    ) = withContext(Dispatchers.IO) {
        max2Dao.upsertProject(
            ProjectEntity(
                id = id ?: UUID.randomUUID().toString(),
                workspace = workspace,
                name = name.trim().ifBlank { "Untitled project" },
                objective = objective.trim(),
                status = status,
                blockers = blockers.trim(),
                decisions = decisions.trim(),
                sourceNoteId = sourceNoteId,
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        max2Dao.deleteProjectById(id)
    }

    // --- Clients CRUD ---
    suspend fun saveClient(
        id: String? = null,
        clientName: String,
        requirement: String,
        budgetNote: String = "",
        concerns: String = "",
        nextAction: String = "",
        status: String = "LEAD",
        followUpAtMs: Long? = null,
        sourceNoteId: String? = null,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        max2Dao.upsertClient(
            ClientRecordEntity(
                id = id ?: UUID.randomUUID().toString(),
                clientName = clientName.trim().ifBlank { "Unnamed client" },
                requirement = requirement.trim(),
                budgetNote = budgetNote.trim(),
                concerns = concerns.trim(),
                nextAction = nextAction.trim(),
                status = status,
                followUpAtMs = followUpAtMs,
                lastContactAtMs = now,
                sourceNoteId = sourceNoteId,
                updatedAtMs = now,
            )
        )
    }

    suspend fun deleteClient(id: String) = withContext(Dispatchers.IO) {
        max2Dao.deleteClientById(id)
    }

    // --- Lazy Firebase AI Logic Models ---
    private fun createTextModel(modelId: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
                maxOutputTokens = 4096
            },
            systemInstruction = content { text(systemPrompt) },
        )

    private suspend fun generateTextWithFallback(systemPrompt: String, userPrompt: String): String {
        val primary = createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
        val fallback = createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)
        return runWithFallback(primary, fallback) { model ->
            val sb = StringBuilder()
            model.generateContentStream(userPrompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().ifBlank { throw IllegalStateException("Model returned an empty response.") }
        }
    }

    private suspend fun generateJsonWithFallback(schema: Schema, systemPrompt: String, userPrompt: String): String {
        fun make(modelId: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 6144
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content { text(systemPrompt) },
        )
        return runWithFallback(
            make("gemini-4-hydrogen", ThinkingLevel.LOW),
            make("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL),
        ) { model ->
            val sb = StringBuilder()
            model.generateContentStream(userPrompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().ifBlank { throw IllegalStateException("Model returned empty JSON.") }
        }
    }

    // --- Ask MAX: Universal Local Knowledge Search ---
    suspend fun askMyKnowledge(
        query: String,
        workspace: WorkspaceMode,
        memoryPaused: Boolean,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ): Result<AskMaxResult> = withContext(Dispatchers.IO) {
        runCatching {
            val q = query.trim()
            if (q.isBlank()) throw IllegalArgumentException("Enter a question to search your MAX knowledge.")

            val ftsTerms = q.lowercase()
                .replace(Regex("[^a-z0-9 ]"), " ")
                .split(Regex("\\s+"))
                .filter { it.length >= 3 }
                .take(4)
                .joinToString(" OR ") { "$it*" }

            val matchedNotes = if (ftsTerms.isNotBlank()) {
                runCatching { noteDao.searchNotesFtsOnce(ftsTerms, limit = 8) }
                    .getOrDefault(emptyList())
            } else emptyList()
            val notes = if (matchedNotes.isNotEmpty()) matchedNotes else noteDao.observeActiveNotes(8).first()

            val openActions = actionDao.observeOpenActions().first().take(12)
            val projects = max2Dao.getActiveProjects().take(8)
            val clients = max2Dao.getOpenClients().take(8)
            val studyItems = max2Dao.observeAllStudyItems().first().take(8)
            val memoryBlock = if (memoryPaused) {
                ""
            } else if (memoryEngine != null) {
                memoryEngine.buildPromptContextPrefix(workspace.name, q, memoryPaused = false, topK = 8)
            } else {
                val legacy = max2Dao.getActiveMemoriesForWorkspace(workspace.name)
                if (legacy.isNotEmpty()) {
                    "## Approved User Memories (${workspace.label}):\n" +
                        legacy.joinToString("\n") { "- [${it.category}] ${it.content}" }
                } else ""
            }

            val sources = mutableListOf<KnowledgeSourceRef>()
            val ctxBuilder = StringBuilder()

            if (memoryBlock.isNotBlank()) {
                ctxBuilder.appendLine(memoryBlock)
            }
            if (notes.isNotEmpty()) {
                ctxBuilder.appendLine("\n## Idea Vault Notes:")
                notes.forEach { n ->
                    val snip = n.tldr.ifBlank { n.transcriptPlain.take(180) }
                    ctxBuilder.appendLine("- [NOTE:${n.title}] $snip")
                    sources.add(KnowledgeSourceRef("NOTE", n.id, n.title, snip.take(100)))
                }
            }
            if (openActions.isNotEmpty()) {
                ctxBuilder.appendLine("\n## Open Tasks & Reminders:")
                openActions.forEach { a ->
                    val due = a.dueAtMs?.let { TimeFormatters.formatDateTime(it) } ?: "No due date"
                    ctxBuilder.appendLine("- [${a.itemType}] ${a.title} ($due)")
                    sources.add(KnowledgeSourceRef("ACTION", a.id, a.title, due))
                }
            }
            if (projects.isNotEmpty()) {
                ctxBuilder.appendLine("\n## Active Projects:")
                projects.forEach { p ->
                    ctxBuilder.appendLine("- [PROJECT:${p.name}] Objective: ${p.objective}. Blockers: ${p.blockers}. Decisions: ${p.decisions}")
                    sources.add(KnowledgeSourceRef("PROJECT", p.id, p.name, p.objective.take(100)))
                }
            }
            if (clients.isNotEmpty()) {
                ctxBuilder.appendLine("\n## Clients:")
                clients.forEach { c ->
                    ctxBuilder.appendLine("- [CLIENT:${c.clientName}] Status: ${c.status}. Need: ${c.requirement}. Next: ${c.nextAction}")
                    sources.add(KnowledgeSourceRef("CLIENT", c.id, c.clientName, c.requirement.take(100)))
                }
            }
            if (studyItems.isNotEmpty()) {
                ctxBuilder.appendLine("\n## Study Topics:")
                studyItems.forEach { s ->
                    ctxBuilder.appendLine("- [STUDY:${s.subject} / ${s.topic}] Confidence: ${s.confidence}")
                    sources.add(KnowledgeSourceRef("STUDY", s.id, "${s.subject}: ${s.topic}", "Confidence: ${s.confidence}"))
                }
            }

            val answer = generateTextWithFallback(
                systemPrompt = "You are Ask MAX, a personal knowledge assistant. Answer ONLY using the user's actual local records below. " +
                    "Cite matching record names inline (like [Note title] or [Project name]). If nothing matches, state that clearly without hallucinating. ${replyLanguage.instructionHint}",
                userPrompt = "Workspace: ${workspace.label}\nUser question: $q\n\nLocal records:\n$ctxBuilder",
            )
            AskMaxResult(answer = answer, sources = sources.take(8))
        }
    }

    // --- Daily Chief of Staff (Morning Briefing / Evening Shutdown) ---
    suspend fun generateDailyBriefing(
        workspace: WorkspaceMode,
        isEvening: Boolean,
        memoryPaused: Boolean,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val startToday = TimeFormatters.startOfDayMs(now)
            val endToday = TimeFormatters.endOfDayMs(now)
            val actions = actionDao.observeAllActions().first()
            val overdue = actions.filter { !it.isCompleted && it.dueAtMs != null && it.dueAtMs < startToday }
            val dueToday = actions.filter { !it.isCompleted && it.dueAtMs != null && it.dueAtMs in startToday..endToday }
            val completedToday = actions.filter { it.isCompleted && (it.completedAtMs ?: 0L) >= startToday }
            val dueStudy = max2Dao.getDueStudyItems(endToday)
            val openClients = max2Dao.getOpenClients().filter { (it.followUpAtMs ?: Long.MAX_VALUE) <= endToday }
            val modeLabel = if (isEvening) "Evening Shutdown" else "Morning Briefing"
            val memoryBlock = if (memoryPaused) {
                ""
            } else if (memoryEngine != null) {
                memoryEngine.buildPromptContextPrefix(workspace.name, modeLabel, memoryPaused = false, topK = 6)
            } else {
                val legacy = max2Dao.getActiveMemoriesForWorkspace(workspace.name)
                if (legacy.isNotEmpty()) "Active goals/preferences: ${legacy.joinToString("; ") { it.content }}" else ""
            }

            val contextText = buildString {
                appendLine("Date: ${TimeFormatters.formatShortDate(now)} · Workspace: ${workspace.label}")
                appendLine("Overdue tasks (${overdue.size}): ${overdue.joinToString { it.title }.ifBlank { "None" }}")
                appendLine("Due today (${dueToday.size}): ${dueToday.joinToString { it.title }.ifBlank { "None" }}")
                appendLine("Completed today (${completedToday.size}): ${completedToday.joinToString { it.title }.ifBlank { "None" }}")
                appendLine("Study revisions due (${dueStudy.size}): ${dueStudy.joinToString { "${it.subject}: ${it.topic} (${it.confidence})" }.ifBlank { "None" }}")
                appendLine("Client follow-ups due (${openClients.size}): ${openClients.joinToString { "${it.clientName}: ${it.nextAction}" }.ifBlank { "None" }}")
                if (memoryBlock.isNotBlank()) {
                    appendLine(memoryBlock)
                }
            }

            generateTextWithFallback(
                systemPrompt = "You are MAX Daily Chief of Staff in ${workspace.label} mode. Write a calm, crisp $modeLabel under 160 words. " +
                    "Use short bullet points: Top Priorities, Needs Attention, Suggested Next Step. Never claim you already created alarms. ${replyLanguage.instructionHint}",
                userPrompt = contextText,
            )
        }
    }

    // --- MAX Student: Study Package Generator ---
    suspend fun generateStudyPackage(
        sourceText: String,
        subjectHint: String,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ): Result<StudyPackageResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (sourceText.isBlank()) throw IllegalArgumentException("Paste lecture notes or enter a topic first.")
                val schema = Schema.obj(
                    properties = mapOf(
                        "subject" to Schema.string(description = "Course or subject name"),
                        "topic" to Schema.string(description = "Main lecture/topic title"),
                        "summary" to Schema.string(description = "Concise 2-4 sentence summary"),
                        "keyConcepts" to Schema.array(Schema.string(), description = "Up to 6 core concepts/definitions"),
                        "formulas" to Schema.array(Schema.string(), description = "Key formulas or algorithms if applicable"),
                        "flashcards" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "question" to Schema.string(),
                                    "answer" to Schema.string(),
                                )
                            ),
                            description = "3 to 5 active-recall flashcards",
                        ),
                        "revisionQuestions" to Schema.array(Schema.string(), description = "Up to 5 exam-style questions"),
                        "doubts" to Schema.array(Schema.string(), description = "Topics needing clarification or follow-up"),
                    )
                )
                val raw = generateJsonWithFallback(
                    schema = schema,
                    systemPrompt = "You are MAX AI Study Coach. Convert lecture notes or topics into an active-learning study package promoting real understanding, not shortcut copying. ${replyLanguage.instructionHint} Keep JSON keys in English.",
                    userPrompt = "Subject hint: ${subjectHint.ifBlank { "Auto-detect" }}\n\nContent:\n$sourceText",
                )
                val obj = JSONObject(raw)
                val fcArr = obj.optJSONArray("flashcards")
                val cards = (0 until (fcArr?.length() ?: 0)).mapNotNull { i ->
                    val c = fcArr?.optJSONObject(i) ?: return@mapNotNull null
                    val q = c.optString("question").trim()
                    val a = c.optString("answer").trim()
                    if (q.isBlank() || a.isBlank()) null else StudyFlashcard(q, a)
                }
                StudyPackageResult(
                    subject = obj.optString("subject", subjectHint.ifBlank { "General" }).trim(),
                    topic = obj.optString("topic", "Study Package").trim(),
                    summary = obj.optString("summary", "").trim(),
                    keyConcepts = readStringList(obj.optJSONArray("keyConcepts")),
                    formulas = readStringList(obj.optJSONArray("formulas")),
                    flashcards = cards,
                    revisionQuestions = readStringList(obj.optJSONArray("revisionQuestions")),
                    doubts = readStringList(obj.optJSONArray("doubts")),
                )
            }
        }

    // --- MAX Student: Exam Prep Planner ---
    suspend fun generateExamPlan(
        subjects: String,
        daysRemaining: Int,
        hoursPerDay: Float,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (subjects.isBlank()) throw IllegalArgumentException("List at least one subject or syllabus topic.")
                generateTextWithFallback(
                    systemPrompt = "You are MAX Exam Planner. Create a realistic day-by-day active revision schedule using spaced recall and practice quizzes. Clearly note the student approves tasks before adding reminders. ${replyLanguage.instructionHint}",
                    userPrompt = "Subjects/topics: $subjects\nDays until exam: $daysRemaining\nAvailable study hours per day: $hoursPerDay",
                )
            }
        }

    // --- MAX Founder: Client Brief Extractor (requires user confirmation before saving!) ---
    suspend fun extractClientBrief(
        meetingText: String,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ): Result<ExtractedClientBrief> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (meetingText.isBlank()) throw IllegalArgumentException("Paste meeting notes or a voice transcript first.")
                val schema = Schema.obj(
                    properties = mapOf(
                        "clientName" to Schema.string(description = "Client or company name"),
                        "requirement" to Schema.string(description = "Core requested deliverable"),
                        "budgetNote" to Schema.string(description = "Budget explicitly mentioned, or 'Not specified'"),
                        "deadlineText" to Schema.string(description = "Deadline explicitly mentioned, or 'Not specified'"),
                        "concerns" to Schema.string(description = "Risks or concerns raised by the client"),
                        "nextAction" to Schema.string(description = "Recommended follow-up action"),
                    )
                )
                val raw = generateJsonWithFallback(
                    schema = schema,
                    systemPrompt = "Extract factual client meeting details. NEVER invent prices, deadlines, or approvals not present in the notes. ${replyLanguage.instructionHint} Keep JSON keys in English.",
                    userPrompt = meetingText,
                )
                val obj = JSONObject(raw)
                ExtractedClientBrief(
                    clientName = obj.optString("clientName", "New Client").trim(),
                    requirement = obj.optString("requirement", "").trim(),
                    budgetNote = obj.optString("budgetNote", "Not specified").trim(),
                    deadlineText = obj.optString("deadlineText", "Not specified").trim(),
                    concerns = obj.optString("concerns", "").trim(),
                    nextAction = obj.optString("nextAction", "").trim(),
                )
            }
        }

    // --- MAX Founder: Proposal / Follow-up Draft Generator ---
    suspend fun draftClientDocument(
        docType: String,
        client: ClientRecordEntity,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                generateTextWithFallback(
                    systemPrompt = "You are MAX Founder Copilot. Draft a clear, professional $docType using ONLY the provided facts. " +
                        "Mark any missing prices or terms as [USER TO CONFIRM]. Never pretend the message has been sent. ${replyLanguage.instructionHint}",
                    userPrompt = """
                        Client: ${client.clientName}
                        Status: ${client.status}
                        Requirement: ${client.requirement}
                        Budget discussed: ${client.budgetNote.ifBlank { "[USER TO CONFIRM]" }}
                        Concerns: ${client.concerns.ifBlank { "None noted" }}
                        Next action: ${client.nextAction}
                    """.trimIndent(),
                )
            }
        }

    // --- MAX Founder: Customer Discovery Analyzer ---
    suspend fun analyzeCustomerDiscovery(
        interviewNotes: String,
        replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    ): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (interviewNotes.isBlank()) throw IllegalArgumentException("Paste customer interview notes first.")
                generateTextWithFallback(
                    systemPrompt = "You are a startup customer-discovery analyst. Extract repeated customer problems, approximate mention counts, supporting quotes, and open assumptions. Clearly separate direct quotes from AI interpretation. ${replyLanguage.instructionHint}",
                    userPrompt = interviewNotes,
                )
            }
        }

    private fun readStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it)?.trim()?.takeIf { s -> s.isNotBlank() } }
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary timed out; falling back to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary transient failure; falling back to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    companion object {
        private const val TAG = "MaxIntelligenceRepo"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
        )
    }
}
