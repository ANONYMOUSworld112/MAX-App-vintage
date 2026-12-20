package com.example

import android.app.Application
import com.example.core.notifications.MaxNotificationChannels
import com.example.di.MaxAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application subclass.
 * Keeps startup minimal (zero DB/AI blocking on main thread).
 * IMPORTANT: Firebase App Check is intentionally NOT initialized here;
 * it runs in MainActivity.onCreate() with the launch Intent.
 */
class MaxApplication : Application() {
    val container: MaxAppContainer by lazy { MaxAppContainer(this) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        MaxNotificationChannels.createAll(this)
        // Defer non-critical maintenance off the main thread
        appScope.launch {
            runCatching { container.noteRepository.purgeExpiredTrash() }
        }
    }
}
