package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.database.entities.IsolatedMemoryEntity
import com.example.core.database.entities.MemoryRevisionEntity
import com.example.core.database.entities.PersonalityProfileEntity
import com.example.core.database.entities.ProfilePreferenceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryEngineDao {
    // --- Personality Profiles ---
    @Query("SELECT * FROM memory_profiles WHERE is_active_enabled = 1 ORDER BY is_built_in DESC, display_name ASC")
    fun observeProfiles(): Flow<List<PersonalityProfileEntity>>

    @Query("SELECT * FROM memory_profiles WHERE is_active_enabled = 1 ORDER BY is_built_in DESC, display_name ASC")
    suspend fun getAllProfiles(): List<PersonalityProfileEntity>

    @Query("SELECT * FROM memory_profiles WHERE id = :profileId LIMIT 1")
    suspend fun getProfileById(profileId: String): PersonalityProfileEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProfileIfAbsent(profile: PersonalityProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PersonalityProfileEntity)

    @Query("UPDATE memory_profiles SET allow_shared_memory = :allow, updated_at_ms = :nowMs WHERE id = :profileId")
    suspend fun setProfileAllowShared(profileId: String, allow: Boolean, nowMs: Long)

    @Query("UPDATE memory_profiles SET memory_collection_enabled = :enabled, updated_at_ms = :nowMs WHERE id = :profileId")
    suspend fun setProfileCollectionEnabled(profileId: String, enabled: Boolean, nowMs: Long)

    // --- Strictly Isolated Profile Memories ---
    @Query("SELECT COUNT(*) FROM profile_memories WHERE profile_id = :profileId AND is_deleted = 0")
    fun observeMemoryCount(profileId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM profile_memories WHERE profile_id = :profileId AND is_deleted = 0")
    suspend fun getMemoryCount(profileId: String): Int

    @Query(
        """
        SELECT * FROM profile_memories
        WHERE profile_id = :profileId AND is_deleted = 0
        ORDER BY is_active DESC, importance DESC, updated_at_ms DESC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun getMemoriesPage(profileId: String, limit: Int, offset: Int): List<IsolatedMemoryEntity>

    @Query(
        """
        SELECT * FROM profile_memories
        WHERE profile_id = :profileId AND is_deleted = 0
        ORDER BY is_active DESC, updated_at_ms DESC
        LIMIT :limit
        """
    )
    fun observeMemoriesForProfile(profileId: String, limit: Int = 100): Flow<List<IsolatedMemoryEntity>>

    @Query(
        """
        SELECT * FROM profile_memories
        WHERE profile_id = :profileId AND category = :category AND is_deleted = 0
        ORDER BY is_active DESC, updated_at_ms DESC
        LIMIT :limit
        """
    )
    suspend fun getMemoriesByCategory(profileId: String, category: String, limit: Int = 100): List<IsolatedMemoryEntity>

    @Query(
        """
        SELECT * FROM profile_memories
        WHERE profile_id = :profileId AND is_deleted = 0 AND is_active = 1
        ORDER BY importance DESC, updated_at_ms DESC
        LIMIT :limit
        """
    )
    suspend fun getActiveCandidatesForProfile(profileId: String, limit: Int = 120): List<IsolatedMemoryEntity>

    /**
     * Strictly scoped FTS4 search inside a single profile_id namespace.
     */
    @Query(
        """
        SELECT m.* FROM profile_memories m
        INNER JOIN profile_memories_fts f ON m.rowid = f.rowid
        WHERE m.profile_id = :profileId
          AND m.is_deleted = 0
          AND m.is_active = 1
          AND profile_memories_fts MATCH :ftsQuery
        ORDER BY m.importance DESC, m.updated_at_ms DESC
        LIMIT :limit
        """
    )
    suspend fun searchMemoriesFts(profileId: String, ftsQuery: String, limit: Int = 80): List<IsolatedMemoryEntity>

    /**
     * Strictly scoped Shared Global layer query: ONLY explicitly shared non-deleted active rows.
     */
    @Query(
        """
        SELECT * FROM profile_memories
        WHERE profile_id = 'SHARED_GLOBAL'
          AND is_shared_global = 1
          AND is_deleted = 0
          AND is_active = 1
        ORDER BY importance DESC, updated_at_ms DESC
        LIMIT :limit
        """
    )
    suspend fun getActiveSharedGlobalMemories(limit: Int = 20): List<IsolatedMemoryEntity>

    @Query("SELECT * FROM profile_memories WHERE id = :id AND profile_id = :profileId LIMIT 1")
    suspend fun getMemoryByIdScoped(profileId: String, id: String): IsolatedMemoryEntity?

    @Query("SELECT * FROM profile_memories WHERE profile_id = :profileId AND content_hash = :hash AND is_deleted = 0 LIMIT 1")
    suspend fun findDuplicateByHash(profileId: String, hash: String): IsolatedMemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(memory: IsolatedMemoryEntity)

    @Update
    suspend fun updateMemory(memory: IsolatedMemoryEntity)

    @Query("UPDATE profile_memories SET is_active = :active, updated_at_ms = :nowMs WHERE id = :id AND profile_id = :profileId")
    suspend fun setMemoryActive(profileId: String, id: String, active: Boolean, nowMs: Long)

    @Query("DELETE FROM profile_memories WHERE id = :id AND profile_id = :profileId")
    suspend fun hardDeleteMemory(profileId: String, id: String)

    @Query("DELETE FROM profile_memories WHERE profile_id = :profileId")
    suspend fun clearAllForProfile(profileId: String)

    // --- Revision History ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRevision(revision: MemoryRevisionEntity)

    @Query("SELECT * FROM profile_memory_revisions WHERE memory_id = :memoryId AND profile_id = :profileId ORDER BY version DESC")
    suspend fun getRevisionsForMemory(profileId: String, memoryId: String): List<MemoryRevisionEntity>

    // --- Profile-Scoped Preferences ---
    @Query("SELECT * FROM profile_preferences WHERE profile_id = :profileId")
    suspend fun getPreferencesForProfile(profileId: String): List<ProfilePreferenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreference(pref: ProfilePreferenceEntity)

    @Query("DELETE FROM profile_preferences WHERE profile_id = :profileId")
    suspend fun clearPreferencesForProfile(profileId: String)

    // --- One-time Legacy Table Reader for Safe Migration/Sync ---
    @Query("SELECT COUNT(*) FROM profile_memories")
    suspend fun getTotalMemoryRows(): Int
}
