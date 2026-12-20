package com.example.features.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.core.datastore.NotificationAlertMode
import com.example.core.datastore.ReplyLanguage
import com.example.core.notifications.MaxAlertTtsPlayer

/**
 * Coordinates alarm sound (custom URI or default USAGE_ALARM), TTS read-aloud loops,
 * and repeating vibration across AlarmReceiver and AlarmActivity.
 * Supports pausing cleanly while "Hear the idea" clip playback runs and resuming or
 * stopping deterministically on Done/Snooze.
 */
object AlarmRingtoneController {
    private const val TAG = "AlarmRingtoneController"
    private const val SPEAK_REPEAT_DELAY_MS = 2_500L
    private val VIBRATION_PATTERN = longArrayOf(0L, 600L, 400L, 600L, 800L)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var activeAlarmId: String? = null
    private var activeMode: NotificationAlertMode = NotificationAlertMode.SOUND
    private var activeSoundUri: Uri? = null
    private var activeSpokenText: String = ""
    private var activeLanguage: ReplyLanguage = ReplyLanguage.ENGLISH
    private var activeSpeechRate: Float = 1.0f

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var pausedForClip = false
    private var repeatRunnable: Runnable? = null
    private var isLoopRunning = false

    @Synchronized
    fun start(
        context: Context,
        alarmId: String,
        alertMode: NotificationAlertMode = NotificationAlertMode.SOUND,
        soundUri: Uri? = null,
        spokenText: String = "",
        language: ReplyLanguage = ReplyLanguage.ENGLISH,
        speechRate: Float = 1.0f,
    ) {
        if (activeAlarmId == alarmId && (mediaPlayer?.isPlaying == true || isLoopRunning)) {
            return
        }
        stopInternal()
        activeAlarmId = alarmId
        activeMode = alertMode
        activeSoundUri = soundUri
        activeSpokenText = spokenText.ifBlank { "Scheduled reminder" }
        activeLanguage = language
        activeSpeechRate = speechRate.coerceIn(0.6f, 1.5f)
        pausedForClip = false

        val appContext = context.applicationContext
        startAudioForMode(appContext)
        startVibration(appContext)
    }

