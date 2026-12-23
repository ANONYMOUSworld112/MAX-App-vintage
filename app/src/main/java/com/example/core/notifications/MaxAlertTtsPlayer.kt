package com.example.core.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import androidx.core.net.toUri
import android.os.Looper
import android.provider.OpenableColumns
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.core.datastore.NotificationAlertMode
import com.example.core.datastore.ReplyLanguage
import com.example.domain.models.ReminderAlertMode
import java.util.Locale

/**
 * Coordinates custom notification/alarm sounds and Android TextToSpeech read-aloud
 * for reminders, alarms, daily briefings, and in-app previews.
 * Uses zero storage permissions — custom URIs come from RingtoneManager picker or SAF OpenDocument.
 */
object MaxAlertTtsPlayer {
    private const val TAG = "MaxAlertTtsPlayer"
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var previewPlayer: MediaPlayer? = null

    @Volatile
    private var previewTts: TextToSpeech? = null

    /**
     * Pure resolver: combines a per-reminder mode with the global Settings default.
     */
    fun resolveEffectiveAlertMode(
        reminderMode: ReminderAlertMode,
        globalDefault: NotificationAlertMode,
    ): NotificationAlertMode = when (reminderMode) {
        ReminderAlertMode.DEFAULT -> globalDefault
        ReminderAlertMode.SOUND -> NotificationAlertMode.SOUND
        ReminderAlertMode.SPEAK -> NotificationAlertMode.SPEAK
        ReminderAlertMode.SOUND_AND_SPEAK -> NotificationAlertMode.SOUND_AND_SPEAK
    }

    /**
     * Pure resolver: chooses custom spoken text when provided, otherwise builds a concise
     * spoken phrase from reminder title and optional notes.
     */
    fun resolveSpokenText(
        customSpokenText: String,
        title: String,
        notes: String = "",
    ): String {
        val custom = customSpokenText.trim()
        if (custom.isNotEmpty()) return custom
        val cleanTitle = title.trim().ifBlank { "Scheduled reminder" }
        val cleanNotes = notes.trim()
        return if (cleanNotes.isNotEmpty()) {
            "$cleanTitle. $cleanNotes"
        } else {
            cleanTitle
        }
    }

    /**
     * Pure resolver: selects per-reminder custom URI, else global default URI, else null.
     */
    fun resolveSoundUriString(
        reminderSoundUri: String?,
        globalDefaultSoundUri: String?,
    ): String? {
        return reminderSoundUri?.takeIf { it.isNotBlank() }
            ?: globalDefaultSoundUri?.takeIf { it.isNotBlank() }
    }

    fun resolveSoundUri(
        reminderSoundUri: String?,
        globalDefaultSoundUri: String?,
        fallbackRingtoneType: Int = RingtoneManager.TYPE_ALARM,
    ): Uri? {
        val chosen = resolveSoundUriString(reminderSoundUri, globalDefaultSoundUri)
        if (!chosen.isNullOrBlank()) {
            return runCatching { chosen.toUri() }.getOrNull()
        }
        return RingtoneManager.getDefaultUri(fallbackRingtoneType)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
    }

    fun resolveSoundTitle(context: Context, uri: Uri?): String {
        if (uri == null) return "System default"
        runCatching {
            val ringtone = RingtoneManager.getRingtone(context, uri)
            val title = ringtone?.getTitle(context)?.trim()
            if (!title.isNullOrEmpty()) return title
        }
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)?.trim()
                        if (!name.isNullOrEmpty()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Custom sound"
    }

    fun localeForLanguage(lang: ReplyLanguage): Locale = when (lang) {
        ReplyLanguage.ENGLISH -> Locale.US
        ReplyLanguage.TELUGU -> Locale("te", "IN")
        ReplyLanguage.HINDI -> Locale("hi", "IN")
        ReplyLanguage.TAMIL -> Locale("ta", "IN")
    }

