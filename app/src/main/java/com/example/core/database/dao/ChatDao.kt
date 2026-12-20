package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.core.database.entities.ChatMessageEntity
import com.example.core.database.entities.ChatThreadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_threads ORDER BY updated_at_ms DESC LIMIT 50")
    fun observeThreads(): Flow<List<ChatThreadEntity>>

    @Query("SELECT * FROM chat_threads WHERE profile_id = :profileId ORDER BY updated_at_ms DESC LIMIT 50")
    fun observeThreadsForProfile(profileId: String): Flow<List<ChatThreadEntity>>

    @Query("SELECT * FROM chat_threads WHERE profile_id = :profileId ORDER BY updated_at_ms DESC LIMIT 50")
    suspend fun getThreadsForProfileOnce(profileId: String): List<ChatThreadEntity>

    @Query("SELECT * FROM chat_threads WHERE id = :threadId LIMIT 1")
    suspend fun getThreadById(threadId: String): ChatThreadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertThread(thread: ChatThreadEntity)

    @Query("UPDATE chat_threads SET updated_at_ms = :updatedAtMs, model_id = :modelId, role_name = :roleName WHERE id = :threadId")
    suspend fun touchThread(threadId: String, modelId: String, roleName: String, updatedAtMs: Long)

    @Query("DELETE FROM chat_threads WHERE id = :threadId")
    suspend fun deleteThreadById(threadId: String)

    @Query("DELETE FROM chat_threads WHERE profile_id = :profileId")
    suspend fun deleteThreadsForProfile(profileId: String)

    @Query("SELECT * FROM chat_messages WHERE thread_id = :threadId ORDER BY created_at_ms ASC")
    suspend fun getMessagesForThread(threadId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)
}
