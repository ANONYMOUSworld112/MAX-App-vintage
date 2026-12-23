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
import com.example.MaxApplication
import com.example.core.datastore.MaxUserPreferences
import com.example.core.datastore.NotificationAlertMode
import com.example.core.datastore.ReplyLanguage
import com.example.core.datastore.VoiceProvider
import com.example.domain.models.ReminderAlertMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/**
 * Coordinates custom notification/alarm sounds and Android TextToSpeech read-aloud
 * for reminders, alarms, daily briefings, and in-app previews.
 * Uses zero storage permissions — custom URIs come from RingtoneManager picker or SAF OpenDocument.
 */
object MaxAlertTtsPlayer {
    private const val TAG = "MaxAlertTtsPlayer"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val cloudScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var previewPlayer: MediaPlayer? = null

    @Volatile
    private var previewTts: TextToSpeech? = null

    @Volatile
    private var cloudTtsJob: Job? = null

    @Volatile
    private var cloudMediaPlayer: MediaPlayer? = null

    @Volatile
    private var activeVoicePrefs: MaxUserPreferences? = null

    fun syncVoicePreferences(prefs: MaxUserPreferences) {
        activeVoicePrefs = prefs
    }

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
        ReplyLanguage.TELUGU -> Locale.forLanguageTag("te-IN")
        ReplyLanguage.HINDI -> Locale.forLanguageTag("hi-IN")
        ReplyLanguage.TAMIL -> Locale.forLanguageTag("ta-IN")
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
     * Speaks [text] once via the configured Voice API provider (Gemini TTS, ElevenLabs,
     * OpenAI TTS), falling back smoothly to on-device Android TextToSpeech if no key is
     * configured or if the network request fails.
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
        val cachedPrefs = activeVoicePrefs
        val provider = cachedPrefs?.voiceProvider ?: VoiceProvider.SYSTEM_TTS
        if (provider != VoiceProvider.SYSTEM_TTS && cachedPrefs != null) {
            val started = tryCloudSpeak(
                appContext = appContext,
                text = cleanText,
                prefs = cachedPrefs,
                usageAlarm = usageAlarm,
                onStatus = null,
                onComplete = onComplete,
                fallbackToSystem = {
                    mainHandler.post {
                        speakSystemTtsOnce(appContext, cleanText, language, speechRate, usageAlarm, onComplete)
                    }
                },
            )
            if (started) return
        }

        // If prefs weren't synced yet (e.g., cold boot AlarmReceiver), read quickly in background
        if (cachedPrefs == null && appContext is MaxApplication) {
            cloudTtsJob = cloudScope.launch {
                val snap = runCatching { appContext.container.preferencesRepository.getSnapshot() }.getOrNull()
                if (snap != null) {
                    activeVoicePrefs = snap
                    if (snap.voiceProvider != VoiceProvider.SYSTEM_TTS) {
                        val ok = tryCloudSpeakSuspended(appContext, cleanText, snap, usageAlarm, onComplete)
                        if (ok) return@launch
                    }
                }
                mainHandler.post {
                    speakSystemTtsOnce(appContext, cleanText, language, speechRate, usageAlarm, onComplete)
                }
            }
            return
        }

