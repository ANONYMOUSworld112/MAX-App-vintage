package com.example.services.briefing

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.MainActivity
import com.example.R
import com.example.core.common.TimeFormatters
import com.example.core.database.MaxDatabase
import android.media.RingtoneManager
import com.example.core.datastore.MaxPreferencesRepository
import com.example.core.datastore.MaxUserPreferences
import com.example.core.datastore.NotificationAlertMode
import com.example.core.notifications.MaxAlertTtsPlayer
import com.example.core.notifications.MaxNotificationChannels
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Schedules opt-in Morning Briefing and Evening Shutdown notifications using WorkManager.
 * Kept strictly separate from AlarmScheduler / alarm_records to preserve Invariant I6
 * (briefings are daily digest notifications, not alarm-grade reminders).
 */
object DailyBriefingScheduler {
    const val WORK_MORNING = "max_daily_morning_briefing"
    const val WORK_EVENING = "max_daily_evening_shutdown"
    const val KEY_IS_EVENING = "is_evening"
    private const val MIN_DELAY_MS = 60_000L

    fun sync(context: Context, prefs: MaxUserPreferences) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (prefs.morningBriefingEnabled) {
            schedule(
                workManager = wm,
                workName = WORK_MORNING,
                isEvening = false,
                hour = prefs.morningBriefingHour,
                minute = prefs.morningBriefingMinute,
            )
        } else {
            wm.cancelUniqueWork(WORK_MORNING)
        }

        if (prefs.eveningShutdownEnabled) {
            schedule(
                workManager = wm,
                workName = WORK_EVENING,
                isEvening = true,
                hour = prefs.eveningShutdownHour,
                minute = prefs.eveningShutdownMinute,
            )
        } else {
            wm.cancelUniqueWork(WORK_EVENING)
        }
    }

    internal fun schedule(
        workManager: WorkManager,
        workName: String,
        isEvening: Boolean,
        hour: Int,
        minute: Int,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val delayMs = computeInitialDelayMs(hour = hour, minute = minute, nowMs = nowMs)
        val request = OneTimeWorkRequestBuilder<DailyBriefingWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_IS_EVENING to isEvening))
            .build()
        workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
    }

    /**
     * Computes milliseconds until the next local occurrence of [hour]:[minute].
     * Always returns a strictly positive delay in [MIN_DELAY_MS, 24h + MIN_DELAY_MS].
     */
    fun computeInitialDelayMs(
        hour: Int,
        minute: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis - nowMs < MIN_DELAY_MS) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return (target.timeInMillis - nowMs).coerceAtLeast(MIN_DELAY_MS)
    }
}

class DailyBriefingWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val isEvening = inputData.getBoolean(DailyBriefingScheduler.KEY_IS_EVENING, false)
        val prefs = MaxPreferencesRepository(applicationContext).getSnapshot()
        val enabled = if (isEvening) prefs.eveningShutdownEnabled else prefs.morningBriefingEnabled
        if (!enabled) return Result.success()

        postDigestNotification(isEvening, prefs)

        // Reschedule for the next day at the user's configured time.
        val hour = if (isEvening) prefs.eveningShutdownHour else prefs.morningBriefingHour
        val minute = if (isEvening) prefs.eveningShutdownMinute else prefs.morningBriefingMinute
        DailyBriefingScheduler.schedule(
            workManager = WorkManager.getInstance(applicationContext),
            workName = if (isEvening) DailyBriefingScheduler.WORK_EVENING else DailyBriefingScheduler.WORK_MORNING,
            isEvening = isEvening,
            hour = hour,
            minute = minute,
        )
        return Result.success()
    }

    private suspend fun postDigestNotification(isEvening: Boolean, prefs: MaxUserPreferences) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        MaxNotificationChannels.createAll(applicationContext)

        val db = MaxDatabase.getInstance(applicationContext)
        val now = System.currentTimeMillis()
        val startToday = TimeFormatters.startOfDayMs(now)
        val endToday = TimeFormatters.endOfDayMs(now)

        val actions = db.actionDao().observeAllActions().first()
        val overdueCount = actions.count { !it.isCompleted && it.dueAtMs != null && it.dueAtMs < startToday }
        val dueTodayCount = actions.count { !it.isCompleted && it.dueAtMs != null && it.dueAtMs in startToday..endToday }
        val completedTodayCount = actions.count { it.isCompleted && (it.completedAtMs ?: 0L) >= startToday }
        val dueStudyCount = db.max2Dao().getDueStudyItems(endToday).size
        val dueClientsCount = db.max2Dao().getOpenClients().count { (it.followUpAtMs ?: Long.MAX_VALUE) <= endToday }

        val title = if (isEvening) "MAX Evening Shutdown" else "MAX Morning Briefing"
        val body = if (isEvening) {
            "$completedTodayCount done today · $dueTodayCount left today · $overdueCount overdue. Tap to review tomorrow."
        } else {
            buildString {
                append("$dueTodayCount due today")
                if (overdueCount > 0) append(" · $overdueCount overdue")
                if (dueStudyCount > 0) append(" · $dueStudyCount revision${if (dueStudyCount == 1) "" else "s"}")
                if (dueClientsCount > 0) append(" · $dueClientsCount client follow-up${if (dueClientsCount == 1) "" else "s"}")
            }
        }

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            applicationContext,
            if (isEvening) 3002 else 3001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val hasCustomSound = !prefs.defaultNotificationSoundUri.isNullOrBlank()
        val shouldSpeak = prefs.readBriefingsAloud
        val useCustomChannel = hasCustomSound || shouldSpeak || prefs.defaultAlertMode != NotificationAlertMode.SOUND

        val notif = NotificationCompat.Builder(
            applicationContext,
            if (useCustomChannel) MaxNotificationChannels.CHANNEL_BRIEFING_CUSTOM else MaxNotificationChannels.CHANNEL_BRIEFING,
        )
            .setSmallIcon(R.drawable.ic_tile_record)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentPending)
            .setAutoCancel(true)
            .apply { if (useCustomChannel) setSilent(true) }
            .build()

        val notifId = if (isEvening) {
            MaxNotificationChannels.NOTIF_ID_BRIEFING + 1
        } else {
            MaxNotificationChannels.NOTIF_ID_BRIEFING
        }
        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(notifId, notif)
        }

        if (useCustomChannel) {
            val spoken = "$title. $body"
            val soundUri = MaxAlertTtsPlayer.resolveSoundUri(
                reminderSoundUri = null,
                globalDefaultSoundUri = prefs.defaultNotificationSoundUri,
                fallbackRingtoneType = RingtoneManager.TYPE_NOTIFICATION,
            )
            when {
                shouldSpeak && hasCustomSound -> {
                    MaxAlertTtsPlayer.playSoundOnce(
                        context = applicationContext,
                        soundUri = soundUri,
                        fallbackType = RingtoneManager.TYPE_NOTIFICATION,
                        usageAlarm = false,
                        onComplete = {
                            MaxAlertTtsPlayer.speakOnce(
                                context = applicationContext,
                                text = spoken,
                                language = prefs.replyLanguage,
                                speechRate = prefs.ttsSpeechRate,
                                usageAlarm = false,
                            )
                        },
                    )
                }
                shouldSpeak -> {
                    MaxAlertTtsPlayer.speakOnce(
                        context = applicationContext,
                        text = spoken,
                        language = prefs.replyLanguage,
                        speechRate = prefs.ttsSpeechRate,
                        usageAlarm = false,
                    )
                }
                else -> {
                    MaxAlertTtsPlayer.playSoundOnce(
                        context = applicationContext,
                        soundUri = soundUri,
                        fallbackType = RingtoneManager.TYPE_NOTIFICATION,
                        usageAlarm = false,
                    )
                }
            }
        }
    }
}
