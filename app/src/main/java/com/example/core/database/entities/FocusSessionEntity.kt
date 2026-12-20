package com.example.core.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "focus_sessions",
    indices = [
        Index(value = ["completed_at_ms"]),
        Index(value = ["linked_type", "linked_id"]),
    ],
)
data class FocusSessionEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    @ColumnInfo(name = "linked_type")
    val linkedType: String, // "TASK", "STUDY", "STANDALONE"
    @ColumnInfo(name = "linked_id")
    val linkedId: String? = null,
    @ColumnInfo(name = "workspace_mode")
    val workspaceMode: String = "PERSONAL",
    @ColumnInfo(name = "duration_minutes")
    val durationMinutes: Int,
    @ColumnInfo(name = "actual_seconds")
    val actualSeconds: Int,
    @ColumnInfo(name = "was_completed")
    val wasCompleted: Boolean,
    @ColumnInfo(name = "completed_at_ms")
    val completedAtMs: Long,
)