    /**
     * Plays a notification/alarm sound once (for previews and daily digest notifications).
     */
    @Synchronized
    fun playSoundOnce(
        context: Context,
        soundUri: Uri?,
        fallbackType: Int = RingtoneManager.TYPE_NOTIFICATION,
        usageAlarm: Boolean = false,
        onComplete: (() -> Unit)? = null,
    ) {
        stopSound()
        val appContext = context.applicationContext
        val uri = soundUri
            ?: RingtoneManager.getDefaultUri(fallbackType)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: run {
                onComplete?.let { mainHandler.post(it) }
                return
            }

        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(if (usageAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val mp = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(appContext, uri)
                isLooping = false
                setOnCompletionListener {
                    stopSound()
                    onComplete?.let { cb -> mainHandler.post(cb) }
                }
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "Preview/notification MediaPlayer error what=$what extra=$extra")
                    stopSound()
                    onComplete?.let { cb -> mainHandler.post(cb) }
                    true
                }
                prepare()
                start()
            }
            previewPlayer = mp
        }.onFailure { e ->
            Log.w(TAG, "Failed to play custom sound URI=$uri; falling back to default", e)
            val fallback = RingtoneManager.getDefaultUri(fallbackType)
            if (fallback != null && fallback != uri) {
                playSoundOnce(appContext, fallback, fallbackType, usageAlarm, onComplete)
            } else {
                onComplete?.let { cb -> mainHandler.post(cb) }
            }
        }
    }

    /**
     * Speaks [text] once via Android TextToSpeech with clean lifecycle shutdown on completion.
     */
    @Synchronized
    fun speakOnce(
        context: Context,
        text: String,
        language: ReplyLanguage,
        speechRate: Float = 1.0f,
        usageAlarm: Boolean = false,
        onComplete: (() -> Unit)? = null,
    ) {
        stopTts()
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            onComplete?.let { mainHandler.post(it) }
            return
        }

        val appContext = context.applicationContext
        val utteranceId = "max_alert_tts_${System.currentTimeMillis()}"
        var ttsRef: TextToSpeech? = null
        ttsRef = TextToSpeech(appContext) { status ->
            val engine = ttsRef ?: return@TextToSpeech
            if (status != TextToSpeech.SUCCESS) {
                Log.w(TAG, "TTS init failed with status=$status")
                stopTts()
                onComplete?.let { mainHandler.post(it) }
                return@TextToSpeech
            }
            runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(if (usageAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                engine.setAudioAttributes(attrs)
                engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.5f))
                val desired = localeForLanguage(language)
                val langRes = engine.setLanguage(desired)
                if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                }
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) = Unit
                    override fun onDone(id: String?) {
                        if (id == utteranceId) {
                            mainHandler.post {
                                if (previewTts === engine) stopTts()
                                onComplete?.invoke()
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        if (id == utteranceId) {
                            mainHandler.post {
                                if (previewTts === engine) stopTts()
                                onComplete?.invoke()
                            }
                        }
                    }

                    override fun onError(id: String?, errorCode: Int) {
                        if (id == utteranceId) {
                            mainHandler.post {
                                if (previewTts === engine) stopTts()
                                onComplete?.invoke()
                            }
                        }
                    }
                })
                engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            }.onFailure { e ->
                Log.w(TAG, "Failed to speak alert text", e)
                stopTts()
                onComplete?.let { mainHandler.post(it) }
            }
        }
        previewTts = ttsRef
    }

    @Synchronized
    fun stopSound() {
        runCatching { previewPlayer?.stop() }
        runCatching { previewPlayer?.release() }
        previewPlayer = null
    }

    @Synchronized
    fun stopTts() {
        runCatching { previewTts?.stop() }
        runCatching { previewTts?.shutdown() }
        previewTts = null
    }

    @Synchronized
    fun stopAll() {
        stopSound()
        stopTts()
    }
}
