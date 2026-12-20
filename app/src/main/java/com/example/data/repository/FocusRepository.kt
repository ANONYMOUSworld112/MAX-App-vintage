package com.example.data.repository

import com.example.core.common.TimeFormatters
import com.example.core.database.dao.FocusSessionDao
import com.example.core.database.entities.FocusSessionEntity
import com.example.core.datastore.WorkspaceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class DailyFocusBucket(
    val epochDay: Long,
    val dayLabel: String, // e.g., "Mon"
    val focusMinutes: Int,
    val sessionCount: Int,
)

data class WeeklyProgressStats(
    val dailyBuckets: List<DailyFocusBucket>,
    val totalFocusMinutes: Int,
    val totalSessions: Int,
    val todayFocusMinutes: Int,
    val dailyGoalMinutes: Int,
    val focusStreakDays: Int,
    val tasksCompletedThisWeek: Int,
    val studyReviewsThisWeek: Int,
)

class FocusRepository(
    private val focusSessionDao: FocusSessionDao,
) {
    fun observeRecentSessions(limit: Int = 50): Flow<List<FocusSessionEntity>> =
        focusSessionDao.observeRecentSessions(limit)

    fun observeSessionsLast7Days(nowMs: Long = System.currentTimeMillis()): Flow<List<FocusSessionEntity>> {
        val todayDay = TimeFormatters.epochDay(nowMs)
        val sinceMs = (todayDay - 6L) * DAY_MS
        return focusSessionDao.observeSessionsSince(sinceMs)
    }

    suspend fun recordSession(
        title: String,
        linkedType: String,
        linkedId: String?,
        workspaceMode: WorkspaceMode,
        durationMinutes: Int,
        actualSeconds: Int,
        wasCompleted: Boolean,
        completedAtMs: Long = System.currentTimeMillis(),
    ): FocusSessionEntity = withContext(Dispatchers.IO) {
        val entity = FocusSessionEntity(
            id = UUID.randomUUID().toString(),
            title = title.trim().ifBlank { "Focus session" }.take(120),
            linkedType = linkedType.uppercase().ifBlank { LINK_STANDALONE },
            linkedId = linkedId?.takeIf { it.isNotBlank() },
            workspaceMode = workspaceMode.name,
            durationMinutes = durationMinutes.coerceIn(1, 240),
            actualSeconds = actualSeconds.coerceAtLeast(0),
            wasCompleted = wasCompleted,
            completedAtMs = completedAtMs,
        )
        focusSessionDao.insertSession(entity)
        entity
    }

    companion object {
        const val LINK_TASK = "TASK"
        const val LINK_STUDY = "STUDY"
        const val LINK_STANDALONE = "STANDALONE"
        const val DEFAULT_DAILY_GOAL_MINUTES = 60
        private const val DAY_MS = 86_400_000L

        /**
         * Pure aggregation of focus sessions, completed tasks, and study reviews for the last 7 days.
         */
        fun computeWeeklyStats(
            sessions: List<FocusSessionEntity>,
            tasksCompletedThisWeek: Int,
            studyReviewsThisWeek: Int,
            nowMs: Long = System.currentTimeMillis(),
            dailyGoalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
        ): WeeklyProgressStats {
            val todayDay = TimeFormatters.epochDay(nowMs)
            val labelFormat = SimpleDateFormat("EEE", Locale.getDefault())
            val byDay = sessions.groupBy { TimeFormatters.epochDay(it.completedAtMs) }

            val buckets = (6 downTo 0).map { offset ->
                val day = todayDay - offset
                val daySessions = byDay[day].orEmpty()
                val totalSec = daySessions.sumOf { it.actualSeconds.coerceAtLeast(0) }
                val mins = if (totalSec == 0) 0 else ((totalSec + 59) / 60).coerceAtLeast(1)
                DailyFocusBucket(
                    epochDay = day,
                    dayLabel = labelFormat.format(Date(day * DAY_MS + 43_200_000L)).take(3),
                    focusMinutes = mins,
                    sessionCount = daySessions.size,
                )
            }

            var streak = 0
            for (i in buckets.lastIndex downTo 0) {
                val b = buckets[i]
                if (b.focusMinutes > 0) {
                    streak += 1
                } else if (i < buckets.lastIndex) {
                    // Allow today to be 0 without breaking yesterday's active streak.
                    break
                }
            }

            return WeeklyProgressStats(
                dailyBuckets = buckets,
                totalFocusMinutes = buckets.sumOf { it.focusMinutes },
                totalSessions = buckets.sumOf { it.sessionCount },
                todayFocusMinutes = buckets.lastOrNull()?.focusMinutes ?: 0,
                dailyGoalMinutes = dailyGoalMinutes.coerceAtLeast(1),
                focusStreakDays = streak,
                tasksCompletedThisWeek = tasksCompletedThisWeek.coerceAtLeast(0),
                studyReviewsThisWeek = studyReviewsThisWeek.coerceAtLeast(0),
            )
        }
    }
}
