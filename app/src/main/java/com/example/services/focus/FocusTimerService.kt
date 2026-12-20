package com.example.services.focus

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.MaxApplication
import com.example.R
import com.example.core.common.MaxConstants
import com.example.core.datastore.NotificationAlertMode
import com.example.core.notifications.MaxAlertTtsPlayer
import com.example.core.notifications.MaxNotificationChannels
import com.example.data.repository.FocusRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class FocusPhase(val label: String) {
    FOCUS("FOCUS"),
    SHORT_BREAK("SHORT BREAK"),
    LONG_BREAK("LONG BREAK"),
}

data class FocusTimerState(
    val isActive: Boolean = false,
    val isRunning: Boolean = false,
    val phase: FocusPhase = FocusPhase.FOCUS,
    val title: String = "Deep focus session",
    val linkedType: String = FocusRepository.LINK_STANDALONE,
    val linkedId: String? = null,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val pomodoroEnabled: Boolean = true,
    val markLinkedDoneOnFinish: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val totalPhaseSeconds: Int = 25 * 60,
    val elapsedFocusSeconds: Int = 0,
    val completedCycles: Int = 0,
    val statusBanner: String? = null,
)

class FocusTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var phaseEndElapsedMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        MaxNotificationChannels.createAll(this)
        when (intent?.action) {
            MaxConstants.ACTION_FOCUS_START -> {
                val title = intent.getStringExtra(MaxConstants.EXTRA_FOCUS_TITLE)
                    ?.takeIf { it.isNotBlank() } ?: "Deep focus session"
                val linkType = intent.getStringExtra(MaxConstants.EXTRA_FOCUS_LINK_TYPE)
                    ?.takeIf { it.isNotBlank() } ?: FocusRepository.LINK_STANDALONE
                val linkId = intent.getStringExtra(MaxConstants.EXTRA_FOCUS_LINK_ID)
                val focusMin = intent.getIntExtra(MaxConstants.EXTRA_FOCUS_MINUTES, 25).coerceIn(1, 180)
                val shortBreakMin = intent.getIntExtra(MaxConstants.EXTRA_FOCUS_BREAK_MINUTES, 5).coerceIn(1, 30)
                val longBreakMin = intent.getIntExtra(MaxConstants.EXTRA_FOCUS_LONG_BREAK_MINUTES, 15).coerceIn(5, 60)
                val pomodoro = intent.getBooleanExtra(MaxConstants.EXTRA_FOCUS_POMODORO, true)
                val markDone = intent.getBooleanExtra(MaxConstants.EXTRA_FOCUS_MARK_DONE, false)

                val totalSec = focusMin * 60
                _state.value = FocusTimerState(
                    isActive = true,
                    isRunning = true,
                    phase = FocusPhase.FOCUS,
                    title = title,
                    linkedType = linkType,
                    linkedId = linkId,
                    focusMinutes = focusMin,
                    shortBreakMinutes = shortBreakMin,
                    longBreakMinutes = longBreakMin,
                    pomodoroEnabled = pomodoro,
                    markLinkedDoneOnFinish = markDone,
                    remainingSeconds = totalSec,
                    totalPhaseSeconds = totalSec,
                    elapsedFocusSeconds = 0,
                    completedCycles = _state.value.completedCycles,
                    statusBanner = null,
                )
                phaseEndElapsedMs = SystemClock.elapsedRealtime() + totalSec * 1_000L
                promoteForeground()
                startTickLoop()
            }

            MaxConstants.ACTION_FOCUS_PAUSE -> {
                if (_state.value.isActive && _state.value.isRunning) {
                    tickJob?.cancel()
                    val rem = ((phaseEndElapsedMs - SystemClock.elapsedRealtime()) / 1_000L)
                        .toInt()
                        .coerceAtLeast(1)
                    _state.value = _state.value.copy(isRunning = false, remainingSeconds = rem)
                    updateNotification()
                }
            }

            MaxConstants.ACTION_FOCUS_RESUME -> {
                if (_state.value.isActive && !_state.value.isRunning) {
                    val rem = _state.value.remainingSeconds.coerceAtLeast(1)
                    phaseEndElapsedMs = SystemClock.elapsedRealtime() + rem * 1_000L
                    _state.value = _state.value.copy(isRunning = true, statusBanner = null)
                    promoteForeground()
                    startTickLoop()
                }
            }

            MaxConstants.ACTION_FOCUS_SKIP_PHASE -> {
                if (_state.value.isActive) {
                    tickJob?.cancel()
                    advancePhase(logCurrentFocus = _state.value.phase == FocusPhase.FOCUS && _state.value.elapsedFocusSeconds >= 10, wasNaturalComplete = false)
                }
            }

            MaxConstants.ACTION_FOCUS_STOP -> {
                val savePartial = intent.getBooleanExtra("save_partial", false)
                tickJob?.cancel()
                val cur = _state.value
                if (savePartial && cur.phase == FocusPhase.FOCUS && cur.elapsedFocusSeconds >= 10) {
                    serviceScope.launch {
                        persistFocusSession(cur, wasCompleted = false)
                        clearAndStop("Saved ${((cur.elapsedFocusSeconds + 59) / 60).coerceAtLeast(1)} min focus session.")
                    }
                } else {
                    clearAndStop(null)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (_state.value.isActive && _state.value.isRunning) {
                val nowElapsed = SystemClock.elapsedRealtime()
                val remMs = phaseEndElapsedMs - nowElapsed
                val remSec = ((remMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
                val cur = _state.value
                val nextElapsedFocus = if (cur.phase == FocusPhase.FOCUS) {
                    (cur.totalPhaseSeconds - remSec).coerceAtLeast(cur.elapsedFocusSeconds)
                } else {
                    cur.elapsedFocusSeconds
                }

                if (remSec != cur.remainingSeconds || nextElapsedFocus != cur.elapsedFocusSeconds) {
                    _state.value = cur.copy(
                        remainingSeconds = remSec,
                        elapsedFocusSeconds = nextElapsedFocus,
                    )
                    updateNotification()
                }

                if (remMs <= 0L) {
                    advancePhase(logCurrentFocus = cur.phase == FocusPhase.FOCUS, wasNaturalComplete = true)
                    break
                }
                delay(500L)
            }
        }
    }

    private fun advancePhase(logCurrentFocus: Boolean, wasNaturalComplete: Boolean) {
        val cur = _state.value
        serviceScope.launch {
            if (logCurrentFocus) {
                val actual = if (wasNaturalComplete) {
                    cur.elapsedFocusSeconds.coerceAtLeast(cur.focusMinutes * 60)
                } else {
                    cur.elapsedFocusSeconds
                }
                persistFocusSession(cur.copy(elapsedFocusSeconds = actual), wasCompleted = wasNaturalComplete)
            }

            val nextTransition = computeNextPhase(
                currentPhase = cur.phase,
                completedCycles = cur.completedCycles,
                pomodoroEnabled = cur.pomodoroEnabled,
                focusMinutes = cur.focusMinutes,
                shortBreakMinutes = cur.shortBreakMinutes,
                longBreakMinutes = cur.longBreakMinutes,
            )

            if (wasNaturalComplete) {
                notifyAndAlertPhaseComplete(cur, nextTransition.phase)
            }

            if (nextTransition.phase == FocusPhase.FOCUS && !cur.pomodoroEnabled && wasNaturalComplete) {
                clearAndStop("Completed ${cur.focusMinutes} min on \"${cur.title}\".")
                return@launch
            }

            if (nextTransition.phase == FocusPhase.FOCUS && cur.phase != FocusPhase.FOCUS && wasNaturalComplete) {
                // Break just finished — stay ready in foreground or stop service cleanly.
                _state.value = cur.copy(
                    isActive = false,
                    isRunning = false,
                    phase = FocusPhase.FOCUS,
                    remainingSeconds = cur.focusMinutes * 60,
                    totalPhaseSeconds = cur.focusMinutes * 60,
                    elapsedFocusSeconds = 0,
                    completedCycles = nextTransition.completedCycles,
                    statusBanner = "Break complete. Ready for your next focus block.",
                )
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return@launch
            }

            val nextSec = nextTransition.durationMinutes * 60
            phaseEndElapsedMs = SystemClock.elapsedRealtime() + nextSec * 1_000L
            _state.value = cur.copy(
                isActive = true,
                isRunning = true,
                phase = nextTransition.phase,
                remainingSeconds = nextSec,
                totalPhaseSeconds = nextSec,
                elapsedFocusSeconds = 0,
                completedCycles = nextTransition.completedCycles,
                statusBanner = when (nextTransition.phase) {
                    FocusPhase.SHORT_BREAK -> "Focus logged! Short ${nextTransition.durationMinutes} min break started."
                    FocusPhase.LONG_BREAK -> "4-cycle streak! Long ${nextTransition.durationMinutes} min break started."
                    FocusPhase.FOCUS -> "Next focus block started."
                },
            )
            promoteForeground()
            startTickLoop()
        }
    }

    private suspend fun persistFocusSession(snapshot: FocusTimerState, wasCompleted: Boolean) {
        val app = application as? MaxApplication ?: return
        val prefs = app.container.preferencesRepository.getSnapshot()
        runCatching {
            app.container.focusRepository.recordSession(
                title = snapshot.title,
                linkedType = snapshot.linkedType,
                linkedId = snapshot.linkedId,
                workspaceMode = prefs.activeWorkspace,
                durationMinutes = snapshot.focusMinutes,
                actualSeconds = snapshot.elapsedFocusSeconds,
                wasCompleted = wasCompleted,
            )
            if (wasCompleted && snapshot.markLinkedDoneOnFinish && !snapshot.linkedId.isNullOrBlank()) {
                when (snapshot.linkedType) {
                    FocusRepository.LINK_TASK -> {
                        app.container.actionRepository.setCompleted(snapshot.linkedId, true)
                    }
                    FocusRepository.LINK_STUDY -> {
                        app.container.intelligenceRepository.recordStudyReview(snapshot.linkedId, "MEDIUM")
                        app.container.preferencesRepository.recordStudyReviewForStreak()
                    }
                }
            }
        }
    }

    private suspend fun notifyAndAlertPhaseComplete(finished: FocusTimerState, nextPhase: FocusPhase) {
        val app = application as? MaxApplication ?: return
        val prefs = app.container.preferencesRepository.getSnapshot()

        val title = when (finished.phase) {
            FocusPhase.FOCUS -> "Focus block complete"
            FocusPhase.SHORT_BREAK, FocusPhase.LONG_BREAK -> "Break finished"
        }
        val body = when {
            finished.phase == FocusPhase.FOCUS && nextPhase != FocusPhase.FOCUS ->
                "Logged ${finished.focusMinutes} min on \"${finished.title}\". Enjoy a ${
                    if (nextPhase == FocusPhase.LONG_BREAK) finished.longBreakMinutes else finished.shortBreakMinutes
                } min break."
            finished.phase == FocusPhase.FOCUS ->
                "Logged ${finished.focusMinutes} min on \"${finished.title}\"."
            else ->
                "Ready to resume \"${finished.title}\"?"
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MaxConstants.EXTRA_NAVIGATE_TO, MaxConstants.NAV_TARGET_FOCUS)
        }
        val openPi = PendingIntent.getActivity(
            this,
            MaxNotificationChannels.NOTIF_ID_FOCUS_DONE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val doneNotif = NotificationCompat.Builder(this, MaxNotificationChannels.CHANNEL_FOCUS_DONE)
            .setSmallIcon(R.drawable.ic_tile_record)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openPi)
            .build()

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(MaxNotificationChannels.NOTIF_ID_FOCUS_DONE, doneNotif)

        val soundUri = MaxAlertTtsPlayer.resolveSoundUri(
            reminderSoundUri = null,
            globalDefaultSoundUri = prefs.defaultNotificationSoundUri,
            fallbackRingtoneType = RingtoneManager.TYPE_NOTIFICATION,
        )
        when (prefs.defaultAlertMode) {
            NotificationAlertMode.SOUND -> MaxAlertTtsPlayer.playSoundOnce(
                context = this,
                soundUri = soundUri,
                fallbackType = RingtoneManager.TYPE_NOTIFICATION,
                usageAlarm = false,
            )
            NotificationAlertMode.SPEAK -> MaxAlertTtsPlayer.speakOnce(
                context = this,
                text = body,
                language = prefs.replyLanguage,
                speechRate = prefs.ttsSpeechRate,
                usageAlarm = false,
            )
            NotificationAlertMode.SOUND_AND_SPEAK -> MaxAlertTtsPlayer.playSoundOnce(
                context = this,
                soundUri = soundUri,
                fallbackType = RingtoneManager.TYPE_NOTIFICATION,
                usageAlarm = false,
                onComplete = {
                    MaxAlertTtsPlayer.speakOnce(
                        context = this,
                        text = body,
                        language = prefs.replyLanguage,
                        speechRate = prefs.ttsSpeechRate,
                        usageAlarm = false,
                    )
                },
            )
        }
    }

    private fun promoteForeground() {
        val notif = buildOngoingNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                MaxNotificationChannels.NOTIF_ID_FOCUS,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(MaxNotificationChannels.NOTIF_ID_FOCUS, notif)
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(MaxNotificationChannels.NOTIF_ID_FOCUS, buildOngoingNotification())
    }

    private fun buildOngoingNotification(): Notification {
        val cur = _state.value
        val mins = cur.remainingSeconds / 60
        val secs = cur.remainingSeconds % 60
        val clock = "%02d:%02d".format(mins, secs)

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MaxConstants.EXTRA_NAVIGATE_TO, MaxConstants.NAV_TARGET_FOCUS)
        }
        val openPi = PendingIntent.getActivity(
            this,
            501,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val toggleAction = if (cur.isRunning) MaxConstants.ACTION_FOCUS_PAUSE else MaxConstants.ACTION_FOCUS_RESUME
        val togglePi = PendingIntent.getService(
            this,
            502,
            Intent(this, FocusTimerService::class.java).apply { action = toggleAction },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopPi = PendingIntent.getService(
            this,
            503,
            Intent(this, FocusTimerService::class.java).apply {
                action = MaxConstants.ACTION_FOCUS_STOP
                putExtra("save_partial", cur.phase == FocusPhase.FOCUS && cur.elapsedFocusSeconds >= 10)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(this, MaxNotificationChannels.CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_tile_record)
            .setContentTitle("${cur.phase.label} · $clock")
            .setContentText(cur.title)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setProgress(cur.totalPhaseSeconds.coerceAtLeast(1), (cur.totalPhaseSeconds - cur.remainingSeconds).coerceAtLeast(0), false)
            .setContentIntent(openPi)
            .addAction(0, if (cur.isRunning) getString(R.string.action_pause) else getString(R.string.action_resume), togglePi)
            .addAction(0, getString(R.string.action_stop), stopPi)

        if (cur.pomodoroEnabled) {
            val skipPi = PendingIntent.getService(
                this,
                504,
                Intent(this, FocusTimerService::class.java).apply { action = MaxConstants.ACTION_FOCUS_SKIP_PHASE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Skip", skipPi)
        }

        return builder.build()
    }

    private fun clearAndStop(banner: String?) {
        val cur = _state.value
        _state.value = cur.copy(
            isActive = false,
            isRunning = false,
            phase = FocusPhase.FOCUS,
            remainingSeconds = cur.focusMinutes * 60,
            totalPhaseSeconds = cur.focusMinutes * 60,
            elapsedFocusSeconds = 0,
            statusBanner = banner,
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        tickJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    data class PhaseTransition(
        val phase: FocusPhase,
        val durationMinutes: Int,
        val completedCycles: Int,
    )

    companion object {
        private val _state = MutableStateFlow(FocusTimerState())
        val timerState: StateFlow<FocusTimerState> = _state.asStateFlow()

        /**
         * Pure Pomodoro cycle transition helper:
         * After every 4 completed focus cycles, enters LONG_BREAK; otherwise SHORT_BREAK.
         */
        fun computeNextPhase(
            currentPhase: FocusPhase,
            completedCycles: Int,
            pomodoroEnabled: Boolean,
            focusMinutes: Int,
            shortBreakMinutes: Int,
            longBreakMinutes: Int,
        ): PhaseTransition {
            return if (currentPhase == FocusPhase.FOCUS) {
                val nextCycles = completedCycles + 1
                if (!pomodoroEnabled) {
                    PhaseTransition(FocusPhase.FOCUS, focusMinutes, nextCycles)
                } else if (nextCycles % 4 == 0) {
                    PhaseTransition(FocusPhase.LONG_BREAK, longBreakMinutes, nextCycles)
                } else {
                    PhaseTransition(FocusPhase.SHORT_BREAK, shortBreakMinutes, nextCycles)
                }
            } else {
                PhaseTransition(FocusPhase.FOCUS, focusMinutes, completedCycles)
            }
        }

        fun startFocus(
            context: Context,
            title: String,
            linkedType: String,
            linkedId: String?,
            focusMinutes: Int,
            shortBreakMinutes: Int,
            longBreakMinutes: Int,
            pomodoroEnabled: Boolean,
            markLinkedDone: Boolean,
        ) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = MaxConstants.ACTION_FOCUS_START
                putExtra(MaxConstants.EXTRA_FOCUS_TITLE, title)
                putExtra(MaxConstants.EXTRA_FOCUS_LINK_TYPE, linkedType)
                putExtra(MaxConstants.EXTRA_FOCUS_LINK_ID, linkedId)
                putExtra(MaxConstants.EXTRA_FOCUS_MINUTES, focusMinutes)
                putExtra(MaxConstants.EXTRA_FOCUS_BREAK_MINUTES, shortBreakMinutes)
                putExtra(MaxConstants.EXTRA_FOCUS_LONG_BREAK_MINUTES, longBreakMinutes)
                putExtra(MaxConstants.EXTRA_FOCUS_POMODORO, pomodoroEnabled)
                putExtra(MaxConstants.EXTRA_FOCUS_MARK_DONE, markLinkedDone)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun pause(context: Context) {
            context.startService(Intent(context, FocusTimerService::class.java).apply {
                action = MaxConstants.ACTION_FOCUS_PAUSE
            })
        }

        fun resume(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = MaxConstants.ACTION_FOCUS_RESUME
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun skipPhase(context: Context) {
            context.startService(Intent(context, FocusTimerService::class.java).apply {
                action = MaxConstants.ACTION_FOCUS_SKIP_PHASE
            })
        }

        fun stop(context: Context, savePartial: Boolean) {
            context.startService(Intent(context, FocusTimerService::class.java).apply {
                action = MaxConstants.ACTION_FOCUS_STOP
                putExtra("save_partial", savePartial)
            })
        }

        fun clearBanner() {
            _state.value = _state.value.copy(statusBanner = null)
        }
    }
}
