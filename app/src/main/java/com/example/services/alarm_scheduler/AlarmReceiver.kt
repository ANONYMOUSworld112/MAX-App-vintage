package com.example.services.alarm_scheduler

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.example.MaxApplication
import com.example.R
import com.example.core.common.MaxConstants
import com.example.core.datastore.NotificationAlertMode
import com.example.core.notifications.MaxAlertTtsPlayer
import com.example.core.notifications.MaxNotificationChannels
import com.example.domain.models.ReminderAlertMode
import com.example.features.alarm.AlarmActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getStringExtra(MaxConstants.EXTRA_ALARM_ID) ?: return
        val actionId = intent.getStringExtra(MaxConstants.EXTRA_ACTION_ID) ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                MaxNotificationChannels.createAll(context)
                val container = (context.applicationContext as MaxApplication).container
                val prefs = container.preferencesRepository.getSnapshot()
                val action = container.actionRepository.getActionById(actionId)
                val title = action?.title ?: if (actionId == "max_diagnostic_test_alarm") {
                    "MAX Diagnostic Test Alarm"
                } else {
                    "Scheduled reminder"
                }

                val effectiveMode = MaxAlertTtsPlayer.resolveEffectiveAlertMode(
                    reminderMode = action?.alertMode ?: ReminderAlertMode.DEFAULT,
                    globalDefault = prefs.defaultAlertMode,
                )
                val soundUri = MaxAlertTtsPlayer.resolveSoundUri(
                    reminderSoundUri = action?.customSoundUri,
                    globalDefaultSoundUri = prefs.defaultNotificationSoundUri,
                    fallbackRingtoneType = RingtoneManager.TYPE_ALARM,
                )
                val spokenText = MaxAlertTtsPlayer.resolveSpokenText(
                    customSpokenText = action?.spokenText.orEmpty(),
                    title = title,
                    notes = action?.notes.orEmpty(),
                )

                container.database.actionDao().updateAlarmStatus(alarmId, "RINGING")

                val fullScreenIntent = Intent(context, AlarmActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MaxConstants.EXTRA_ALARM_ID, alarmId)
                    putExtra(MaxConstants.EXTRA_ACTION_ID, actionId)
                }
                val fullScreenPi = PendingIntent.getActivity(
                    context,
                    alarmId.hashCode(),
                    fullScreenIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val doneIntent = Intent(context, AlarmActionReceiver::class.java).apply {
                    this.action = MaxConstants.ACTION_DISMISS_ALARM
                    putExtra(MaxConstants.EXTRA_ALARM_ID, alarmId)
                    putExtra(MaxConstants.EXTRA_ACTION_ID, actionId)
                }
                val donePi = PendingIntent.getBroadcast(
                    context,
                    alarmId.hashCode() + 1,
                    doneIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val snoozeIntent = Intent(context, AlarmActionReceiver::class.java).apply {
                    this.action = MaxConstants.ACTION_SNOOZE_ALARM
                    putExtra(MaxConstants.EXTRA_ALARM_ID, alarmId)
                    putExtra(MaxConstants.EXTRA_ACTION_ID, actionId)
                }
                val snoozePi = PendingIntent.getBroadcast(
                    context,
                    alarmId.hashCode() + 2,
                    snoozeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val contentText = when {
                    effectiveMode == NotificationAlertMode.SPEAK ||
                        effectiveMode == NotificationAlertMode.SOUND_AND_SPEAK ->
                        "Reading aloud: ${spokenText.take(80)}"
                    action?.sourceNoteId != null && !action.sourceNoteDeleted ->
                        "Tap to hear the idea and mark Done"
                    else -> "Alarm due now"
                }

                // Use silent custom channel so OS does not overlap default alarm sound over custom URI or TTS
                val notification = NotificationCompat.Builder(context, MaxNotificationChannels.CHANNEL_ALARMS_CUSTOM)
                    .setSmallIcon(R.drawable.ic_tile_record)
                    .setContentTitle(title)
                    .setContentText(contentText)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setOngoing(true)
                    .setAutoCancel(false)
                    .setSilent(true)
                    .setTimeoutAfter(10 * 60 * 1000L)
                    .setFullScreenIntent(fullScreenPi, true)
                    .setContentIntent(fullScreenPi)
                    .addAction(0, context.getString(R.string.action_snooze), snoozePi)
                    .addAction(0, context.getString(R.string.action_done), donePi)
                    .build()

                MaxAlertTtsPlayer.syncVoicePreferences(prefs)
                com.example.features.alarm.AlarmRingtoneController.start(
                    context = context,
                    alarmId = alarmId,
                    alertMode = effectiveMode,
                    soundUri = soundUri,
                    spokenText = spokenText,
                    language = prefs.replyLanguage,
                    speechRate = prefs.ttsSpeechRate,
                )

                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(alarmId.hashCode(), notification)

                // Best-effort immediate display when device is awake (OS fullScreenIntent handles lock screen)
                val pm = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
                if (pm?.isInteractive == true) {
                    runCatching { context.startActivity(fullScreenIntent) }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
