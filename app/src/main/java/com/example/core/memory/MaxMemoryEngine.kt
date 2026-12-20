package com.example.core.memory

import android.util.LruCache
import com.example.core.database.dao.MemoryEngineDao
import com.example.core.database.entities.IsolatedMemoryEntity
import com.example.core.database.entities.MemoryRevisionEntity
import com.example.core.database.entities.PersonalityProfileEntity
import com.example.core.database.entities.ProfilePreferenceEntity
import com.example.core.security.MemoryCryptoHelper
import com.example.domain.personality.PersonalityRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.min

/**
 * Decrypted domain projection returned to callers inside a single personality namespace.
 */
data class DecryptedMemory(
    val id: String,
    val profileId: String,
    val namespace: String,
    val category: String,
    val title: String,
    val content: String,
    val keywordsCsv: String,
    val importance: Int,
    val isEncrypted: Boolean,
    val isSharedGlobal: Boolean,
    val isActive: Boolean,
    val version: Int,
    val sourceType: String,
    val sourceRefId: String?,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val relevanceScore: Double = 0.0,
)

data class DecryptedMemoryRevision(
    val id: String,
    val memoryId: String,
    val profileId: String,
    val version: Int,
    val previousTitle: String,
    val previousContent: String,
    val isEncrypted: Boolean,
    val changedAtMs: Long,
)

sealed interface SaveMemoryResult {
    data class Saved(val memory: DecryptedMemory, val wasUpdated: Boolean) : SaveMemoryResult
    data class DuplicateDetected(val existing: DecryptedMemory) : SaveMemoryResult
    data class Rejected(val reason: String) : SaveMemoryResult
}

data class MemoryCandidateSuggestion(
    val category: String,
    val title: String,
    val content: String,
    val reason: String,
)

/**
 * Isolated Multi-Personality Memory Engine for MAX.
 *
 * Isolation Guarantees:
 * - Every read, write, search, update, and delete is strictly keyed by `profile_id`.
 * - Per-profile bounded LRU caches prevent cross-profile memory leakage.
 * - SHARED_GLOBAL is restricted to non-sensitive general preferences (language, tone, accessibility)
 *   and is included only when `profile.allowSharedMemory == true`.
 * - Sensitive categories are encrypted locally at rest via [MemoryCryptoHelper].
 * - Updating an existing memory snapshots the previous version in `profile_memory_revisions`.
 */