    @Synchronized
    fun pauseForClip() {
        pausedForClip = true
        cancelRepeat()
        MaxAlertTtsPlayer.stopTts()
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            } else {
                mediaPlayer?.stop()
                mediaPlayer?.release()
                mediaPlayer = null
            }
        }
        runCatching { vibrator?.cancel() }
    }

    @Synchronized
    fun resumeAfterClip(context: Context) {
        if (activeAlarmId == null || !pausedForClip) return
        pausedForClip = false
        val appContext = context.applicationContext
        val mp = mediaPlayer
        if (activeMode == NotificationAlertMode.SOUND && mp != null) {
            runCatching { mp.start() }.onFailure { startAudioForMode(appContext) }
        } else {
            startAudioForMode(appContext)
        }
        startVibration(appContext)
    }

    @Synchronized
    fun stop(alarmId: String? = null) {
        if (alarmId != null && activeAlarmId != null && activeAlarmId != alarmId) {
            return
        }
        stopInternal()
    }

    private fun startAudioForMode(appContext: Context) {
        cancelRepeat()
        when (activeMode) {
            NotificationAlertMode.SOUND -> {
                isLoopRunning = false
                startLoopingSound(appContext, activeSoundUri)
            }
            NotificationAlertMode.SPEAK -> {
                isLoopRunning = true
                speakLoopTurn(appContext, playChimeFirst = false)
            }
            NotificationAlertMode.SOUND_AND_SPEAK -> {
                isLoopRunning = true
                speakLoopTurn(appContext, playChimeFirst = true)
            }
        }
    }

    private fun speakLoopTurn(appContext: Context, playChimeFirst: Boolean) {
        val currentId = activeAlarmId ?: return
        if (pausedForClip || !isLoopRunning) return

        val speakBlock = {
            if (activeAlarmId == currentId && !pausedForClip && isLoopRunning) {
                MaxAlertTtsPlayer.speakOnce(
                    context = appContext,
                    text = activeSpokenText,
                    language = activeLanguage,
                    speechRate = activeSpeechRate,
                    usageAlarm = true,
                    onComplete = {
                        scheduleNextLoop(appContext, currentId, playChimeFirst)
                    },
                )
            }
        }

        if (playChimeFirst) {
            playSingleChime(appContext, activeSoundUri) {
                speakBlock()
            }
        } else {
            speakBlock()
        }
    }

    private fun scheduleNextLoop(appContext: Context, alarmId: String, playChimeFirst: Boolean) {
        cancelRepeat()
        val runnable = Runnable {
            synchronized(this) {
                if (activeAlarmId == alarmId && !pausedForClip && isLoopRunning) {
                    speakLoopTurn(appContext, playChimeFirst)
                }
            }
        }
        repeatRunnable = runnable
        mainHandler.postDelayed(runnable, SPEAK_REPEAT_DELAY_MS)
    }

    private fun cancelRepeat() {
        repeatRunnable?.let { mainHandler.removeCallbacks(it) }
        repeatRunnable = null
    }

    private fun stopInternal() {
        activeAlarmId = null
        pausedForClip = false
        isLoopRunning = false
        cancelRepeat()
        MaxAlertTtsPlayer.stopTts()
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun fallbackAlarmUri(): Uri? =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

    private fun startLoopingSound(context: Context, preferredUri: Uri?) {
        val uri = preferredUri ?: fallbackAlarmUri() ?: return
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val mp = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(context, uri)
                isLooping = true
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "Alarm MediaPlayer error what=$what extra=$extra")
                    false
                }
                prepare()
                start()
            }
            mediaPlayer = mp
        }.onFailure { e ->
            Log.e(TAG, "Failed to start looping alarm sound for uri=$uri", e)
            val fallback = fallbackAlarmUri()
            if (fallback != null && fallback != uri) {
                startLoopingSound(context, fallback)
            }
        }
    }

    private fun playSingleChime(context: Context, preferredUri: Uri?, onDone: () -> Unit) {
        val uri = preferredUri
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: fallbackAlarmUri()
        if (uri == null) {
            onDone()
            return
        }
        runCatching {
            mediaPlayer?.release()
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val capRunnable = Runnable {
                synchronized(this) {
                    runCatching {
                        mediaPlayer?.stop()
                        mediaPlayer?.release()
                    }
                    mediaPlayer = null
                    onDone()
                }
            }
            val mp = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(context, uri)
                isLooping = false
                setOnCompletionListener {
                    mainHandler.removeCallbacks(capRunnable)
                    synchronized(this@AlarmRingtoneController) {
                        runCatching { release() }
                        if (mediaPlayer === this) mediaPlayer = null
                    }
                    mainHandler.post(onDone)
                }
                setOnErrorListener { _, _, _ ->
                    mainHandler.removeCallbacks(capRunnable)
                    synchronized(this@AlarmRingtoneController) {
                        runCatching { release() }
                        if (mediaPlayer === this) mediaPlayer = null
                    }
                    mainHandler.post(onDone)
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            // Guard against long ringtone tracks blocking the spoken message
            mainHandler.postDelayed(capRunnable, 3_000L)
        }.onFailure { e ->
            Log.w(TAG, "Failed to play chime before TTS", e)
            mainHandler.post(onDone)
        }
    }

    private fun startVibration(context: Context) {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                mgr.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (!vib.hasVibrator()) return
            vibrator = vib
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                @Suppress("DEPRECATION")
                vib.vibrate(VibrationEffect.createWaveform(VIBRATION_PATTERN, 0), attrs)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(VIBRATION_PATTERN, 0)
            }
        }.onFailure { e ->
            Log.w(TAG, "Failed to start alarm vibration", e)
        }
    }
}
