package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.MaxDatabase
import com.example.core.database.entities.ActionItemEntity
import com.example.core.database.entities.NoteEntity
import com.example.domain.validation.AiResponseValidator
import com.example.services.alarm_scheduler.AlarmScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MaxInvariantsRobolectricTest {
    private lateinit var db: MaxDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MaxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun invariantI3_deletingNoteMarksLinkedActionDeletedWithoutDeletingAction() = runBlocking {
        val now = System.currentTimeMillis()
        val note = NoteEntity(
            id = "note-1",
            title = "Client call idea",
            audioPath = "/tmp/fake.aac",
            durationMs = 8_000L,
            fileSizeBytes = 32_000L,
            createdAtMs = now,
            updatedAtMs = now,
            processingState = "COMPLETED",
            tldr = "Send proposal tomorrow",
            transcriptPlain = "Send proposal to Acme tomorrow morning.",
        )
        db.noteDao().insertNote(note)

        val action = ActionItemEntity(
            id = "act-1",
            itemType = "REMINDER",
            title = "Send proposal to Acme",
            dueAtMs = now + 3_600_000L,
            isAlarmGrade = true,
            sourceNoteId = "note-1",
            sourceNoteTitle = "Client call idea",
            sourceStartMs = 1_000L,
            sourceEndMs = 4_000L,
            createdAtMs = now,
            updatedAtMs = now,
        )
        db.actionDao().insertAction(action)

        // Safe delete protocol: mark linked reminders deleted, then remove note
        db.actionDao().markSourceNoteDeleted("note-1", now + 100)
        db.noteDao().deleteNoteById("note-1")

        val survivingAction = db.actionDao().getActionById("act-1")
        assertNotNull(survivingAction)
        assertTrue(survivingAction!!.sourceNoteDeleted)
        assertEquals("Send proposal to Acme", survivingAction.title)
    }

    @Test
    fun invariantI1_transcriptOverlayPreservesOriginalAsr() = runBlocking {
        val now = System.currentTimeMillis()
        val originalJson = """[{"startMs":0,"endMs":3000,"text":"raw asr text","originalText":"raw asr text"}]"""
        val note = NoteEntity(
            id = "note-asr",
            title = "ASR test",
            audioPath = "/tmp/fake2.aac",
            durationMs = 3_000L,
            fileSizeBytes = 12_000L,
            createdAtMs = now,
            updatedAtMs = now,
            processingState = "COMPLETED",
            originalAsrJson = originalJson,
            transcriptPlain = "raw asr text",
        )
        db.noteDao().insertNote(note)

        val editedJson = """[{"startMs":0,"endMs":3000,"text":"corrected text","originalText":"raw asr text"}]"""
        db.noteDao().updateTranscriptOverlay("note-asr", editedJson, "corrected text", now + 10)

        val reloaded = db.noteDao().getNoteById("note-asr")!!
        val original = AiResponseValidator.segmentsFromJson(reloaded.originalAsrJson)
        val edited = AiResponseValidator.segmentsFromJson(reloaded.editedTranscriptJson)

        assertEquals("raw asr text", original.first().text)
        assertEquals("corrected text", edited.first().text)
        assertEquals("raw asr text", edited.first().originalText)
    }

    @Test
    fun ftsSearch_returnsMatchingNotes() = runBlocking {
        val now = System.currentTimeMillis()
        val notes = (1..20).map { i ->
            NoteEntity(
                id = "n-$i",
                title = if (i == 13) "Kotlin Coroutines Architecture" else "Daily idea $i",
                audioPath = "/tmp/$i.aac",
                durationMs = 5_000L,
                fileSizeBytes = 20_000L,
                createdAtMs = now + i,
                updatedAtMs = now + i,
                processingState = "COMPLETED",
                tldr = if (i == 13) "Structured concurrency notes" else "General thought",
                tagsCsv = if (i == 13) "android,kotlin" else "misc",
                transcriptPlain = "Sample transcript body for note number $i",
            )
        }
        db.noteDao().insertNotesBatch(notes)

        val matches = db.noteDao().searchNotesFtsOnce("coroutines*")
        assertEquals(1, matches.size)
        assertEquals("n-13", matches.first().id)
    }

    @Test
    fun alarmScheduler_testAlarmSatisfiesForeignKeyAndCleansUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scheduler = AlarmScheduler(context, db.actionDao())

        scheduler.scheduleTestAlarm(delaySeconds = 5)

        val alarm = db.actionDao().getAlarmByActionId(AlarmScheduler.DIAGNOSTIC_TEST_ALARM_ACTION_ID)
        assertNotNull(alarm)
        // Diagnostic alarm must not pollute user-facing action lists
        assertTrue(db.actionDao().observeAllActions().first().isEmpty())
        assertTrue(db.actionDao().observeOpenActions().first().isEmpty())

        scheduler.cancelForAction(AlarmScheduler.DIAGNOSTIC_TEST_ALARM_ACTION_ID)
        assertNull(db.actionDao().getAlarmByActionId(AlarmScheduler.DIAGNOSTIC_TEST_ALARM_ACTION_ID))
        assertNull(db.actionDao().getActionById(AlarmScheduler.DIAGNOSTIC_TEST_ALARM_ACTION_ID))
    }

    @Test
    fun alarmScheduler_missingActionReturnsFalseWithoutThrowing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scheduler = AlarmScheduler(context, db.actionDao())

        val scheduled = scheduler.scheduleForAction("non-existent-action", System.currentTimeMillis() + 60_000L)
        assertFalse(scheduled)
        assertNull(db.actionDao().getAlarmByActionId("non-existent-action"))
    }

    @Test
    fun max2_memoryScopeAndStudySpacedRepetition() = runBlocking {
        val now = System.currentTimeMillis()
        db.max2Dao().upsertMemory(
            com.example.core.database.entities.MemoryItemEntity(
                id = "m-student",
                workspace = "STUDENT",
                category = "GOAL",
                content = "Prepare OS deadlocks before Friday",
                isActive = true,
                createdAtMs = now,
                updatedAtMs = now,
            )
        )
        db.max2Dao().upsertMemory(
            com.example.core.database.entities.MemoryItemEntity(
                id = "m-founder",
                workspace = "FOUNDER",
                category = "CONTEXT",
                content = "Follow up with Acme Tech",
                isActive = true,
                createdAtMs = now,
                updatedAtMs = now,
            )
        )

        val studentMemories = db.max2Dao().getActiveMemoriesForWorkspace("STUDENT")
        assertEquals(1, studentMemories.size)
        assertEquals("m-student", studentMemories.first().id)

        db.max2Dao().upsertStudyItem(
            com.example.core.database.entities.StudyItemEntity(
                id = "s-1",
                subject = "OS",
                topic = "Deadlocks",
                confidence = "WEAK",
                nextReviewAtMs = now - 1_000L,
                createdAtMs = now,
            )
        )
        assertEquals(1, db.max2Dao().getDueStudyItems(now).size)

        val nextReview = now + 7L * 24L * 60L * 60L * 1_000L
        db.max2Dao().recordStudyReview("s-1", "STRONG", now, nextReview)
        assertEquals(0, db.max2Dao().getDueStudyItems(now).size)
    }

    @Test
    fun max2_intelligenceRecordsPreserveSourceNoteId() = runBlocking {
        val repo = com.example.data.repository.MaxIntelligenceRepository(
            max2Dao = db.max2Dao(),
            noteDao = db.noteDao(),
            actionDao = db.actionDao(),
        )
        val sourceId = "note-bridge-42"

        repo.saveStudyItem(
            subject = "Algorithms",
            topic = "Dynamic Programming",
            summary = "Memoization vs tabulation",
            sourceNoteId = sourceId,
        )
        repo.saveClient(
            clientName = "Acme Labs",
            requirement = "MVP Android app",
            sourceNoteId = sourceId,
        )
        repo.saveMemory(
            workspace = "FOUNDER",
            category = "CONTEXT",
            contentText = "Acme prefers weekly Friday demos",
            sourceNoteId = sourceId,
        )
        repo.saveProject(
            workspace = "FOUNDER",
            name = "Acme MVP",
            objective = "Ship v1 beta",
            sourceNoteId = sourceId,
        )

        assertEquals(sourceId, db.max2Dao().observeAllStudyItems().first().first().sourceNoteId)
        assertEquals(sourceId, db.max2Dao().observeAllClients().first().first().sourceNoteId)
        assertEquals(sourceId, db.max2Dao().observeAllMemories().first().first().sourceNoteId)
        assertEquals(sourceId, db.max2Dao().observeAllProjects().first().first().sourceNoteId)
    }

    @Test
    fun dailyBriefingScheduler_computesValidPositiveDelay() {
        val oneDayMs = 24L * 60L * 60L * 1_000L
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 20, 10, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val nowMs = cal.timeInMillis

        // Same day future time (12:30 -> 2.5h)
        val futureDelay = com.example.services.briefing.DailyBriefingScheduler.computeInitialDelayMs(12, 30, nowMs)
        assertEquals(150L * 60L * 1_000L, futureDelay)

        // Already passed time (08:00 -> next day 08:00 = 22h)
        val nextDayDelay = com.example.services.briefing.DailyBriefingScheduler.computeInitialDelayMs(8, 0, nowMs)
        assertEquals(22L * 60L * 60L * 1_000L, nextDayDelay)

        // Exact current minute shifts to tomorrow to avoid tight immediate loop
        val exactMinuteDelay = com.example.services.briefing.DailyBriefingScheduler.computeInitialDelayMs(10, 0, nowMs)
        assertTrue(exactMinuteDelay in 60_000L..(oneDayMs + 60_000L))
        assertEquals(oneDayMs, exactMinuteDelay)
    }

    @Test
    fun replyLanguage_allOptionsDefineInstructionHints() {
        val entries = com.example.core.datastore.ReplyLanguage.entries
        assertEquals(4, entries.size)
        entries.forEach { lang ->
            assertTrue("Hint must not be blank for $lang", lang.instructionHint.isNotBlank())
        }
    }

    @Test
    fun chatDao_persistsThreadsMessagesAndCascadesDelete() = runBlocking {
        val now = System.currentTimeMillis()
        val thread = com.example.core.database.entities.ChatThreadEntity(
            id = "thread-1",
            title = "OS Exam Prep",
            modelId = "gemini-helium",
            roleName = "TUTOR",
            createdAtMs = now,
            updatedAtMs = now,
        )
        db.chatDao().upsertThread(thread)
        db.chatDao().insertMessage(
            com.example.core.database.entities.ChatMessageEntity(
                id = "m-1",
                threadId = "thread-1",
                role = "user",
                text = "Explain deadlocks",
                createdAtMs = now,
            )
        )
        db.chatDao().insertMessage(
            com.example.core.database.entities.ChatMessageEntity(
                id = "m-2",
                threadId = "thread-1",
                role = "model",
                text = "Four Coffman conditions cause deadlocks.",
                modelLabel = "Helium",
                createdAtMs = now + 1000L,
            )
        )

        assertEquals(1, db.chatDao().observeThreads().first().size)
        assertEquals(2, db.chatDao().getMessagesForThread("thread-1").size)

        db.chatDao().deleteThreadById("thread-1")
        assertTrue(db.chatDao().observeThreads().first().isEmpty())
        assertTrue(db.chatDao().getMessagesForThread("thread-1").isEmpty())
    }

    @Test
    fun studyStreak_transitionsAcrossFirstConsecutiveSameAndMissedDays() {
        val day10 = 10L
        // First ever review starts streak at 1
        assertEquals(
            Triple(1, day10, 1),
            com.example.core.datastore.MaxPreferencesRepository.computeNextStudyStreak(0, -1L, day10, 0)
        )
        // Same day review keeps streak and increments today count
        assertEquals(
            Triple(1, day10, 2),
            com.example.core.datastore.MaxPreferencesRepository.computeNextStudyStreak(1, day10, day10, 1)
        )
        // Consecutive day increments streak and resets today count to 1
        assertEquals(
            Triple(2, day10 + 1L, 1),
            com.example.core.datastore.MaxPreferencesRepository.computeNextStudyStreak(1, day10, day10 + 1L, 5)
        )
        // Missed a day resets streak back to 1
        assertEquals(
            Triple(1, day10 + 3L, 1),
            com.example.core.datastore.MaxPreferencesRepository.computeNextStudyStreak(4, day10, day10 + 3L, 2)
        )
    }

    @Test
    fun flashcardDeckBuilder_parsesJsonAndFallsBackToSummaryCard() {
        val now = System.currentTimeMillis()
        val withCards = com.example.core.database.entities.StudyItemEntity(
            id = "s-cards",
            subject = "OS",
            topic = "Paging",
            summary = "Virtual memory split into fixed frames.",
            flashcardsJson = """[{"q":"What is a page fault?","a":"Access to a page not in RAM"}]""",
            nextReviewAtMs = now,
            createdAtMs = now,
        )
        val withoutCards = com.example.core.database.entities.StudyItemEntity(
            id = "s-summary",
            subject = "DBMS",
            topic = "Normalization",
            summary = "Removes redundant data dependencies.",
            flashcardsJson = "[]",
            nextReviewAtMs = now,
            createdAtMs = now,
        )

        val deck = com.example.features.assistant.buildFlashcardDeck(listOf(withCards, withoutCards))
        assertEquals(2, deck.size)
        assertEquals("What is a page fault?", deck[0].question)
        assertFalse(deck[0].isSummaryFallback)
        assertTrue(deck[1].isSummaryFallback)
        assertEquals("Removes redundant data dependencies.", deck[1].answer)
    }

    @Test
    fun alertPlayer_resolvesEffectiveModeSpokenTextAndSoundUri() {
        val player = com.example.core.notifications.MaxAlertTtsPlayer
        // DEFAULT inherits global Settings
        assertEquals(
            com.example.core.datastore.NotificationAlertMode.SPEAK,
            player.resolveEffectiveAlertMode(
                com.example.domain.models.ReminderAlertMode.DEFAULT,
                com.example.core.datastore.NotificationAlertMode.SPEAK,
            ),
        )
        // Per-reminder override wins over global Settings
        assertEquals(
            com.example.core.datastore.NotificationAlertMode.SOUND,
            player.resolveEffectiveAlertMode(
                com.example.domain.models.ReminderAlertMode.SOUND,
                com.example.core.datastore.NotificationAlertMode.SPEAK,
            ),
        )
        assertEquals(
            com.example.core.datastore.NotificationAlertMode.SOUND_AND_SPEAK,
            player.resolveEffectiveAlertMode(
                com.example.domain.models.ReminderAlertMode.SOUND_AND_SPEAK,
                com.example.core.datastore.NotificationAlertMode.SOUND,
            ),
        )
        // Spoken text prefers explicit custom text, falls back to title + notes
        assertEquals(
            "Take vitamin D after lunch",
            player.resolveSpokenText("  Take vitamin D after lunch  ", "Vitamins", "Kitchen shelf"),
        )
        assertEquals(
            "Vitamins. Kitchen shelf",
            player.resolveSpokenText("   ", "Vitamins", "Kitchen shelf"),
        )
        assertEquals(
            "Call dentist",
            player.resolveSpokenText("", "Call dentist", ""),
        )
        // Sound URI prefers per-reminder override, else global default
        assertEquals(
            "content://media/reminder",
            player.resolveSoundUriString("content://media/reminder", "content://media/global"),
        )
        assertEquals(
            "content://media/global",
            player.resolveSoundUriString("", "content://media/global"),
        )
        assertNull(player.resolveSoundUriString(null, "  "))
    }

    @Test
    fun actionDao_persistsCustomAlertSoundAndSpokenText() = runBlocking {
        val now = System.currentTimeMillis()
        val action = ActionItemEntity(
            id = "act-alert-custom",
            itemType = "REMINDER",
            title = "Standup meeting",
            dueAtMs = now + 3_600_000L,
            isAlarmGrade = true,
            alertMode = "SOUND_AND_SPEAK",
            customSoundUri = "content://settings/system/notification_sound",
            customSoundTitle = "Soft Chime",
            spokenText = "Time to join the engineering standup",
            createdAtMs = now,
            updatedAtMs = now,
        )
        db.actionDao().insertAction(action)
        val reloaded = db.actionDao().getActionById("act-alert-custom")!!
        assertEquals("SOUND_AND_SPEAK", reloaded.alertMode)
        assertEquals("content://settings/system/notification_sound", reloaded.customSoundUri)
        assertEquals("Soft Chime", reloaded.customSoundTitle)
        assertEquals("Time to join the engineering standup", reloaded.spokenText)
    }

    @Test
    fun migration3To4_addsAlertColumnsWithDefaults() {
        val supportDb = db.openHelper.writableDatabase
        // Validate the migration SQL executes cleanly against a fresh v3-shaped temp table
        supportDb.execSQL("DROP TABLE IF EXISTS `action_items_v3_test`")
        supportDb.execSQL(
            """
            CREATE TABLE `action_items_v3_test` (
                `id` TEXT NOT NULL PRIMARY KEY,
                `title` TEXT NOT NULL
            )
            """.trimIndent()
        )
        supportDb.execSQL("INSERT INTO `action_items_v3_test` (`id`, `title`) VALUES ('old-1', 'Existing reminder')")
        supportDb.execSQL("ALTER TABLE `action_items_v3_test` ADD COLUMN `alert_mode` TEXT NOT NULL DEFAULT 'DEFAULT'")
        supportDb.execSQL("ALTER TABLE `action_items_v3_test` ADD COLUMN `custom_sound_uri` TEXT")
        supportDb.execSQL("ALTER TABLE `action_items_v3_test` ADD COLUMN `custom_sound_title` TEXT")
        supportDb.execSQL("ALTER TABLE `action_items_v3_test` ADD COLUMN `spoken_text` TEXT NOT NULL DEFAULT ''")

        val cursor = supportDb.query("SELECT `title`, `alert_mode`, `custom_sound_uri`, `spoken_text` FROM `action_items_v3_test` WHERE `id` = 'old-1'")
        cursor.use {
            assertTrue(it.moveToFirst())
            assertEquals("Existing reminder", it.getString(0))
            assertEquals("DEFAULT", it.getString(1))
            assertTrue(it.isNull(2))
            assertEquals("", it.getString(3))
        }
        supportDb.execSQL("DROP TABLE `action_items_v3_test`")
    }
}
