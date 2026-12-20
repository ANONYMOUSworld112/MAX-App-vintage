package com.example.services.alarm_scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.MaxApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootRecoveryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
        if (intent.action !in validActions) return

        // Avoid crashing on credential-encrypted Room DB before the user unlocks the device
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            val um = context.getSystemService(Context.USER_SERVICE) as? android.os.UserManager
            if (um != null && !um.isUserUnlocked) return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = (context.applicationContext as MaxApplication).container
                container.alarmScheduler.reconcileAllActiveAlarms()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
