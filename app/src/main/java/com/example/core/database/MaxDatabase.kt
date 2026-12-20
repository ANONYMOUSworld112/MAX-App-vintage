package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.database.dao.ActionDao
import com.example.core.database.dao.ChatDao
import com.example.core.database.dao.FocusSessionDao
import com.example.core.database.dao.Max2Dao
import com.example.core.database.dao.MemoryEngineDao
import com.example.core.database.dao.NoteDao
import com.example.core.database.entities.ActionItemEntity
import com.example.core.database.entities.AiSuggestionEntity
import com.example.core.database.entities.AlarmRecordEntity
import com.example.core.database.entities.ChatMessageEntity
import com.example.core.database.entities.ChatThreadEntity
import com.example.core.database.entities.ClientRecordEntity
import com.example.core.database.entities.CompletionHistoryEntity
import com.example.core.database.entities.FocusSessionEntity
import com.example.core.database.entities.IsolatedMemoryEntity
import com.example.core.database.entities.MemoryItemEntity
import com.example.core.database.entities.MemoryRevisionEntity
import com.example.core.database.entities.NoteBookmarkEntity
import com.example.core.database.entities.NoteEntity
import com.example.core.database.entities.NoteFtsEntity
import com.example.core.database.entities.NoteKeyPointEntity
import com.example.core.database.entities.PersonalityProfileEntity
import com.example.core.database.entities.ProfileMemoryFtsEntity
import com.example.core.database.entities.ProfilePreferenceEntity
import com.example.core.database.entities.ProjectEntity
import com.example.core.database.entities.StudyItemEntity

