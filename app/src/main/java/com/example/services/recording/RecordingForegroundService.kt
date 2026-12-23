package com.example.services.recording

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MaxApplication
import com.example.R
import com.example.core.audio.AdtsAacRecorder
import com.example.core.common.MaxConstants
import com.example.core.common.TimeFormatters
import com.example.core.notifications.MaxNotificationChannels
import com.example.core.notifications.MaxNotificationHelper
import com.example.domain.models.ProcessingState
import com.example.features.capture.QuickCaptureActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class RecordingSessionState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedMs: Long = 0L,
    val currentAmplitude: Float = 0.05f,
    val waveformSamples: List<Float> = emptyList(),
    val bookmarksMs: List<Long> = emptyList(),
    val launchRoute: String = "IN_APP",
    val limitWarningShown: Boolean = false,
    val errorMessage: String? = null,
    val lastSavedNoteId: String? = null,
    val lastSavedTooShort: Boolean = false,
)

class RecordingForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recorder: AdtsAacRecorder? = null
    private var activeFile: File? = null
    private var launchRoute: String = "IN_APP"
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var warningTriggered = false
    private var maxLimitMs: Long = MaxConstants.MAX_FREE_RECORDING_MS

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                if (recorder != null && _sessionState.value.isActive && !_sessionState.value.isPaused) {
                    pauseRecordingInternal("Paused due to call or audio interruption")
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        MaxNotificationChannels.createAll(this)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                launchRoute = intent.getStringExtra(MaxConstants.EXTRA_LAUNCH_ROUTE) ?: "IN_APP"
                startRecordingInternal()
            }
            ACTION_PAUSE -> pauseRecordingInternal(null)
            ACTION_RESUME -> resumeRecordingInternal()
            ACTION_BOOKMARK -> addBookmarkInternal()
            ACTION_STOP -> stopAndSaveInternal()
            ACTION_DISCARD -> discardInternal()
            else -> {
                if (!_sessionState.value.isActive) stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startRecordingInternal() {
        if (recorder != null) return
        val container = (applicationContext as MaxApplication).container
        val storage = container.audioStorageManager

        if (!storage.hasSufficientStorage()) {
            _sessionState.update {
                it.copy(
                    isActive = false,
                    errorMessage = "Less than 100 MB storage available. Free space before recording."
                )
            }
            stopSelf()
            return
        }

        val notif = buildForegroundNotification("Recording…", isPaused = false)
        startForeground(MaxNotificationChannels.NOTIF_ID_RECORDING, notif)
        requestAudioFocus()
        performHapticTick()

        val outputFile = storage.createNewRecordingFile()
        activeFile = outputFile
        warningTriggered = false

        _sessionState.value = RecordingSessionState(
            isActive = true,
            isPaused = false,
            elapsedMs = 0L,
            launchRoute = launchRoute,
            lastSavedNoteId = null,
            lastSavedTooShort = false,
        )

        val newRecorder = AdtsAacRecorder(
            outputFile = outputFile,
            onAmplitude = { amp ->
                _sessionState.update { state ->
                    val samples = (state.waveformSamples + amp).takeLast(72)
                    state.copy(currentAmplitude = amp, waveformSamples = samples)
                }
            },
            onElapsedMs = { elapsed ->
                val hitWarning = !warningTriggered &&
                    elapsed >= (maxLimitMs * MaxConstants.RECORDING_WARNING_RATIO).toLong()
                if (hitWarning) warningTriggered = true

                _sessionState.update { state ->
                    state.copy(
                        elapsedMs = elapsed,
                        limitWarningShown = state.limitWarningShown || hitWarning,
                    )
                }
                if (elapsed >= maxLimitMs) {
                    serviceScope.launch { stopAndSaveInternal() }
                }
            },
            onError = { err ->
                Log.e(TAG, "Recorder error: $err")
                _sessionState.update { it.copy(errorMessage = err, isPaused = true) }
                updateNotification("Recording issue — tap to retry", isPaused = true)
            },
        )
        recorder = newRecorder
        newRecorder.start()
    }

    private fun pauseRecordingInternal(reason: String?) {
        recorder?.pause()
        _sessionState.update { it.copy(isPaused = true, errorMessage = reason) }
        updateNotification(reason ?: "Recording paused", isPaused = true)
    }

    private fun resumeRecordingInternal() {
        requestAudioFocus()
        recorder?.resume()
        _sessionState.update { it.copy(isPaused = false, errorMessage = null) }
        updateNotification("Recording…", isPaused = false)
    }

    private fun addBookmarkInternal() {
        val currentMs = recorder?.getElapsedMs() ?: _sessionState.value.elapsedMs
        performHapticTick()
        _sessionState.update { state ->
            state.copy(bookmarksMs = state.bookmarksMs + currentMs)
        }
    }

    private fun stopAndSaveInternal() {
        val currentRecorder = recorder ?: run {
            stopForegroundCompat()
            stopSelf()
            return
        }
        recorder = null
        val file = activeFile
        activeFile = null
        val snapshot = _sessionState.value
        val durationMs = currentRecorder.stop()
        abandonAudioFocus()

        if (file == null || durationMs < MaxConstants.MIN_RECORDING_MS || file.length() < 512L) {
            file?.let { runCatching { it.delete() } }
            _sessionState.value = RecordingSessionState(
                isActive = false,
                lastSavedTooShort = true,
            )
            stopForegroundCompat()
            stopSelf()
            return
        }

        val container = (applicationContext as MaxApplication).container
        serviceScope.launch {
            val prefs = container.preferencesRepository.getSnapshot()
            val initialState = when {
                !prefs.aiProcessingEnabled -> ProcessingState.AUDIO_ONLY
                prefs.aiUsageCount >= prefs.aiMonthlyLimit -> ProcessingState.AUDIO_ONLY
                else -> ProcessingState.PROCESSING
            }

            val noteId = container.noteRepository.saveRecordedNote(
                audioFile = file,
                durationMs = durationMs,
                waveformSamples = snapshot.waveformSamples,
                bookmarkTimestampsMs = snapshot.bookmarksMs,
                launchRoute = snapshot.launchRoute,
                initialState = initialState,
            )

            MaxNotificationHelper.showSavedHeadsUp(
                context = applicationContext,
                noteId = noteId,
                stateLabel = if (initialState == ProcessingState.AUDIO_ONLY) "Audio saved" else "Transcribing",
            )

            _sessionState.value = RecordingSessionState(
                isActive = false,
                lastSavedNoteId = noteId,
                elapsedMs = durationMs,
            )
            stopForegroundCompat()
            stopSelf()
        }
    }

    private fun discardInternal() {
        val currentRecorder = recorder
        recorder = null
        currentRecorder?.stop()
        activeFile?.let { runCatching { it.delete() } }
        activeFile = null
        abandonAudioFocus()
        _sessionState.value = RecordingSessionState(isActive = false)
        stopForegroundCompat()
        stopSelf()
    }

    private fun buildForegroundNotification(contentText: String, isPaused: Boolean) = run {
        val openIntent = Intent(this, QuickCaptureActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPi = PendingIntent.getActivity(
            this,
            10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, RecordingForegroundService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(
            this,
            11,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val toggleIntent = Intent(this, RecordingForegroundService::class.java).apply {
            action = if (isPaused) ACTION_RESUME else ACTION_PAUSE
        }
        val togglePi = PendingIntent.getService(
            this,
            12,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        NotificationCompat.Builder(this, MaxNotificationChannels.CHANNEL_RECORDING)
            .setSmallIcon(R.drawable.ic_tile_record)
            .setContentTitle("MAX Voice Capture")
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPi)
            .addAction(0, if (isPaused) getString(R.string.action_resume) else getString(R.string.action_pause), togglePi)
            .addAction(0, getString(R.string.action_stop), stopPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(text: String, isPaused: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(MaxNotificationChannels.NOTIF_ID_RECORDING, buildForegroundNotification(text, isPaused))
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            focusRequest = req
            am.requestAudioFocus(req)
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
            focusRequest = null
        }
    }

    private fun performHapticTick() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(35L)
            }
        }
    }

    private fun stopForegroundCompat() {
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        recorder?.stop()
        abandonAudioFocus()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "RecordingFgService"
        const val ACTION_START = "com.example.recording.START"
        const val ACTION_PAUSE = "com.example.recording.PAUSE"
        const val ACTION_RESUME = "com.example.recording.RESUME"
        const val ACTION_BOOKMARK = "com.example.recording.BOOKMARK"
        const val ACTION_STOP = "com.example.recording.STOP"
        const val ACTION_DISCARD = "com.example.recording.DISCARD"

        private val _sessionState = MutableStateFlow(RecordingSessionState())
        val sessionState: StateFlow<RecordingSessionState> = _sessionState.asStateFlow()

        fun clearSavedEvent() {
            _sessionState.update { it.copy(lastSavedNoteId = null, lastSavedTooShort = false, errorMessage = null) }
        }

        fun sendCommand(context: Context, action: String, launchRoute: String = "IN_APP") {
            val intent = Intent(context, RecordingForegroundService::class.java).apply {
                this.action = action
                putExtra(MaxConstants.EXTRA_LAUNCH_ROUTE, launchRoute)
            }
            if (action == ACTION_START) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
