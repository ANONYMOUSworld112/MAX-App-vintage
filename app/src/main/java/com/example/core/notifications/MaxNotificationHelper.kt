package com.example.core.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.core.common.MaxConstants
import com.example.features.capture.QuickCaptureActivity

object MaxNotificationHelper {
    fun showSavedHeadsUp(context: Context, noteId: String, stateLabel: String) {
        MaxNotificationChannels.createAll(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MaxConstants.EXTRA_NOTE_ID, noteId)
            putExtra(MaxConstants.EXTRA_NAVIGATE_TO, "note_detail")
        }
        val openPi = PendingIntent.getActivity(
            context,
            noteId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val addReminderIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MaxConstants.EXTRA_NOTE_ID, noteId)
            putExtra(MaxConstants.EXTRA_NAVIGATE_TO, "add_reminder_for_note")
        }
        val addReminderPi = PendingIntent.getActivity(
            context,
            noteId.hashCode() + 1,
            addReminderIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notif = NotificationCompat.Builder(context, MaxNotificationChannels.CHANNEL_SAVED)
            .setSmallIcon(R.drawable.ic_tile_record)
            .setContentTitle("Saved — $stateLabel")
            .setContentText("Your original recording is safely stored in MAX.")
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .addAction(0, context.getString(R.string.action_open), openPi)
            .addAction(0, context.getString(R.string.action_add_reminder), addReminderPi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(MaxNotificationChannels.NOTIF_ID_SAVED, notif)
    }

    fun updatePersistentCaptureShortcut(context: Context, enabled: Boolean) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!enabled) {
            nm.cancel(MaxNotificationChannels.NOTIF_ID_SHORTCUT)
            return
        }
        MaxNotificationChannels.createAll(context)
        val captureIntent = Intent(context, QuickCaptureActivity::class.java).apply {
            action = MaxConstants.ACTION_QUICK_CAPTURE
            putExtra(MaxConstants.EXTRA_LAUNCH_ROUTE, "PERSISTENT_NOTIFICATION")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            MaxNotificationChannels.NOTIF_ID_SHORTCUT,
            captureIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notif = NotificationCompat.Builder(context, MaxNotificationChannels.CHANNEL_SHORTCUT)
            .setSmallIcon(R.drawable.ic_tile_record)
            .setContentTitle("Quick Capture ready")
            .setContentText("Tap to record an idea immediately")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()

        nm.notify(MaxNotificationChannels.NOTIF_ID_SHORTCUT, notif)
    }
}
