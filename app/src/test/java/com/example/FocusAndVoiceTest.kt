package com.example

import com.example.core.database.entities.FocusSessionEntity
import com.example.data.repository.ActionRepository
import com.example.data.repository.FocusRepository
import com.example.domain.models.SubtaskItem
import com.example.services.focus.FocusPhase
import com.example.services.focus.FocusTimerService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FocusAndVoiceTest {

    private val dayMs = 86_400_000L
    // Anchor cleanly at noon UTC on an arbitrary day to avoid timezone edge-cases.
    private val anchorNoonMs = 20_000L * dayMs + 43_200_000L

    private fun session(
        id: String,
        daysAgo: Int,
        seconds: Int,
        linkedType: String = FocusRepository.LINK_STANDALONE,
        wasCompleted: Boolean = true,
    ) = FocusSessionEntity(
        id = id,
        title = "Focus $id",
        linkedType = linkedType,
        linkedId = null,
        workspaceMode = "PERSONAL",
        durationMinutes = (seconds / 60).coerceAtLeast(1),
        actualSeconds = seconds,
        wasCompleted = wasCompleted,
        completedAtMs = anchorNoonMs - daysAgo * dayMs,
    )

    @Test
    fun computeWeeklyStats_emptySessions_returnsSevenZeroBuckets() {
        val stats = FocusRepository.computeWeeklyStats(
            sessions = emptyList(),
            tasksCompletedThisWeek = 4,
            studyReviewsThisWeek = 2,
            nowMs = anchorNoonMs,
            dailyGoalMinutes = 60,
        )
        assertEquals(7, stats.dailyBuckets.size)
        assertEquals(0, stats.totalFocusMinutes)
        assertEquals(0, stats.totalSessions)
        assertEquals(0, stats.todayFocusMinutes)
        assertEquals(0, stats.focusStreakDays)
        assertEquals(4, stats.tasksCompletedThisWeek)
        assertEquals(2, stats.studyReviewsThisWeek)
        assertTrue(stats.dailyBuckets.all { it.focusMinutes == 0 && it.sessionCount == 0 })
    }

    @Test
    fun computeWeeklyStats_roundsMinutesAndOrdersBucketsChronologically() {
        val sessions = listOf(
            session("s1", daysAgo = 6, seconds = 61),   // rounds up to 2 min
            session("s2", daysAgo = 2, seconds = 1500), // 25 min
            session("s3", daysAgo = 0, seconds = 900),  // 15 min
            session("s4", daysAgo = 0, seconds = 30),   // combined today: 930s -> 16 min
        )
        val stats = FocusRepository.computeWeeklyStats(
            sessions = sessions,
            tasksCompletedThisWeek = 3,
            studyReviewsThisWeek = 5,
            nowMs = anchorNoonMs,
        )
        assertEquals(7, stats.dailyBuckets.size)
        assertEquals(2, stats.dailyBuckets[0].focusMinutes)
        assertEquals(1, stats.dailyBuckets[0].sessionCount)
        assertEquals(25, stats.dailyBuckets[4].focusMinutes)
        assertEquals(16, stats.dailyBuckets[6].focusMinutes)
        assertEquals(2, stats.dailyBuckets[6].sessionCount)
        assertEquals(16, stats.todayFocusMinutes)
        assertEquals(43, stats.totalFocusMinutes)
        assertEquals(4, stats.totalSessions)
    }

    @Test
    fun computeWeeklyStats_streakPreservedWhenTodayIsZero() {
        val sessions = listOf(
            session("s1", daysAgo = 1, seconds = 1500),
            session("s2", daysAgo = 2, seconds = 1200),
            session("s3", daysAgo = 3, seconds = 900),
            session("s4", daysAgo = 5, seconds = 1800),
        )
        val stats = FocusRepository.computeWeeklyStats(
            sessions = sessions,
            tasksCompletedThisWeek = 0,
            studyReviewsThisWeek = 0,
            nowMs = anchorNoonMs,
        )
        assertEquals(0, stats.todayFocusMinutes)
        assertEquals(3, stats.focusStreakDays)
    }

    @Test
    fun computeWeeklyStats_streakIncludesTodayWhenActive() {
        val sessions = listOf(
            session("s1", daysAgo = 0, seconds = 1500),
            session("s2", daysAgo = 1, seconds = 1500),
            session("s3", daysAgo = 2, seconds = 1500),
        )
        val stats = FocusRepository.computeWeeklyStats(
            sessions = sessions,
            tasksCompletedThisWeek = 1,
            studyReviewsThisWeek = 1,
            nowMs = anchorNoonMs,
        )
        assertEquals(3, stats.focusStreakDays)
    }

    @Test
    fun computeWeeklyStats_gapYesterdayBreaksStreakEvenIfEarlierDaysActive() {
        val sessions = listOf(
            session("s1", daysAgo = 3, seconds = 1500),
            session("s2", daysAgo = 4, seconds = 1500),
        )
        val stats = FocusRepository.computeWeeklyStats(
            sessions = sessions,
            tasksCompletedThisWeek = 0,
            studyReviewsThisWeek = 0,
            nowMs = anchorNoonMs,
        )
        assertEquals(0, stats.focusStreakDays)
    }

    @Test
    fun computeNextPhase_transitionsShortAndLongBreaksCorrectly() {
        val t1 = FocusTimerService.computeNextPhase(
            currentPhase = FocusPhase.FOCUS,
            completedCycles = 0,
            pomodoroEnabled = true,
            focusMinutes = 25,
            shortBreakMinutes = 5,
            longBreakMinutes = 15,
        )
        assertEquals(FocusPhase.SHORT_BREAK, t1.phase)
        assertEquals(5, t1.durationMinutes)
        assertEquals(1, t1.completedCycles)

        val t4 = FocusTimerService.computeNextPhase(
            currentPhase = FocusPhase.FOCUS,
            completedCycles = 3,
            pomodoroEnabled = true,
            focusMinutes = 25,
            shortBreakMinutes = 5,
            longBreakMinutes = 15,
        )
        assertEquals(FocusPhase.LONG_BREAK, t4.phase)
        assertEquals(15, t4.durationMinutes)
        assertEquals(4, t4.completedCycles)

        val backToFocus = FocusTimerService.computeNextPhase(
            currentPhase = FocusPhase.LONG_BREAK,
            completedCycles = 4,
            pomodoroEnabled = true,
            focusMinutes = 25,
            shortBreakMinutes = 5,
            longBreakMinutes = 15,
        )
        assertEquals(FocusPhase.FOCUS, backToFocus.phase)
        assertEquals(25, backToFocus.durationMinutes)
        assertEquals(4, backToFocus.completedCycles)
    }

    @Test
    fun computeNextPhase_pomodoroDisabled_staysOnFocus() {
        val t = FocusTimerService.computeNextPhase(
            currentPhase = FocusPhase.FOCUS,
            completedCycles = 1,
            pomodoroEnabled = false,
            focusMinutes = 45,
            shortBreakMinutes = 5,
            longBreakMinutes = 15,
        )
        assertEquals(FocusPhase.FOCUS, t.phase)
        assertEquals(45, t.durationMinutes)
        assertEquals(2, t.completedCycles)
    }

    @Test
    fun encodeDecodeSubtasks_filtersBlankAndHandlesInvalidJson() {
        val input = listOf(
            SubtaskItem("a", "Draft outline", isDone = true),
            SubtaskItem("b", "   ", isDone = false),
            SubtaskItem("c", "Record demo", isDone = false),
        )
        val encoded = ActionRepository.encodeSubtasks(input)
        val decoded = ActionRepository.decodeSubtasks(encoded)
        assertEquals(2, decoded.size)
        assertEquals("a", decoded[0].id)
        assertEquals("Draft outline", decoded[0].title)
        assertTrue(decoded[0].isDone)
        assertEquals("c", decoded[1].id)
        assertFalse(decoded[1].isDone)

        assertTrue(ActionRepository.decodeSubtasks("not-json").isEmpty())
        assertTrue(ActionRepository.decodeSubtasks("[]").isEmpty())
        assertTrue(ActionRepository.decodeSubtasks(null).isEmpty())
    }
}
