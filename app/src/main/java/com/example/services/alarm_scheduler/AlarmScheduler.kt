package com.example.services.alarm_scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.core.common.MaxConstants
import com.example.core.database.dao.ActionDao
import com.example.core.database.entities.ActionItemEntity
import com.example.core.database.entities.AlarmRecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * SINGLE centralized AlarmScheduler (Invariant I6).
 * Every alarm creation, update, snooze, cancellation, completion, and reboot recovery
 * routes exclusively through this class and the `alarm_records` table.
 */
class AlarmScheduler(
    private val context: Context,
    private val actionDao: ActionDao,
) {
    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExact(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun scheduleForAction(actionId: String, triggerAtMs: Long): Boolean =
        withContext(Dispatchers.IO) {
            if (actionDao.getActionById(actionId) == null) {
                Log.w(TAG, "Skipping alarm schedule; action_items row missing for actionId=$actionId")
                return@withContext false
            }
            val nowMs = System.currentTimeMillis()
            val safeTrigger = maxOf(triggerAtMs, nowMs + 1_000L)
            val existing = actionDao.getAlarmByActionId(actionId)
            val alarmId = existing?.id ?: UUID.randomUUID().toString()
            val requestCode = existing?.requestCode ?: stableRequestCode(actionId)
            val exactAllowed = canScheduleExact()

            val record = AlarmRecordEntity(
                id = alarmId,
                actionId = actionId,
                requestCode = requestCode,
                triggerAtMs = safeTrigger,
                status = "SCHEDULED",
                snoozeCount = existing?.snoozeCount ?: 0,
                isExact = exactAllowed,
                lastScheduledAtMs = nowMs,
            )
            actionDao.upsertAlarm(record)
            schedulePlatformAlarm(record)
            exactAllowed
        }

    suspend fun snoozeAlarm(alarmId: String, minutes: Int = MaxConstants.DEFAULT_SNOOZE_MINUTES) =
        withContext(Dispatchers.IO) {
            val existing = actionDao.getAlarmById(alarmId) ?: return@withContext
            val nextTrigger = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(minutes.toLong())
            val exactAllowed = canScheduleExact()
            val updated = existing.copy(
                triggerAtMs = nextTrigger,
                status = "SNOOZED",
                snoozeCount = existing.snoozeCount + 1,
                isExact = exactAllowed,
                lastScheduledAtMs = System.currentTimeMillis(),
            )
            actionDao.upsertAlarm(updated)
            schedulePlatformAlarm(updated)
        }

    suspend fun markCompleted(actionId: String) = withContext(Dispatchers.IO) {
        val existing = actionDao.getAlarmByActionId(actionId) ?: return@withContext
        cancelPlatformAlarm(existing.requestCode)
        actionDao.updateAlarmStatus(existing.id, "COMPLETED")
    }

    suspend fun cancelForAction(actionId: String) = withContext(Dispatchers.IO) {
        val existing = actionDao.getAlarmByActionId(actionId)
        if (existing != null) {
            cancelPlatformAlarm(existing.requestCode)
            actionDao.deleteAlarmByActionId(actionId)
        }
        if (actionId == DIAGNOSTIC_TEST_ALARM_ACTION_ID) {
            actionDao.deleteActionById(actionId)
        }
    }

    suspend fun reconcileAllActiveAlarms() = withContext(Dispatchers.IO) {
        val active = actionDao.getActiveAlarms()
        val nowMs = System.currentTimeMillis()
        for (alarm in active) {
            if (alarm.triggerAtMs < nowMs - TimeUnit.MINUTES.toMillis(2)) {
                actionDao.updateAlarmStatus(alarm.id, "MISSED")
            } else {
                val exactAllowed = canScheduleExact()
                val updated = alarm.copy(isExact = exactAllowed, lastScheduledAtMs = nowMs)
                actionDao.upsertAlarm(updated)
                schedulePlatformAlarm(updated)
            }
        }
    }

    suspend fun scheduleTestAlarm(delaySeconds: Int = 5): Boolean = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val triggerAtMs = nowMs + delaySeconds * 1_000L
        actionDao.insertAction(
            ActionItemEntity(
                id = DIAGNOSTIC_TEST_ALARM_ACTION_ID,
                itemType = "REMINDER",
                title = "MAX Diagnostic Test Alarm",
                notes = "Internal diagnostic alarm used to verify exact alarm delivery.",
                dueAtMs = triggerAtMs,
                isAlarmGrade = true,
                isCompleted = false,
                createdAtMs = nowMs,
                updatedAtMs = nowMs,
            )
        )
        scheduleForAction(DIAGNOSTIC_TEST_ALARM_ACTION_ID, triggerAtMs)
    }

    private fun schedulePlatformAlarm(record: AlarmRecordEntity) {
        val pi = buildAlarmPendingIntent(record)
        try {
            if (record.isExact && canScheduleExact()) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    record.requestCode + 10_000,
                    Intent(context, com.example.MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(record.triggerAtMs, showIntent),
                    pi,
                )
            } else {
                // Honest fallback when exact alarm permission is denied by OS
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    record.triggerAtMs,
                    pi,
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Exact alarm permission revoked during schedule; falling back to inexact", e)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, record.triggerAtMs, pi)
        }
    }

    private fun cancelPlatformAlarm(requestCode: Int) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun buildAlarmPendingIntent(record: AlarmRecordEntity): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(MaxConstants.EXTRA_ALARM_ID, record.id)
            putExtra(MaxConstants.EXTRA_ACTION_ID, record.actionId)
        }
        return PendingIntent.getBroadcast(
            context,
            record.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun stableRequestCode(actionId: String): Int {
        val hash = abs(actionId.hashCode())
        return 10_000 + (hash % 1_000_000)
    }

    companion object {
        private const val TAG = "AlarmScheduler"
        const val DIAGNOSTIC_TEST_ALARM_ACTION_ID = "max_diagnostic_test_alarm"
    }
}
