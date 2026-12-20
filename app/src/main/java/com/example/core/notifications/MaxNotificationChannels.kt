package com.example.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.example.R

object MaxNotificationChannels {
    const val CHANNEL_RECORDING = "max_recording"
    const val CHANNEL_SHORTCUT = "max_capture_shortcut"
    const val CHANNEL_ALARMS = "max_alarms"
    const val CHANNEL_ALARMS_CUSTOM = "max_alarms_custom"
    const val CHANNEL_SAVED = "max_saved"
    const val CHANNEL_PLAYBACK = "max_playback"
    const val CHANNEL_BRIEFING = "max_briefing"
    const val CHANNEL_BRIEFING_CUSTOM = "max_briefing_custom"
    const val CHANNEL_FOCUS = "max_focus_timer"
    const val CHANNEL_FOCUS_DONE = "max_focus_done"

    const val NOTIF_ID_RECORDING = 1001
    const val NOTIF_ID_SHORTCUT = 1002
    const val NOTIF_ID_PLAYBACK = 1003
    const val NOTIF_ID_SAVED = 1004
    const val NOTIF_ID_BRIEFING = 1005
    const val NOTIF_ID_FOCUS = 1006
    const val NOTIF_ID_FOCUS_DONE = 1007

    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val recording = NotificationChannel(
            CHANNEL_RECORDING,
            context.getString(R.string.notif_channel_recording),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notif_channel_recording_desc)
            setShowBadge(false)
        }

        val shortcut = NotificationChannel(
            CHANNEL_SHORTCUT,
            context.getString(R.string.notif_channel_capture_shortcut),
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            description = context.getString(R.string.notif_channel_capture_shortcut_desc)
            setShowBadge(false)
        }

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarms = NotificationChannel(
            CHANNEL_ALARMS,
            context.getString(R.string.notif_channel_alarms),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notif_channel_alarms_desc)
            enableVibration(true)
            setBypassDnd(true)
            setSound(alarmSound, alarmAttrs)
        }

        val saved = NotificationChannel(
            CHANNEL_SAVED,
            context.getString(R.string.notif_channel_saved),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notif_channel_saved_desc)
        }

        val playback = NotificationChannel(
            CHANNEL_PLAYBACK,
            context.getString(R.string.notif_channel_playback),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notif_channel_playback_desc)
            setShowBadge(false)
        }

        val alarmsCustom = NotificationChannel(
            CHANNEL_ALARMS_CUSTOM,
            context.getString(R.string.notif_channel_alarms_custom),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notif_channel_alarms_custom_desc)
            enableVibration(true)
            setBypassDnd(true)
            setSound(null, null)
        }

        val briefing = NotificationChannel(
            CHANNEL_BRIEFING,
            context.getString(R.string.notif_channel_briefing),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notif_channel_briefing_desc)
        }

        val briefingCustom = NotificationChannel(
            CHANNEL_BRIEFING_CUSTOM,
            context.getString(R.string.notif_channel_briefing_custom),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notif_channel_briefing_custom_desc)
            setSound(null, null)
        }

        val focusTimer = NotificationChannel(
            CHANNEL_FOCUS,
            context.getString(R.string.notif_channel_focus),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notif_channel_focus_desc)
            setShowBadge(false)
            setSound(null, null)
        }

        val focusDone = NotificationChannel(
            CHANNEL_FOCUS_DONE,
            context.getString(R.string.notif_channel_focus_done),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notif_channel_focus_done_desc)
            enableVibration(true)
            setSound(null, null)
        }

        manager.createNotificationChannels(
            listOf(
                recording, shortcut, alarms, alarmsCustom,
                saved, playback, briefing, briefingCustom,
                focusTimer, focusDone,
            )
        )
    }
}
