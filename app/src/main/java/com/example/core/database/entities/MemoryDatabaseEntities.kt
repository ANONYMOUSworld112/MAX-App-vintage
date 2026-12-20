package com.example.core.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Dynamic, extensible personality profile registry.
 * Allows adding new personalities without rewriting the memory engine.
 */
@Entity(
    tableName = "memory_profiles",
    indices = [Index(value = ["is_active_enabled"])],
)
data class PersonalityProfileEntity(
    @PrimaryKey val id: String, // e.g., STUDENT, FOUNDER, PERSONAL, DEVELOPER, or custom slug
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "tagline") val tagline: String,
    @ColumnInfo(name = "system_instruction") val systemInstruction: String,
    @ColumnInfo(name = "tone_style") val toneStyle: String,
    @ColumnInfo(name = "categories_csv") val categoriesCsv: String,
    @ColumnInfo(name = "is_built_in") val isBuiltIn: Boolean = false,
    @ColumnInfo(name = "is_active_enabled") val isActiveEnabled: Boolean = true,
    @ColumnInfo(name = "allow_shared_memory") val allowSharedMemory: Boolean = true,
    @ColumnInfo(name = "memory_collection_enabled") val memoryCollectionEnabled: Boolean = true,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

/**
 * Strictly isolated memory entry belonging to exactly one personality namespace
 * (or the explicit, non-sensitive SHARED_GLOBAL preference layer).
 */
@Entity(
    tableName = "profile_memories",
    indices = [
        Index(value = ["profile_id", "is_deleted", "is_active", "updated_at_ms"]),
        Index(value = ["profile_id", "category"]),
        Index(value = ["profile_id", "content_hash"]),
        Index(value = ["source_ref_id"]),
    ],
)
data class IsolatedMemoryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "profile_id") val profileId: String, // STUDENT, FOUNDER, PERSONAL, DEVELOPER, SHARED_GLOBAL, custom
    @ColumnInfo(name = "namespace") val namespace: String,   // Logical DB namespace, e.g. max_mem_student
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "title") val title: String = "",
    @ColumnInfo(name = "content") val content: String,
    @ColumnInfo(name = "keywords_csv") val keywordsCsv: String = "",
    @ColumnInfo(name = "importance") val importance: Int = 3, // 1..5
    @ColumnInfo(name = "is_encrypted") val isEncrypted: Boolean = false,
    @ColumnInfo(name = "is_shared_global") val isSharedGlobal: Boolean = false,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "version") val version: Int = 1,
    @ColumnInfo(name = "content_hash") val contentHash: String = "",
    @ColumnInfo(name = "source_type") val sourceType: String = "MANUAL", // MANUAL, CHAT, VOICE, VAULT_NOTE, ACTION
    @ColumnInfo(name = "source_ref_id") val sourceRefId: String? = null,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

/**
 * Historical version snapshot preserved when an existing memory or decision is updated.
 */
@Entity(
    tableName = "profile_memory_revisions",
    foreignKeys = [
        ForeignKey(
            entity = IsolatedMemoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["memory_id"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index(value = ["memory_id", "version"]),
        Index(value = ["profile_id"]),
    ],
)
data class MemoryRevisionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "memory_id") val memoryId: String,
    @ColumnInfo(name = "profile_id") val profileId: String,
    @ColumnInfo(name = "version") val version: Int,
    @ColumnInfo(name = "previous_title") val previousTitle: String,
    @ColumnInfo(name = "previous_content") val previousContent: String,
    @ColumnInfo(name = "is_encrypted") val isEncrypted: Boolean = false,
    @ColumnInfo(name = "changed_at_ms") val changedAtMs: Long,
)

/**
 * Per-personality key/value preferences isolated by profile_id.
 */
@Entity(
    tableName = "profile_preferences",
    primaryKeys = ["profile_id", "pref_key"],
    indices = [Index(value = ["profile_id"])],
)
data class ProfilePreferenceEntity(
    @ColumnInfo(name = "profile_id") val profileId: String,
    @ColumnInfo(name = "pref_key") val prefKey: String,
    @ColumnInfo(name = "pref_value") val prefValue: String,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

/**
 * External FTS4 index for fast keyword search across thousands of profile memories.
 * Maintained atomically alongside profile_memories writes and deletes.
 */
@Fts4(contentEntity = IsolatedMemoryEntity::class)
@Entity(tableName = "profile_memories_fts")
data class ProfileMemoryFtsEntity(
    @ColumnInfo(name = "profile_id") val profileId: String,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "content") val content: String,
    @ColumnInfo(name = "keywords_csv") val keywordsCsv: String,
)