        speakSystemTtsOnce(appContext, cleanText, language, speechRate, usageAlarm, onComplete)
    }

    /**
     * Tests the chosen voice provider directly from Settings and surfaces live status text.
     */
    fun previewVoiceWithStatus(
        context: Context,
        text: String,
        prefs: MaxUserPreferences,
        onStatus: (String, Boolean) -> Unit,
        onComplete: () -> Unit,
    ) {
        stopTts()
        val cleanText = text.trim().ifBlank { "Hello! This is MAX speaking." }
        val appContext = context.applicationContext
        if (prefs.voiceProvider == VoiceProvider.SYSTEM_TTS) {
            mainHandler.post { onStatus("Playing with on-device Android TTS…", false) }
            speakSystemTtsOnce(
                context = appContext,
                cleanText = cleanText,
                language = prefs.replyLanguage,
                speechRate = prefs.ttsSpeechRate,
                usageAlarm = false,
                onComplete = {
                    onStatus("Played using on-device TTS.", false)
                    onComplete()
                },
            )
            return
        }
        val started = tryCloudSpeak(
            appContext = appContext,
            text = cleanText,
            prefs = prefs,
            usageAlarm = false,
            onStatus = onStatus,
            onComplete = onComplete,
            fallbackToSystem = {
                mainHandler.post {
                    speakSystemTtsOnce(
                        context = appContext,
                        cleanText = cleanText,
                        language = prefs.replyLanguage,
                        speechRate = prefs.ttsSpeechRate,
                        usageAlarm = false,
                        onComplete = onComplete,
                    )
                }
            },
        )
        if (!started) {
            onStatus("No API key saved for ${prefs.voiceProvider.label}. Falling back to Android TTS.", true)
            speakSystemTtsOnce(appContext, cleanText, prefs.replyLanguage, prefs.ttsSpeechRate, false, onComplete)
        }
    }

    private fun selectedVoiceId(prefs: MaxUserPreferences): String = when (prefs.voiceProvider) {
        VoiceProvider.GEMINI_TTS -> prefs.geminiTtsVoice
        VoiceProvider.ELEVENLABS -> prefs.elevenLabsVoiceId
        VoiceProvider.OPENAI_TTS -> prefs.openAiTtsVoice
        VoiceProvider.SYSTEM_TTS -> "system"
    }

    /**
     * Pre-synthesizes and persists a cloud voice clip for an upcoming alarm reminder
     * so it plays instantaneously offline with zero network dependency when the alarm fires.
     */
    fun precacheAlarmVoice(context: Context, prefs: MaxUserPreferences, text: String) {
        val cleanText = text.trim()
        if (cleanText.isEmpty() || prefs.voiceProvider == VoiceProvider.SYSTEM_TTS) return
        val appContext = context.applicationContext
        val voice = selectedVoiceId(prefs)
        val hasKey = when (prefs.voiceProvider) {
            VoiceProvider.SYSTEM_TTS -> false
            VoiceProvider.GEMINI_TTS -> prefs.decryptedCustomGeminiApiKey().isNotBlank()
            VoiceProvider.ELEVENLABS -> prefs.decryptedElevenLabsApiKey().isNotBlank()
            VoiceProvider.OPENAI_TTS -> prefs.decryptedOpenAiApiKey().isNotBlank()
        }
        if (!hasKey) return
        cloudScope.launch {
            if (CloudVoiceApiClient.getCachedAlarmAudioFile(appContext, prefs.voiceProvider.name, voice, cleanText) != null) {
                return@launch
            }
            synthesizeForProvider(appContext, cleanText, prefs, cacheForAlarm = true)
        }
    }

    private fun tryCloudSpeak(
        appContext: Context,
        text: String,
        prefs: MaxUserPreferences,
        usageAlarm: Boolean,
        onStatus: ((String, Boolean) -> Unit)?,
        onComplete: (() -> Unit)?,
        fallbackToSystem: () -> Unit,
    ): Boolean {
        val hasKey = when (prefs.voiceProvider) {
            VoiceProvider.SYSTEM_TTS -> false
            VoiceProvider.GEMINI_TTS -> prefs.decryptedCustomGeminiApiKey().isNotBlank()
            VoiceProvider.ELEVENLABS -> prefs.decryptedElevenLabsApiKey().isNotBlank()
            VoiceProvider.OPENAI_TTS -> prefs.decryptedOpenAiApiKey().isNotBlank()
        }
        if (!hasKey) return false

        val cached = CloudVoiceApiClient.getCachedAlarmAudioFile(
            context = appContext,
            provider = prefs.voiceProvider.name,
            voice = selectedVoiceId(prefs),
            text = text,
        )
        if (cached != null) {
            mainHandler.post {
                onStatus?.invoke("Playing cached ${prefs.voiceProvider.label} clip (offline ready).", false)
                playSynthesizedFile(appContext, cached, usageAlarm, onComplete, fallbackToSystem)
            }
            return true
        }

        cloudTtsJob = cloudScope.launch {
            onStatus?.let { cb -> mainHandler.post { cb("Generating audio via ${prefs.voiceProvider.label}…", false) } }
            val result = synthesizeForProvider(appContext, text, prefs, cacheForAlarm = usageAlarm)
            result.onSuccess { file ->
                mainHandler.post {
                    onStatus?.invoke("Playing via ${prefs.voiceProvider.label}.", false)
                    playSynthesizedFile(appContext, file, usageAlarm, onComplete, fallbackToSystem)
                }
            }.onFailure { err ->
                Log.w(TAG, "Cloud TTS (${prefs.voiceProvider}) failed; falling back to Android TTS: ${err.message}")
                onStatus?.let { cb ->
                    mainHandler.post {
                        cb("${err.message ?: "Voice API failed."} Using Android TTS fallback.", true)
                    }
                }
                fallbackToSystem()
            }
        }
        return true
    }

    private suspend fun tryCloudSpeakSuspended(
        appContext: Context,
        text: String,
        prefs: MaxUserPreferences,
        usageAlarm: Boolean,
        onComplete: (() -> Unit)?,
    ): Boolean {
        val cached = CloudVoiceApiClient.getCachedAlarmAudioFile(
            context = appContext,
            provider = prefs.voiceProvider.name,
            voice = selectedVoiceId(prefs),
            text = text,
        )
        val file = cached ?: synthesizeForProvider(appContext, text, prefs, cacheForAlarm = usageAlarm).getOrNull() ?: return false
        mainHandler.post {
            playSynthesizedFile(appContext, file, usageAlarm, onComplete) {
                speakSystemTtsOnce(appContext, text, prefs.replyLanguage, prefs.ttsSpeechRate, usageAlarm, onComplete)
            }
        }
        return true
    }

    private suspend fun synthesizeForProvider(
        appContext: Context,
        text: String,
        prefs: MaxUserPreferences,
        cacheForAlarm: Boolean = false,
    ): Result<File> {
        val result = when (prefs.voiceProvider) {
            VoiceProvider.GEMINI_TTS -> CloudVoiceApiClient.synthesizeGeminiTtsToFile(
                context = appContext,
                apiKey = prefs.decryptedCustomGeminiApiKey(),
                text = text,
                voiceName = prefs.geminiTtsVoice,
            )
            VoiceProvider.ELEVENLABS -> CloudVoiceApiClient.synthesizeElevenLabsToFile(
                context = appContext,
                apiKey = prefs.decryptedElevenLabsApiKey(),
                text = text,
                voiceId = prefs.elevenLabsVoiceId,
            )
            VoiceProvider.OPENAI_TTS -> CloudVoiceApiClient.synthesizeOpenAiToFile(
                context = appContext,
                apiKey = prefs.decryptedOpenAiApiKey(),
                text = text,
                voice = prefs.openAiTtsVoice,
            )
            VoiceProvider.SYSTEM_TTS -> Result.failure(IllegalStateException("System TTS selected"))
        }
        if (cacheForAlarm) {
            val rawFile = result.getOrNull()
            if (rawFile != null) {
                val cached = CloudVoiceApiClient.saveAlarmAudioToCache(
                    context = appContext,
                    provider = prefs.voiceProvider.name,
                    voice = selectedVoiceId(prefs),
                    text = text,
                    sourceFile = rawFile,
                )
                if (cached != null) return Result.success(cached)
            }
        }
        return result
    }

    @Synchronized
    private fun playSynthesizedFile(
        appContext: Context,
        file: File,
        usageAlarm: Boolean,
        onComplete: (() -> Unit)?,
        onFailure: () -> Unit,
    ) {
        stopCloudMediaOnly()
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(if (usageAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val mp = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(file.absolutePath)
                isLooping = false
                setOnCompletionListener {
                    stopCloudMediaOnly()
                    onComplete?.let { cb -> mainHandler.post(cb) }
                }
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "Cloud TTS MediaPlayer error what=$what extra=$extra")
                    stopCloudMediaOnly()
                    onFailure()
                    true
                }
                prepare()
                start()
            }
            cloudMediaPlayer = mp
        }.onFailure { e ->
            Log.w(TAG, "Failed to play synthesized TTS file", e)
            stopCloudMediaOnly()
            onFailure()
        }
    }

    @Synchronized
    private fun speakSystemTtsOnce(
        context: Context,
        cleanText: String,
        language: ReplyLanguage,
        speechRate: Float,
        usageAlarm: Boolean,
        onComplete: (() -> Unit)?,
    ) {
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
    private fun stopCloudMediaOnly() {
        runCatching { cloudMediaPlayer?.stop() }
        runCatching { cloudMediaPlayer?.release() }
        cloudMediaPlayer = null
    }

    @Synchronized
    fun stopTts() {
        cloudTtsJob?.cancel()
        cloudTtsJob = null
        stopCloudMediaOnly()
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
