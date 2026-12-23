package com.example.services.alarm_scheduler

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.MaxApplication
import com.example.core.common.MaxConstants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getStringExtra(MaxConstants.EXTRA_ALARM_ID) ?: return
        val actionId = intent.getStringExtra(MaxConstants.EXTRA_ACTION_ID) ?: return
        com.example.features.alarm.AlarmRingtoneController.stop(alarmId)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(alarmId.hashCode())

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = (context.applicationContext as MaxApplication).container
                when (intent.action) {
                    MaxConstants.ACTION_SNOOZE_ALARM -> {
                        val snoozeMins = container.preferencesRepository.getSnapshot().defaultSnoozeMinutes
                        container.alarmScheduler.snoozeAlarm(alarmId, snoozeMins)
                    }
                    MaxConstants.ACTION_DISMISS_ALARM -> {
                        if (actionId == "max_diagnostic_test_alarm") {
                            container.alarmScheduler.cancelForAction(actionId)
                        } else {
                            container.actionRepository.setCompleted(actionId, true)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
