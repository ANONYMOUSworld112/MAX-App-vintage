package com.example.core.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "chat_threads",
    indices = [
        Index(value = ["updated_at_ms"]),
        Index(value = ["profile_id", "updated_at_ms"]),
    ],
)
data class ChatThreadEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "model_id") val modelId: String,
    @ColumnInfo(name = "role_name") val roleName: String,
    @ColumnInfo(name = "profile_id") val profileId: String = "PERSONAL",
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatThreadEntity::class,
            parentColumns = ["id"],
            childColumns = ["thread_id"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["thread_id"]), Index(value = ["created_at_ms"])],
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "thread_id") val threadId: String,
    @ColumnInfo(name = "role") val role: String, // "user" or "model"
    @ColumnInfo(name = "text") val text: String,
    @ColumnInfo(name = "citations_json") val citationsJson: String = "[]",
    @ColumnInfo(name = "search_queries_json") val searchQueriesJson: String = "[]",
    @ColumnInfo(name = "model_label") val modelLabel: String = "",
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
)