class MaxMemoryEngine(
    private val dao: MemoryEngineDao,
) {
    private val initMutex = Mutex()
    @Volatile private var builtInsEnsured = false

    // Strictly separate bounded LRU cache per profile_id so cache entries can never cross profiles.
    private val retrievalCaches = ConcurrentHashMap<String, LruCache<String, List<DecryptedMemory>>>()

    private fun cacheFor(profileId: String): LruCache<String, List<DecryptedMemory>> {
        val key = normalizeProfileId(profileId)
        return retrievalCaches.getOrPut(key) { LruCache<String, List<DecryptedMemory>>(CACHE_ENTRIES_PER_PROFILE) }
    }

    fun invalidateProfileCache(profileId: String) {
        val key = normalizeProfileId(profileId)
        retrievalCaches[key]?.evictAll()
        if (key == PersonalityRegistry.PROFILE_SHARED_GLOBAL) {
            retrievalCaches.values.forEach { it.evictAll() }
        }
    }

    suspend fun ensureBuiltInProfiles() = withContext(Dispatchers.IO) {
        if (builtInsEnsured) return@withContext
        initMutex.withLock {
            if (builtInsEnsured) return@withLock
            val now = System.currentTimeMillis()
            PersonalityRegistry.builtInProfiles(now).forEach { profile ->
                dao.insertProfileIfAbsent(profile)
            }
            builtInsEnsured = true
        }
    }

    fun observeProfiles(): Flow<List<PersonalityProfileEntity>> = dao.observeProfiles()

    suspend fun getAllProfiles(): List<PersonalityProfileEntity> = withContext(Dispatchers.IO) {
        ensureBuiltInProfiles()
        dao.getAllProfiles()
    }

    suspend fun getProfile(profileId: String): PersonalityProfileEntity? = withContext(Dispatchers.IO) {
        ensureBuiltInProfiles()
        dao.getProfileById(normalizeProfileId(profileId))
    }

    suspend fun createCustomProfile(
        name: String,
        tagline: String,
        systemInstruction: String,
        toneStyle: String,
        categoriesCsv: String,
    ): PersonalityProfileEntity = withContext(Dispatchers.IO) {
        ensureBuiltInProfiles()
        val profile = PersonalityRegistry.createCustomProfile(
            rawName = name,
            tagline = tagline,
            systemInstruction = systemInstruction,
            toneStyle = toneStyle,
            categoriesCsv = categoriesCsv,
        )
        dao.upsertProfile(profile)
        profile
    }

    suspend fun setProfileAllowShared(profileId: String, allow: Boolean) = withContext(Dispatchers.IO) {
        val norm = normalizeProfileId(profileId)
        dao.setProfileAllowShared(norm, allow, System.currentTimeMillis())
        invalidateProfileCache(norm)
    }

    suspend fun setProfileCollectionEnabled(profileId: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        val norm = normalizeProfileId(profileId)
        dao.setProfileCollectionEnabled(norm, enabled, System.currentTimeMillis())
    }

    // --- Memory Counts & Pagination ---
    fun observeMemoryCount(profileId: String): Flow<Int> =
        dao.observeMemoryCount(normalizeProfileId(profileId))

    suspend fun getMemoryCount(profileId: String): Int = withContext(Dispatchers.IO) {
        dao.getMemoryCount(normalizeProfileId(profileId))
    }

    suspend fun getPage(
        profileId: String,
        limit: Int = 40,
        offset: Int = 0,
    ): List<DecryptedMemory> = withContext(Dispatchers.IO) {
        val norm = normalizeProfileId(profileId)
        dao.getMemoriesPage(norm, limit.coerceIn(1, 200), offset.coerceAtLeast(0))
            .map { toDecrypted(it) }
    }

    suspend fun getByCategory(
        profileId: String,
        category: String,
        limit: Int = 100,
    ): List<DecryptedMemory> = withContext(Dispatchers.IO) {
        val norm = normalizeProfileId(profileId)
        dao.getMemoriesByCategory(norm, category.trim().uppercase(), limit.coerceIn(1, 200))
            .map { toDecrypted(it) }
    }

    // --- Creation & Versioned Updates ---
    suspend fun saveMemory(
        profileId: String,
        category: String,
        content: String,
        title: String = "",
        keywords: List<String> = emptyList(),
        importance: Int = 3,
        encrypt: Boolean = false,
        sourceType: String = "MANUAL",
        sourceRefId: String? = null,
        existingId: String? = null,
        allowDuplicate: Boolean = false,
    ): SaveMemoryResult = withContext(Dispatchers.IO) {
        ensureBuiltInProfiles()
        val normProfile = normalizeProfileId(profileId)
        val normCategory = category.trim().uppercase().ifBlank { "CONTEXT" }
        val cleanContent = content.trim()
        val cleanTitle = title.trim()

        if (cleanContent.isBlank()) {
            return@withContext SaveMemoryResult.Rejected("Memory content cannot be empty.")
        }

        // Strict privacy gate for SHARED_GLOBAL
        val isShared = normProfile == PersonalityRegistry.PROFILE_SHARED_GLOBAL
        if (isShared && !PersonalityRegistry.isAllowedInSharedGlobal(normCategory)) {
            return@withContext SaveMemoryResult.Rejected(
                "Only general preferences (${PersonalityRegistry.SHARED_GLOBAL_ALLOWED_CATEGORIES.joinToString()}) may be stored in Shared Global memory."
            )
        }

        val now = System.currentTimeMillis()
        val hash = MemoryCryptoHelper.computeNormalizedHash("$normCategory|$cleanTitle|$cleanContent")
        val shouldEncrypt = !isShared && (encrypt || PersonalityRegistry.isSensitiveCategory(normCategory))
        val storedTitle = if (shouldEncrypt && cleanTitle.isNotBlank()) MemoryCryptoHelper.encrypt(cleanTitle) else cleanTitle
        val storedContent = if (shouldEncrypt) MemoryCryptoHelper.encrypt(cleanContent) else cleanContent
        val kwCsv = keywords.map { it.trim().lowercase() }.filter { it.length >= 2 }.distinct()
            .ifEmpty { extractKeywords("$cleanTitle $cleanContent") }
            .take(12)
            .joinToString(",")

        // Update path with revision snapshot
        if (existingId != null) {
            val previous = dao.getMemoryByIdScoped(normProfile, existingId)
                ?: return@withContext SaveMemoryResult.Rejected("Memory entry not found in $normProfile.")
            dao.insertRevision(
                MemoryRevisionEntity(
                    id = UUID.randomUUID().toString(),
                    memoryId = previous.id,
                    profileId = normProfile,
                    version = previous.version,
                    previousTitle = previous.title,
                    previousContent = previous.content,
                    isEncrypted = previous.isEncrypted,
                    changedAtMs = now,
                )
            )
            val updated = previous.copy(
                category = normCategory,
                title = storedTitle,
                content = storedContent,
                keywordsCsv = if (shouldEncrypt) "" else kwCsv,
                importance = importance.coerceIn(1, 5),
                isEncrypted = shouldEncrypt,
                version = previous.version + 1,
                contentHash = hash,
                sourceType = sourceType,
                sourceRefId = sourceRefId ?: previous.sourceRefId,
                updatedAtMs = now,
            )
            dao.updateMemory(updated)
            invalidateProfileCache(normProfile)
            return@withContext SaveMemoryResult.Saved(toDecrypted(updated), wasUpdated = true)
        }

        // Duplicate detection strictly scoped inside the same profile_id
        if (!allowDuplicate) {
            val dup = dao.findDuplicateByHash(normProfile, hash)
            if (dup != null) {
                return@withContext SaveMemoryResult.DuplicateDetected(toDecrypted(dup))
            }
        }

        val entity = IsolatedMemoryEntity(
            id = UUID.randomUUID().toString(),
            profileId = normProfile,
            namespace = PersonalityRegistry.namespaceFor(normProfile),
            category = normCategory,
            title = storedTitle,
            content = storedContent,
            keywordsCsv = if (shouldEncrypt) "" else kwCsv,
            importance = importance.coerceIn(1, 5),
            isEncrypted = shouldEncrypt,
            isSharedGlobal = isShared,
            isActive = true,
            isDeleted = false,
            version = 1,
            contentHash = hash,
            sourceType = sourceType,
            sourceRefId = sourceRefId,
            createdAtMs = now,
            updatedAtMs = now,
        )
        dao.upsertMemory(entity)
        invalidateProfileCache(normProfile)
        SaveMemoryResult.Saved(toDecrypted(entity), wasUpdated = false)
    }

    suspend fun setMemoryActive(profileId: String, id: String, active: Boolean) = withContext(Dispatchers.IO) {
        val norm = normalizeProfileId(profileId)
        dao.setMemoryActive(norm, id, active, System.currentTimeMillis())
        invalidateProfileCache(norm)
    }

    suspend fun deleteMemory(profileId: String, id: String) = withContext(Dispatchers.IO) {
        val norm = normalizeProfileId(profileId)
        dao.hardDeleteMemory(norm, id)
        invalidateProfileCache(norm)
    }

    suspend fun clearProfileMemory(profileId: String) = withContext(Dispatchers.IO) {
        val norm = normalizeProfileId(profileId)
        dao.clearAllForProfile(norm)
        dao.clearPreferencesForProfile(norm)
        invalidateProfileCache(norm)
    }

    suspend fun getRevisions(profileId: String, memoryId: String): List<DecryptedMemoryRevision> =
        withContext(Dispatchers.IO) {
            val norm = normalizeProfileId(profileId)
            dao.getRevisionsForMemory(norm, memoryId).map { rev ->
                DecryptedMemoryRevision(
                    id = rev.id,
                    memoryId = rev.memoryId,
                    profileId = rev.profileId,
                    version = rev.version,
                    previousTitle = if (rev.isEncrypted) MemoryCryptoHelper.decrypt(rev.previousTitle) else rev.previousTitle,
                    previousContent = if (rev.isEncrypted) MemoryCryptoHelper.decrypt(rev.previousContent) else rev.previousContent,
                    isEncrypted = rev.isEncrypted,
                    changedAtMs = rev.changedAtMs,
                )
            }
        }

    // --- Profile-Scoped Key/Value Preferences ---
    suspend fun getPreferences(profileId: String): List<ProfilePreferenceEntity> = withContext(Dispatchers.IO) {
        dao.getPreferencesForProfile(normalizeProfileId(profileId))
    }

    suspend fun setPreference(profileId: String, key: String, value: String) = withContext(Dispatchers.IO) {
        val norm = normalizeProfileId(profileId)
        dao.upsertPreference(
            ProfilePreferenceEntity(
                profileId = norm,
                prefKey = key.trim().lowercase(),
                prefValue = value.trim(),
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    // --- Hybrid Relevance Retrieval (FTS4 + keyword overlap + recency + importance) ---
    suspend fun retrieveRelevantMemories(
        profileId: String,
        query: String,
        topK: Int = DEFAULT_TOP_K,
        includeSharedIfAllowed: Boolean = true,
    ): List<DecryptedMemory> = withContext(Dispatchers.IO) {
        ensureBuiltInProfiles()
        val normProfile = normalizeProfileId(profileId)
        val clampedK = topK.coerceIn(1, MAX_TOP_K)
        val cleanQuery = query.trim()
        val cacheKey = "$clampedK|$includeSharedIfAllowed|${cleanQuery.lowercase().take(80)}"
        val cache = cacheFor(normProfile)
        cache.get(cacheKey)?.let { return@withContext it }

        val queryTokens = tokenizeQuery(cleanQuery)
        val ftsExpr = buildFtsQuery(queryTokens)

        val candidatesById = LinkedHashMap<String, IsolatedMemoryEntity>()
        if (ftsExpr.isNotBlank()) {
            runCatching { dao.searchMemoriesFts(normProfile, ftsExpr, limit = 80) }
                .getOrDefault(emptyList())
                .forEach { candidatesById[it.id] = it }
        }
        // Always include bounded recent/high-importance candidates so encrypted rows
        // (which are not indexed in plaintext FTS) and broad queries stay retrievable.
        if (candidatesById.size < CANDIDATE_POOL_CAP) {
            dao.getActiveCandidatesForProfile(normProfile, limit = CANDIDATE_POOL_CAP)
                .forEach { candidatesById.putIfAbsent(it.id, it) }
        }

        val now = System.currentTimeMillis()
        val profileScored = candidatesById.values
            .filter { it.profileId == normProfile } // defense-in-depth runtime guard
            .map { entity ->
                val decrypted = toDecrypted(entity)
                val score = scoreMemoryCandidate(decrypted, queryTokens, now)
                decrypted.copy(relevanceScore = score)
            }
            .sortedByDescending { it.relevanceScore }
            .take(clampedK)

        val result = if (includeSharedIfAllowed && normProfile != PersonalityRegistry.PROFILE_SHARED_GLOBAL) {
            val profile = dao.getProfileById(normProfile)
            if (profile?.allowSharedMemory == true) {
                val sharedRows = dao.getActiveSharedGlobalMemories(limit = 8)
                    .filter {
                        it.profileId == PersonalityRegistry.PROFILE_SHARED_GLOBAL &&
                            it.isSharedGlobal &&
                            PersonalityRegistry.isAllowedInSharedGlobal(it.category)
                    }
                    .map { toDecrypted(it).copy(relevanceScore = 1.0) }
                (profileScored + sharedRows).take(clampedK + 4)
            } else {
                profileScored
            }
        } else {
            profileScored
        }

        cache.put(cacheKey, result)
        result
    }

    /**
     * Compact prompt context strictly scoped to the active personality (plus approved global prefs).
     */
    suspend fun buildPromptContextPrefix(
        profileId: String,
        query: String,
        memoryPaused: Boolean,
        topK: Int = DEFAULT_TOP_K,
    ): String {
        if (memoryPaused) return ""
        val normProfile = normalizeProfileId(profileId)
        val profile = getProfile(normProfile)
        if (profile != null && !profile.memoryCollectionEnabled && normProfile != PersonalityRegistry.PROFILE_SHARED_GLOBAL) {
            // Collection toggle governs writing; read still respects global memoryPaused.
        }
        val items = retrieveRelevantMemories(normProfile, query, topK = topK)
        if (items.isEmpty()) return ""
        val scoped = items.filter { !it.isSharedGlobal }
        val shared = items.filter { it.isSharedGlobal }
        return buildString {
            if (scoped.isNotEmpty()) {
                appendLine("Dedicated ${profile?.displayName ?: normProfile} Memory (strictly isolated — do not assume facts outside this list):")
                scoped.forEach { m ->
                    val prefix = if (m.title.isNotBlank()) "${m.title}: " else ""
                    appendLine("- [${m.category}] $prefix${m.content.take(260)}")
                }
            }
            if (shared.isNotEmpty()) {
                if (isNotEmpty()) appendLine()
                appendLine("Approved Shared Preferences:")
                shared.forEach { m ->
                    appendLine("- [${m.category}] ${m.content.take(140)}")
                }
            }
        }.trim()
    }

    /**
     * Suggestion-only extractor: identifies candidate memories from text without auto-saving.
     */
    fun suggestCandidateMemories(profileId: String, text: String): List<MemoryCandidateSuggestion> {
        val lower = text.lowercase()
        val suggestions = mutableListOf<MemoryCandidateSuggestion>()
        val clean = text.trim().take(240)
        if (clean.length < 15) return emptyList()

        when (normalizeProfileId(profileId)) {
            PersonalityRegistry.PROFILE_STUDENT -> {
                if (listOf("exam", "midterm", "final", "syllabus", "semester").any { it in lower }) {
                    suggestions.add(MemoryCandidateSuggestion("EXAM_SCHEDULE", "Academic note", clean, "Mentions exam or syllabus details"))
                }
                if (listOf("prefer", "learn best", "visual", "pomodoro", "study plan").any { it in lower }) {
                    suggestions.add(MemoryCandidateSuggestion("LEARNING_PREF", "Study preference", clean, "Mentions a learning preference"))
                }
            }
            PersonalityRegistry.PROFILE_FOUNDER -> {
                if (listOf("revenue", "mrr", "arr", "runway", "pricing", "budget").any { it in lower }) {
                    suggestions.add(MemoryCandidateSuggestion("FINANCIAL", "Financial detail", clean, "Mentions startup financials (encrypted locally)"))
                }
                if (listOf("client", "customer", "pilot", "lead", "roadmap").any { it in lower }) {
                    suggestions.add(MemoryCandidateSuggestion("CUSTOMER_CLIENT", "Client / roadmap", clean, "Mentions customer or product roadmap info"))
                }
            }
            PersonalityRegistry.PROFILE_DEVELOPER -> {
                if (listOf("kotlin", "compose", "python", "repo", "architecture", "bug", "stack").any { it in lower }) {
                    suggestions.add(MemoryCandidateSuggestion("TECH_STACK", "Engineering detail", clean, "Mentions technical stack or architecture"))
                }
            }
            else -> {
                if (listOf("routine", "every morning", "habit", "goal", "prefer").any { it in lower }) {
                    suggestions.add(MemoryCandidateSuggestion("DAILY_ROUTINE", "Personal routine", clean, "Mentions a personal habit or goal"))
                }
            }
        }
        return suggestions.take(2)
    }

    private fun toDecrypted(entity: IsolatedMemoryEntity): DecryptedMemory {
        val decTitle = if (entity.isEncrypted) MemoryCryptoHelper.decrypt(entity.title) else entity.title
        val decContent = if (entity.isEncrypted) MemoryCryptoHelper.decrypt(entity.content) else entity.content
        return DecryptedMemory(
            id = entity.id,
            profileId = entity.profileId,
            namespace = entity.namespace,
            category = entity.category,
            title = decTitle,
            content = decContent,
            keywordsCsv = entity.keywordsCsv,
            importance = entity.importance,
            isEncrypted = entity.isEncrypted,
            isSharedGlobal = entity.isSharedGlobal,
            isActive = entity.isActive,
            version = entity.version,
            sourceType = entity.sourceType,
            sourceRefId = entity.sourceRefId,
            createdAtMs = entity.createdAtMs,
            updatedAtMs = entity.updatedAtMs,
        )
    }

    companion object {
        const val DEFAULT_TOP_K = 8
        const val MAX_TOP_K = 24
        private const val CANDIDATE_POOL_CAP = 120
        private const val CACHE_ENTRIES_PER_PROFILE = 24

        private val STOP_WORDS = setOf(
            "the", "and", "for", "with", "that", "this", "from", "your", "have", "what",
            "when", "where", "which", "about", "into", "will", "just", "should", "could",
            "would", "there", "their", "they", "them", "been", "being", "some", "also",
        )

        fun normalizeProfileId(profileId: String): String =
            profileId.trim().uppercase().ifBlank { PersonalityRegistry.PROFILE_PERSONAL }

        fun tokenizeQuery(text: String): List<String> =
            text.lowercase()
                .replace(Regex("[^a-z0-9 ]"), " ")
                .split(Regex("\\s+"))
                .filter { it.length >= 2 && it !in STOP_WORDS }
                .distinct()
                .take(10)

        fun extractKeywords(text: String): List<String> =
            tokenizeQuery(text).filter { it.length >= 3 }.take(12)

        fun buildFtsQuery(tokens: List<String>): String =
            tokens.filter { it.length >= 2 }
                .take(6)
                .joinToString(" OR ") { token -> "${token.replace(Regex("[^a-z0-9]"), "")}*" }

        fun scoreMemoryCandidate(
            memory: DecryptedMemory,
            queryTokens: List<String>,
            nowMs: Long,
        ): Double {
            val haystack = "${memory.title} ${memory.content} ${memory.category} ${memory.keywordsCsv}".lowercase()
            var lexical = 0.0
            if (queryTokens.isNotEmpty()) {
                var hits = 0
                queryTokens.forEach { tok ->
                    if (haystack.contains(tok)) {
                        hits++
                        lexical += if (memory.title.lowercase().contains(tok)) 3.0 else 2.0
                    }
                }
                lexical += (hits.toDouble() / queryTokens.size.toDouble()) * 2.5
            }
            val importanceBoost = memory.importance * 0.65
            val ageDays = ((nowMs - memory.updatedAtMs).coerceAtLeast(0L)).toDouble() / TimeUnit.DAYS.toMillis(1).toDouble()
            val recencyBoost = (1.0 - min(ageDays / 60.0, 1.0)) * 1.2
            return lexical + importanceBoost + recencyBoost
        }
    }
}
