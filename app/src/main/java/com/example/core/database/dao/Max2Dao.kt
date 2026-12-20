package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.core.database.entities.ClientRecordEntity
import com.example.core.database.entities.MemoryItemEntity
import com.example.core.database.entities.ProjectEntity
import com.example.core.database.entities.StudyItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface Max2Dao {
    // --- Personal Memory ---
    @Query("SELECT * FROM memory_items ORDER BY is_active DESC, updated_at_ms DESC")
    fun observeAllMemories(): Flow<List<MemoryItemEntity>>

    @Query("SELECT * FROM memory_items WHERE is_active = 1 AND (workspace = :workspace OR workspace = 'ALL') ORDER BY updated_at_ms DESC")
    suspend fun getActiveMemoriesForWorkspace(workspace: String): List<MemoryItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(item: MemoryItemEntity)

    @Query("UPDATE memory_items SET is_active = :active, updated_at_ms = :nowMs WHERE id = :id")
    suspend fun setMemoryActive(id: String, active: Boolean, nowMs: Long)

    @Query("DELETE FROM memory_items WHERE id = :id")
    suspend fun deleteMemoryById(id: String)

    // --- Smart Revision / Study Items ---
    @Query("SELECT * FROM study_items ORDER BY next_review_at_ms ASC")
    fun observeAllStudyItems(): Flow<List<StudyItemEntity>>

    @Query("SELECT * FROM study_items WHERE next_review_at_ms <= :beforeMs ORDER BY next_review_at_ms ASC")
    suspend fun getDueStudyItems(beforeMs: Long): List<StudyItemEntity>

    @Query("SELECT * FROM study_items WHERE next_review_at_ms <= :beforeMs ORDER BY next_review_at_ms ASC")
    fun observeDueStudyItems(beforeMs: Long): Flow<List<StudyItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyItem(item: StudyItemEntity)

    @Query("UPDATE study_items SET confidence = :confidence, review_count = review_count + 1, last_reviewed_at_ms = :nowMs, next_review_at_ms = :nextReviewMs WHERE id = :id")
    suspend fun recordStudyReview(id: String, confidence: String, nowMs: Long, nextReviewMs: Long)

    @Query("DELETE FROM study_items WHERE id = :id")
    suspend fun deleteStudyItemById(id: String)

    // --- Projects ---
    @Query("SELECT * FROM projects ORDER BY updated_at_ms DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE status = 'ACTIVE' ORDER BY updated_at_ms DESC")
    suspend fun getActiveProjects(): List<ProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)

    // --- Clients & Follow-ups ---
    @Query("SELECT * FROM client_records ORDER BY COALESCE(follow_up_at_ms, 9223372036854775807) ASC, updated_at_ms DESC")
    fun observeAllClients(): Flow<List<ClientRecordEntity>>

    @Query("SELECT * FROM client_records WHERE status != 'CLOSED' ORDER BY COALESCE(follow_up_at_ms, 9223372036854775807) ASC")
    suspend fun getOpenClients(): List<ClientRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClient(client: ClientRecordEntity)

    @Query("DELETE FROM client_records WHERE id = :id")
    suspend fun deleteClientById(id: String)
}
