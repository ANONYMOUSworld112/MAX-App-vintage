package com.example.core.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * User-approved Personal Memory (MAX 2.0).
 * Users control scope, pause state, editing, and deletion explicitly.
 */
@Entity(
    tableName = "memory_items",
    indices = [Index(value = ["workspace", "is_active"])]
)
data class MemoryItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workspace") val workspace: String, // PERSONAL, STUDENT, FOUNDER, ALL
    @ColumnInfo(name = "category") val category: String,   // GOAL, PREFERENCE, COMMITMENT, CONTEXT
    @ColumnInfo(name = "content") val content: String,
    @ColumnInfo(name = "source_note_id") val sourceNoteId: String? = null,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

/**
 * Smart Revision & Spaced Repetition tracker (MAX Student).
 */
@Entity(
    tableName = "study_items",
    indices = [Index(value = ["next_review_at_ms"]), Index(value = ["subject"])]
)
data class StudyItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "subject") val subject: String,
    @ColumnInfo(name = "topic") val topic: String,
    @ColumnInfo(name = "summary") val summary: String = "",
    @ColumnInfo(name = "flashcards_json") val flashcardsJson: String = "[]",
    @ColumnInfo(name = "confidence") val confidence: String = "MEDIUM", // WEAK, MEDIUM, STRONG
    @ColumnInfo(name = "review_count") val reviewCount: Int = 0,
    @ColumnInfo(name = "last_reviewed_at_ms") val lastReviewedAtMs: Long? = null,
    @ColumnInfo(name = "next_review_at_ms") val nextReviewAtMs: Long,
    @ColumnInfo(name = "source_note_id") val sourceNoteId: String? = null,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
)

/**
 * Project Manager tracker (MAX Founder / Student projects).
 */
@Entity(
    tableName = "projects",
    indices = [Index(value = ["workspace", "status"])]
)
data class ProjectEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workspace") val workspace: String, // FOUNDER, STUDENT, PERSONAL
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "objective") val objective: String = "",
    @ColumnInfo(name = "status") val status: String = "ACTIVE", // ACTIVE, PAUSED, DONE
    @ColumnInfo(name = "blockers") val blockers: String = "",
    @ColumnInfo(name = "decisions") val decisions: String = "",
    @ColumnInfo(name = "deadline_ms") val deadlineMs: Long? = null,
    @ColumnInfo(name = "source_note_id") val sourceNoteId: String? = null,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)

/**
 * Client & Follow-up CRM record (MAX Founder).
 * Records are strictly user-approved (never auto-created from AI without confirmation).
 */
@Entity(
    tableName = "client_records",
    indices = [Index(value = ["status"]), Index(value = ["follow_up_at_ms"])]
)
data class ClientRecordEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "client_name") val clientName: String,
    @ColumnInfo(name = "requirement") val requirement: String = "",
    @ColumnInfo(name = "budget_note") val budgetNote: String = "",
    @ColumnInfo(name = "concerns") val concerns: String = "",
    @ColumnInfo(name = "next_action") val nextAction: String = "",
    @ColumnInfo(name = "status") val status: String = "LEAD", // LEAD, PROPOSAL, ACTIVE, CLOSED
    @ColumnInfo(name = "follow_up_at_ms") val followUpAtMs: Long? = null,
    @ColumnInfo(name = "last_contact_at_ms") val lastContactAtMs: Long,
    @ColumnInfo(name = "source_note_id") val sourceNoteId: String? = null,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long,
)
