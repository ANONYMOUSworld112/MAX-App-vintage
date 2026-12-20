package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.MaxDatabase
import com.example.core.database.entities.ChatThreadEntity
import com.example.core.memory.MaxMemoryEngine
import com.example.core.memory.SaveMemoryResult
import com.example.domain.personality.PersonalityRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Mandatory acceptance & invariant tests for the MAX Multi-Personality Memory System.
 * Covers all 8 acceptance criteria plus duplicate detection, revision history,
 * custom profile creation, and Room v4 -> v5 migration safety.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MultiPersonalityMemoryTest {

    private lateinit var context: Context
    private lateinit var db: MaxDatabase
    private lateinit var engine: MaxMemoryEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, MaxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = MaxMemoryEngine(db.memoryEngineDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    // Acceptance Test 1: Exam schedule in Student mode unavailable to Founder mode.
    @Test
    fun acceptance1_studentExamSchedule_isUnavailableToFounder() = runBlocking {
        val saved = engine.saveMemory(
            profileId = PersonalityRegistry.PROFILE_STUDENT,
            category = "EXAM_SCHEDULE",
            title = "Operating Systems Final",
            content = "Operating Systems final exam on January 18 at 9:00 AM in Hall B.",
            importance = 5,
        )
        assertTrue(saved is SaveMemoryResult.Saved)

        val studentHits = engine.retrieveRelevantMemories(
            profileId = PersonalityRegistry.PROFILE_STUDENT,
            query = "Operating Systems final exam",
        )
        val founderHits = engine.retrieveRelevantMemories(
            profileId = PersonalityRegistry.PROFILE_FOUNDER,
            query = "Operating Systems final exam",
        )

        assertTrue(studentHits.any { it.content.contains("January 18") })
        assertTrue(founderHits.none { it.content.contains("January 18") })
    }

    // Acceptance Test 2: Startup revenue info in Founder mode unavailable to Student mode.
    @Test
    fun acceptance2_founderRevenue_isUnavailableToStudent() = runBlocking {
        val saved = engine.saveMemory(
            profileId = PersonalityRegistry.PROFILE_FOUNDER,
            category = "FINANCIAL",
            title = "Q4 Revenue Target",
            content = "Startup MRR is $14,500 targeting $25,000 by end of quarter.",
            importance = 5,
        )
        assertTrue(saved is SaveMemoryResult.Saved)
        assertTrue((saved as SaveMemoryResult.Saved).memory.isEncrypted)

        val founderHits = engine.retrieveRelevantMemories(
            profileId = PersonalityRegistry.PROFILE_FOUNDER,
            query = "MRR revenue target",
        )
        val studentHits = engine.retrieveRelevantMemories(
            profileId = PersonalityRegistry.PROFILE_STUDENT,
            query = "MRR revenue target",
        )

        assertTrue(founderHits.any { it.content.contains("$14,500") })
        assertTrue(studentHits.none { it.content.contains("$14,500") })
    }

    // Acceptance Test 3: Repeated personality switching stays isolated without restarting.
    @Test
    fun acceptance3_repeatedProfileSwitching_preservesStrictIsolation() = runBlocking {
        engine.saveMemory(PersonalityRegistry.PROFILE_PERSONAL, "DAILY_ROUTINE", "Morning 6 AM 5km run before breakfast.", title = "Morning Run")
        engine.saveMemory(PersonalityRegistry.PROFILE_STUDENT, "STUDY_PLAN", "Solve 3 graph theory problems every evening.", title = "DSA Plan")
        engine.saveMemory(PersonalityRegistry.PROFILE_FOUNDER, "MILESTONE", "Close 5 beta pilot agreements this month.", title = "Beta Launch")
        engine.saveMemory(PersonalityRegistry.PROFILE_DEVELOPER, "ARCHITECTURE", "Use Room FTS4 with isolated profile_id composite indexes.", title = "DB Design")

        repeat(4) {
            val p = engine.retrieveRelevantMemories(PersonalityRegistry.PROFILE_PERSONAL, "run")
            val s = engine.retrieveRelevantMemories(PersonalityRegistry.PROFILE_STUDENT, "graph theory")
            val f = engine.retrieveRelevantMemories(PersonalityRegistry.PROFILE_FOUNDER, "beta pilot")
            val d = engine.retrieveRelevantMemories(PersonalityRegistry.PROFILE_DEVELOPER, "FTS4Room")

            assertTrue(p.all { it.profileId == PersonalityRegistry.PROFILE_PERSONAL || it.isSharedGlobal })
            assertTrue(s.all { it.profileId == PersonalityRegistry.PROFILE_STUDENT || it.isSharedGlobal })
            assertTrue(f.all { it.profileId == PersonalityRegistry.PROFILE_FOUNDER || it.isSharedGlobal })
            assertTrue(d.all { it.profileId == PersonalityRegistry.PROFILE_DEVELOPER || it.isSharedGlobal })

            assertTrue(p.none { it.content.contains("beta pilot") || it.content.contains("FTS4") })
            assertTrue(s.none { it.content.contains("5km run") || it.content.contains("beta pilot") })
            assertTrue(f.none { it.content.contains("graph theory") || it.content.contains("5km run") })
            assertTrue(d.none { it.content.contains("graph theory") || it.content.contains("5km run") })
        }
    }

    // Acceptance Test 4: Each of the 4 personalities retrieves its own projects accurately.
    @Test
    fun acceptance4_eachPersonality_retrievesOnlyItsOwnProjects() = runBlocking {
        engine.saveMemory(PersonalityRegistry.PROFILE_PERSONAL, "PLAN", "Home solar battery upgrade checklist", title = "Solar Home")
        engine.saveMemory(PersonalityRegistry.PROFILE_STUDENT, "PROJECT", "Compiler Design LL(1) parser capstone", title = "Parser Capstone")
        engine.saveMemory(PersonalityRegistry.PROFILE_FOUNDER, "ROADMAP", "Enterprise billing portal Q1 launch", title = "Billing Portal")
        engine.saveMemory(PersonalityRegistry.PROFILE_DEVELOPER, "SOFTWARE_PROJECT", "Kotlin multiplatform sync engine", title = "KMP Sync")

        val p = engine.retrieveRelevantMemories(PersonalityRegistry.PROFILE_PERSONAL, "project solar")
        val s = engine.retrieveRelevantMemories(PersonalityRegistry.PROFILE_STUDENT, "project parser")
        val f = engine.retrieveRelevantMemories(PersonalityRegistry.PROFILE_FOUNDER, "project billing")
        val d = engine.retrieveRelevantMemories(PersonalityRegistry.PROFILE_DEVELOPER, "project kotlin")

        assertEquals("Solar Home", p.firstOrNull { !it.isSharedGlobal }?.title)
        assertEquals("Parser Capstone", s.firstOrNull { !it.isSharedGlobal }?.title)
        assertEquals("Billing Portal", f.firstOrNull { !it.isSharedGlobal }?.title)
        assertEquals("KMP Sync", d.firstOrNull { !it.isSharedGlobal }?.title)
    }

    // Acceptance Test 5: Deleting a memory removes it permanently from future retrieval & revisions.
    @Test
    fun acceptance5_deleteMemory_removesFromRetrievalAndRevisions() = runBlocking {
        val initial = engine.saveMemory(
            profileId = PersonalityRegistry.PROFILE_STUDENT,
            category = "STUDY_PLAN",
            title = "Temporary Note",
            content = "Revise semaphore starvation before Tuesday lab.",
        ) as SaveMemoryResult.Saved

        val updated = engine.saveMemory(
            profileId = PersonalityRegistry.PROFILE_STUDENT,
            category = "STUDY_PLAN",
            title = "Temporary Note",
            content = "Revise monitors and semaphores before Wednesday lab.",
            existingId = initial.memory.id,
        ) as SaveMemoryResult.Saved
        assertEquals(2, updated.memory.version)
        assertEquals(1, engine.getRevisions(PersonalityRegistry.PROFILE_STUDENT, initial.memory.id).size)

        engine.deleteMemory(PersonalityRegistry.PROFILE_STUDENT, initial.memory.id)

        val afterDelete = engine.retrieveRelevantMemories(PersonalityRegistry.PROFILE_STUDENT, "semaphore")
        assertTrue(afterDelete.none { it.id == initial.memory.id })
        assertTrue(engine.getRevisions(PersonalityRegistry.PROFILE_STUDENT, initial.memory.id).isEmpty())
    }

    // Acceptance Test 6: Shared global preference accessible only when permitted; private categories rejected.
    @Test
    fun acceptance6_sharedGlobalPreference_enforcesConsentAndPrivacyGate() = runBlocking {
        // Private / sensitive category must be REJECTED from SHARED_GLOBAL
        val rejected = engine.saveMemory(
            profileId = PersonalityRegistry.PROFILE_SHARED_GLOBAL,
            category = "FINANCIAL",
            content = "Secret bank balance",
        )
        assertTrue(rejected is SaveMemoryResult.Rejected)

        // General preference is accepted
        val accepted = engine.saveMemory(
            profileId = PersonalityRegistry.PROFILE_SHARED_GLOBAL,
            category = "RESPONSE_STYLE",
            content = "Prefer concise bullet summaries.",
        )
        assertTrue(accepted is SaveMemoryResult.Saved)

        // Accessible in Student when allowSharedMemory == true
        val studentWithShared = engine.retrieveRelevantMemories(PersonalityRegistry.PROFILE_STUDENT, "summaries")
        assertTrue(studentWithShared.any { it.isSharedGlobal && it.content.contains("bullet summaries") })

        // Blocked in Founder once allowSharedMemory is turned OFF
        engine.setProfileAllowShared(PersonalityRegistry.PROFILE_FOUNDER, false)
        val founderWithoutShared = engine.retrieveRelevantMemories(PersonalityRegistry.PROFILE_FOUNDER, "summaries")
        assertTrue(founderWithoutShared.none { it.isSharedGlobal })
    }

    // Acceptance Test 7: Thousands of memories stay responsive with bounded retrieval & top-K caps.
    @Test
    fun acceptance7_largeMemoryDataset_staysResponsiveAndBounded() = runBlocking {
        val now = System.currentTimeMillis()
        val entities = (1..2000).map { idx ->
            com.example.core.database.entities.IsolatedMemoryEntity(
                id = "bulk_dev_$idx",
                profileId = PersonalityRegistry.PROFILE_DEVELOPER,
                namespace = PersonalityRegistry.namespaceFor(PersonalityRegistry.PROFILE_DEVELOPER),
                category = "BUG_SOLUTION",
                title = "Issue #$idx",
                content = if (idx == 1777) "Resolved rare Room FTS4 deadlock using write-ahead logging." else "Routine debug note number $idx about caching and concurrency.",
                keywordsCsv = if (idx == 1777) "room,fts4,deadlock,wal" else "debug,cache,note",
                importance = if (idx == 1777) 5 else 2,
                isEncrypted = false,
                isSharedGlobal = false,
                isActive = true,
                isDeleted = false,
                version = 1,
                contentHash = "hash_$idx",
                sourceType = "MANUAL",
                createdAtMs = now - idx * 1_000L,
                updatedAtMs = now - idx * 1_000L,
            )
        }
        entities.forEach { db.memoryEngineDao().upsertMemory(it) }

        assertEquals(2000, engine.getMemoryCount(PersonalityRegistry.PROFILE_DEVELOPER))
        assertEquals(0, engine.getMemoryCount(PersonalityRegistry.PROFILE_STUDENT))

        val startMs = System.currentTimeMillis()
        val results = engine.retrieveRelevantMemories(
            profileId = PersonalityRegistry.PROFILE_DEVELOPER,
            query = "Room FTS4 deadlock",
            topK = 8,
        )
        val elapsedMs = System.currentTimeMillis() - startMs

        assertTrue("Expected bounded top-K <= 12 results, got ${results.size}", results.size <= 12)
        assertTrue("Expected target memory in top results", results.any { it.id == "bulk_dev_1777" })
        assertTrue("Retrieval took too long: ${elapsedMs}ms", elapsedMs < 3_000L)
    }

    // Acceptance Test 8: Switching profiles never exposes another profile's conversation history.
    @Test
    fun acceptance8_chatThreads_areStrictlyIsolatedByProfile() = runBlocking {
        val now = System.currentTimeMillis()
        db.chatDao().upsertThread(
            ChatThreadEntity(id = "t_student", title = "Exam prep chat", modelId = "gemini-helium", roleName = "TUTOR", profileId = "STUDENT", createdAtMs = now, updatedAtMs = now)
        )
        db.chatDao().upsertThread(
            ChatThreadEntity(id = "t_founder", title = "Investor pitch chat", modelId = "gemini-helium", roleName = "STRATEGIST", profileId = "FOUNDER", createdAtMs = now, updatedAtMs = now)
        )

        val studentThreads = db.chatDao().observeThreadsForProfile("STUDENT").first()
        val founderThreads = db.chatDao().observeThreadsForProfile("FOUNDER").first()
        val personalThreads = db.chatDao().observeThreadsForProfile("PERSONAL").first()

        assertEquals(listOf("t_student"), studentThreads.map { it.id })
        assertEquals(listOf("t_founder"), founderThreads.map { it.id })
        assertTrue(personalThreads.isEmpty())
    }

    // Bonus invariant: duplicate detection and custom extensible personality creation.
    @Test
    fun engine_detectsDuplicatesAndSupportsCustomProfiles() = runBlocking {
        val first = engine.saveMemory(PersonalityRegistry.PROFILE_PERSONAL, "HABIT", "Read 20 pages nightly.")
        val dup = engine.saveMemory(PersonalityRegistry.PROFILE_PERSONAL, "HABIT", "  read   20 pages nightly. ")
        assertTrue(first is SaveMemoryResult.Saved)
        assertTrue(dup is SaveMemoryResult.DuplicateDetected)

        val custom = engine.createCustomProfile(
            name = "Fitness",
            tagline = "Workout & recovery coach",
            systemInstruction = "Help plan progressive strength workouts.",
            toneStyle = "Energizing",
            categoriesCsv = "WORKOUT,NUTRITION,GOAL",
        )
        val savedCustom = engine.saveMemory(custom.id, "WORKOUT", "Monday push day: bench 4x8.")
        assertTrue(savedCustom is SaveMemoryResult.Saved)
        assertTrue(engine.retrieveRelevantMemories(PersonalityRegistry.PROFILE_PERSONAL, "bench").none { it.content.contains("bench 4x8") })
        assertTrue(engine.retrieveRelevantMemories(custom.id, "bench").any { it.content.contains("bench 4x8") })
    }

    // Bonus invariant: MIGRATION_4_5 preserves legacy memories & safely isolates ALL non-preference rows.
    @Test
    fun migration4To5_migratesLegacyMemoriesAndChatThreadsSafely() {
        val dbName = "test_max_v4_to_v5.db"
        context.deleteDatabase(dbName)
        val v4Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE `memory_items` (`id` TEXT NOT NULL PRIMARY KEY, `workspace` TEXT NOT NULL, `category` TEXT NOT NULL, `content` TEXT NOT NULL, `source_note_id` TEXT, `is_active` INTEGER NOT NULL, `created_at_ms` INTEGER NOT NULL, `updated_at_ms` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE `chat_threads` (`id` TEXT NOT NULL PRIMARY KEY, `title` TEXT NOT NULL, `model_id` TEXT NOT NULL, `role_name` TEXT NOT NULL, `created_at_ms` INTEGER NOT NULL, `updated_at_ms` INTEGER NOT NULL)")
                        db.execSQL("INSERT INTO `memory_items` VALUES ('m1', 'STUDENT', 'GOAL', 'Finish DBMS revision', NULL, 1, 100, 100)")
                        db.execSQL("INSERT INTO `memory_items` VALUES ('m2', 'ALL', 'PREFERRED_LANGUAGE', 'Use Telugu for explanations', NULL, 1, 100, 100)")
                        db.execSQL("INSERT INTO `memory_items` VALUES ('m3', 'ALL', 'CONTEXT', 'Private family note', NULL, 1, 100, 100)")
                        db.execSQL("INSERT INTO `chat_threads` VALUES ('c1', 'Old thread', 'gemini-helium', 'COACH', 100, 100)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val writable = v4Helper.writableDatabase
        MaxDatabase.MIGRATION_4_5.migrate(writable)

        writable.query("SELECT id, profile_id, is_shared_global FROM profile_memories ORDER BY id").use { cursor ->
            val map = mutableMapOf<String, Pair<String, Int>>()
            while (cursor.moveToNext()) {
                map[cursor.getString(0)] = cursor.getString(1) to cursor.getInt(2)
            }
            assertEquals("STUDENT" to 0, map["m1"])
            assertEquals("SHARED_GLOBAL" to 1, map["m2"])
            // Non-preference row tagged ALL must NOT leak into SHARED_GLOBAL
            assertEquals("PERSONAL" to 0, map["m3"])
        }
        writable.query("SELECT profile_id FROM chat_threads WHERE id = 'c1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("PERSONAL", cursor.getString(0))
        }
        writable.close()
        v4Helper.close()
        context.deleteDatabase(dbName)
    }
}