@Database(
    entities = [
        NoteEntity::class,
        NoteFtsEntity::class,
        NoteBookmarkEntity::class,
        NoteKeyPointEntity::class,
        AiSuggestionEntity::class,
        ActionItemEntity::class,
        AlarmRecordEntity::class,
        CompletionHistoryEntity::class,
        MemoryItemEntity::class,
        StudyItemEntity::class,
        ProjectEntity::class,
        ClientRecordEntity::class,
        ChatThreadEntity::class,
        ChatMessageEntity::class,
        PersonalityProfileEntity::class,
        IsolatedMemoryEntity::class,
        MemoryRevisionEntity::class,
        ProfilePreferenceEntity::class,
        ProfileMemoryFtsEntity::class,
        FocusSessionEntity::class,
    ],
    version = 7,
    exportSchema = false,
)
abstract class MaxDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun actionDao(): ActionDao
    abstract fun max2Dao(): Max2Dao
    abstract fun chatDao(): ChatDao
    abstract fun memoryEngineDao(): MemoryEngineDao
    abstract fun focusSessionDao(): FocusSessionDao

    companion object {
        private const val DB_NAME = "max_app_v1.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `memory_items` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `workspace` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `source_note_id` TEXT,
                        `is_active` INTEGER NOT NULL,
                        `created_at_ms` INTEGER NOT NULL,
                        `updated_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_memory_items_workspace_is_active` ON `memory_items` (`workspace`, `is_active`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `study_items` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `subject` TEXT NOT NULL,
                        `topic` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `flashcards_json` TEXT NOT NULL,
                        `confidence` TEXT NOT NULL,
                        `review_count` INTEGER NOT NULL,
                        `last_reviewed_at_ms` INTEGER,
                        `next_review_at_ms` INTEGER NOT NULL,
                        `source_note_id` TEXT,
                        `created_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_items_next_review_at_ms` ON `study_items` (`next_review_at_ms`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_items_subject` ON `study_items` (`subject`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `projects` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `workspace` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `objective` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `blockers` TEXT NOT NULL,
                        `decisions` TEXT NOT NULL,
                        `deadline_ms` INTEGER,
                        `source_note_id` TEXT,
                        `updated_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_projects_workspace_status` ON `projects` (`workspace`, `status`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `client_records` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `client_name` TEXT NOT NULL,
                        `requirement` TEXT NOT NULL,
                        `budget_note` TEXT NOT NULL,
                        `concerns` TEXT NOT NULL,
                        `next_action` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `follow_up_at_ms` INTEGER,
                        `last_contact_at_ms` INTEGER NOT NULL,
                        `source_note_id` TEXT,
                        `updated_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_client_records_status` ON `client_records` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_client_records_follow_up_at_ms` ON `client_records` (`follow_up_at_ms`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chat_threads` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `model_id` TEXT NOT NULL,
                        `role_name` TEXT NOT NULL,
                        `created_at_ms` INTEGER NOT NULL,
                        `updated_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_threads_updated_at_ms` ON `chat_threads` (`updated_at_ms`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chat_messages` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `thread_id` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `citations_json` TEXT NOT NULL,
                        `search_queries_json` TEXT NOT NULL,
                        `model_label` TEXT NOT NULL,
                        `created_at_ms` INTEGER NOT NULL,
                        FOREIGN KEY(`thread_id`) REFERENCES `chat_threads`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_messages_thread_id` ON `chat_messages` (`thread_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_messages_created_at_ms` ON `chat_messages` (`created_at_ms`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `action_items` ADD COLUMN `alert_mode` TEXT NOT NULL DEFAULT 'DEFAULT'")
                db.execSQL("ALTER TABLE `action_items` ADD COLUMN `custom_sound_uri` TEXT")
                db.execSQL("ALTER TABLE `action_items` ADD COLUMN `custom_sound_title` TEXT")
                db.execSQL("ALTER TABLE `action_items` ADD COLUMN `spoken_text` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `memory_profiles` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `display_name` TEXT NOT NULL,
                        `tagline` TEXT NOT NULL,
                        `system_instruction` TEXT NOT NULL,
                        `tone_style` TEXT NOT NULL,
                        `categories_csv` TEXT NOT NULL,
                        `is_built_in` INTEGER NOT NULL,
                        `is_active_enabled` INTEGER NOT NULL,
                        `allow_shared_memory` INTEGER NOT NULL,
                        `memory_collection_enabled` INTEGER NOT NULL,
                        `created_at_ms` INTEGER NOT NULL,
                        `updated_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_memory_profiles_is_active_enabled` ON `memory_profiles` (`is_active_enabled`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `profile_memories` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `profile_id` TEXT NOT NULL,
                        `namespace` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `keywords_csv` TEXT NOT NULL,
                        `importance` INTEGER NOT NULL,
                        `is_encrypted` INTEGER NOT NULL,
                        `is_shared_global` INTEGER NOT NULL,
                        `is_active` INTEGER NOT NULL,
                        `is_deleted` INTEGER NOT NULL,
                        `version` INTEGER NOT NULL,
                        `content_hash` TEXT NOT NULL,
                        `source_type` TEXT NOT NULL,
                        `source_ref_id` TEXT,
                        `created_at_ms` INTEGER NOT NULL,
                        `updated_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_profile_memories_profile_id_is_deleted_is_active_updated_at_ms` ON `profile_memories` (`profile_id`, `is_deleted`, `is_active`, `updated_at_ms`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_profile_memories_profile_id_category` ON `profile_memories` (`profile_id`, `category`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_profile_memories_profile_id_content_hash` ON `profile_memories` (`profile_id`, `content_hash`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_profile_memories_source_ref_id` ON `profile_memories` (`source_ref_id`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `profile_memory_revisions` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `memory_id` TEXT NOT NULL,
                        `profile_id` TEXT NOT NULL,
                        `version` INTEGER NOT NULL,
                        `previous_title` TEXT NOT NULL,
                        `previous_content` TEXT NOT NULL,
                        `is_encrypted` INTEGER NOT NULL,
                        `changed_at_ms` INTEGER NOT NULL,
                        FOREIGN KEY(`memory_id`) REFERENCES `profile_memories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_profile_memory_revisions_memory_id_version` ON `profile_memory_revisions` (`memory_id`, `version`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_profile_memory_revisions_profile_id` ON `profile_memory_revisions` (`profile_id`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `profile_preferences` (
                        `profile_id` TEXT NOT NULL,
                        `pref_key` TEXT NOT NULL,
                        `pref_value` TEXT NOT NULL,
                        `updated_at_ms` INTEGER NOT NULL,
                        PRIMARY KEY(`profile_id`, `pref_key`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_profile_preferences_profile_id` ON `profile_preferences` (`profile_id`)")

                db.execSQL(
                    "CREATE VIRTUAL TABLE IF NOT EXISTS `profile_memories_fts` USING FTS4(" +
                        "`profile_id`, `category`, `title`, `content`, `keywords_csv`, " +
                        "content=`profile_memories`)"
                )

                // Scope existing chat threads to PERSONAL without losing history
                db.execSQL("ALTER TABLE `chat_threads` ADD COLUMN `profile_id` TEXT NOT NULL DEFAULT 'PERSONAL'")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_chat_threads_profile_id_updated_at_ms` ON `chat_threads` (`profile_id`, `updated_at_ms`)")

                // Non-destructive legacy copy: preserve `memory_items` and copy into isolated namespaces.
                // Rows tagged ALL migrate to SHARED_GLOBAL ONLY if their category is non-sensitive;
                // otherwise migrate safely into PERSONAL so no private item leaks globally.
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `profile_memories` (
                        `id`, `profile_id`, `namespace`, `category`, `title`, `content`, `keywords_csv`,
                        `importance`, `is_encrypted`, `is_shared_global`, `is_active`, `is_deleted`,
                        `version`, `content_hash`, `source_type`, `source_ref_id`, `created_at_ms`, `updated_at_ms`
                    )
                    SELECT
                        `id`,
                        CASE
                            WHEN UPPER(`workspace`) = 'ALL' AND UPPER(`category`) IN ('PREFERRED_LANGUAGE','RESPONSE_STYLE','ACCESSIBILITY','INTERACTION_PREF')
                                THEN 'SHARED_GLOBAL'
                            WHEN UPPER(`workspace`) IN ('STUDENT','FOUNDER','PERSONAL','DEVELOPER')
                                THEN UPPER(`workspace`)
                            ELSE 'PERSONAL'
                        END,
                        CASE
                            WHEN UPPER(`workspace`) = 'ALL' AND UPPER(`category`) IN ('PREFERRED_LANGUAGE','RESPONSE_STYLE','ACCESSIBILITY','INTERACTION_PREF')
                                THEN 'max_mem_shared_global'
                            WHEN UPPER(`workspace`) IN ('STUDENT','FOUNDER','PERSONAL','DEVELOPER')
                                THEN 'max_mem_' || LOWER(`workspace`)
                            ELSE 'max_mem_personal'
                        END,
                        UPPER(`category`),
                        '',
                        `content`,
                        '',
                        3,
                        0,
                        CASE
                            WHEN UPPER(`workspace`) = 'ALL' AND UPPER(`category`) IN ('PREFERRED_LANGUAGE','RESPONSE_STYLE','ACCESSIBILITY','INTERACTION_PREF')
                                THEN 1
                            ELSE 0
                        END,
                        `is_active`,
                        0,
                        1,
                        '',
                        CASE WHEN `source_note_id` IS NOT NULL THEN 'VAULT_NOTE' ELSE 'LEGACY_MIGRATION' END,
                        `source_note_id`,
                        `created_at_ms`,
                        `updated_at_ms`
                    FROM `memory_items`
                    """.trimIndent()
                )

                // Populate FTS4 index for migrated rows
                db.execSQL("INSERT INTO `profile_memories_fts`(`profile_memories_fts`) VALUES('rebuild')")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `focus_sessions` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `linked_type` TEXT NOT NULL,
                        `linked_id` TEXT,
                        `workspace_mode` TEXT NOT NULL,
                        `duration_minutes` INTEGER NOT NULL,
                        `actual_seconds` INTEGER NOT NULL,
                        `was_completed` INTEGER NOT NULL,
                        `completed_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_completed_at_ms` ON `focus_sessions` (`completed_at_ms`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_linked_type_linked_id` ON `focus_sessions` (`linked_type`, `linked_id`)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `action_items` ADD COLUMN `subtasks_json` TEXT NOT NULL DEFAULT '[]'")
            }
        }

        @Volatile
        private var INSTANCE: MaxDatabase? = null

        fun getInstance(context: Context): MaxDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MaxDatabase::class.java,
                    DB_NAME,
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
