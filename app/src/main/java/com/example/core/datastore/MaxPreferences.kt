package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.common.MaxConstants
import com.example.core.common.TimeFormatters
import com.example.core.security.MemoryCryptoHelper
import com.example.ui.theme.MaxColorPalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.maxDataStore: DataStore<Preferences> by preferencesDataStore(name = "max_preferences")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class WorkspaceMode(val label: String) {
    PERSONAL("Personal"),
    STUDENT("Student"),
    FOUNDER("Founder"),
    DEVELOPER("Developer"),
}

enum class ReplyLanguage(
    val label: String,
    val instructionHint: String,
) {
    ENGLISH("English", "Reply in clear, natural English."),
    TELUGU("Telugu", "Reply in natural Telugu script (తెలుగు). Keep any required technical identifiers, code, or JSON keys in English."),
    HINDI("Hindi", "Reply in natural Hindi (Devanagari script, हिंदी). Keep any required technical identifiers, code, or JSON keys in English."),
    TAMIL("Tamil", "Reply in natural Tamil script (தமிழ்). Keep any required technical identifiers, code, or JSON keys in English."),
}

enum class NotificationAlertMode(val label: String) {
    SOUND("Sound"),
    SPEAK("Read aloud"),
    SOUND_AND_SPEAK("Sound + voice"),
}

enum class VoiceProvider(val label: String) {
    SYSTEM_TTS("On-device TTS"),
    GEMINI_TTS("Gemini Voice"),
    ELEVENLABS("ElevenLabs"),
    OPENAI_TTS("OpenAI TTS"),
}

data class MaxUserPreferences(
    val onboardingCompleted: Boolean = false,
    val aiProcessingEnabled: Boolean = true,
    val persistentCaptureNotification: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val themePaletteId: String = MaxColorPalette.DEFAULT.id,
    val autoPersonalityAccent: Boolean = true,
    val morningBriefingHour: Int = 8,
    val morningBriefingMinute: Int = 0,
    val eveningShutdownHour: Int = 21,
    val eveningShutdownMinute: Int = 0,
    val oemWizardDismissed: Boolean = false,
    val aiUsageMonthKey: String = "",
    val aiUsageCount: Int = 0,
    val aiMonthlyLimit: Int = MaxConstants.DEFAULT_MONTHLY_AI_QUOTA,
    val totalAiInputTokens: Int = 0,
    val totalAiOutputTokens: Int = 0,
    val lastBatteryWarningDismissed: Boolean = false,
    val activeWorkspace: WorkspaceMode = WorkspaceMode.PERSONAL,
    val activeProfileId: String = WorkspaceMode.PERSONAL.name,
    val memoryPaused: Boolean = false,
    val replyLanguage: ReplyLanguage = ReplyLanguage.ENGLISH,
    val morningBriefingEnabled: Boolean = false,
    val eveningShutdownEnabled: Boolean = false,
    val studyStreakCount: Int = 0,
    val studyLastReviewEpochDay: Long = -1L,
    val studyReviewsToday: Int = 0,
    val defaultAlertMode: NotificationAlertMode = NotificationAlertMode.SOUND,
    val defaultNotificationSoundUri: String? = null,
    val defaultNotificationSoundTitle: String = "System default",
    val readBriefingsAloud: Boolean = false,
    val ttsSpeechRate: Float = 1.0f,
    val dailyFocusGoalMinutes: Int = 60,
    val pomodoroEnabled: Boolean = true,
    val pomodoroShortBreakMinutes: Int = 5,
    val pomodoroLongBreakMinutes: Int = 15,
    val biometricAppLockEnabled: Boolean = false,
    val useCustomGeminiApiKey: Boolean = false,
    val encryptedCustomGeminiApiKey: String = "",
    val customGeminiModel: String = "gemini-2.5-flash",
    val voiceProvider: VoiceProvider = VoiceProvider.SYSTEM_TTS,
    val geminiTtsVoice: String = "Kore",
    val encryptedElevenLabsApiKey: String = "",
    val elevenLabsVoiceId: String = "21m00Tcm4TlvDq8ikWAM",
    val encryptedOpenAiApiKey: String = "",
    val openAiTtsVoice: String = "alloy",
    val defaultSnoozeMinutes: Int = MaxConstants.DEFAULT_SNOOZE_MINUTES,
) {
    val hasCustomGeminiApiKey: Boolean get() = encryptedCustomGeminiApiKey.isNotBlank()
    val hasElevenLabsApiKey: Boolean get() = encryptedElevenLabsApiKey.isNotBlank()
    val hasOpenAiApiKey: Boolean get() = encryptedOpenAiApiKey.isNotBlank()

    fun decryptedCustomGeminiApiKey(): String = decryptKey(encryptedCustomGeminiApiKey)
    fun maskedCustomGeminiApiKey(): String = maskKey(decryptedCustomGeminiApiKey())

    fun decryptedElevenLabsApiKey(): String = decryptKey(encryptedElevenLabsApiKey)
    fun maskedElevenLabsApiKey(): String = maskKey(decryptedElevenLabsApiKey())

    fun decryptedOpenAiApiKey(): String = decryptKey(encryptedOpenAiApiKey)
    fun maskedOpenAiApiKey(): String = maskKey(decryptedOpenAiApiKey())

    private fun decryptKey(encrypted: String): String {
        if (encrypted.isBlank()) return ""
        val decoded = MemoryCryptoHelper.decrypt(encrypted)
        return if (decoded.startsWith("[")) "" else decoded.trim()
    }

    private fun maskKey(raw: String): String {
        if (raw.isBlank()) return ""
        return if (raw.length <= 10) "••••••" else "${raw.take(6)}••••${raw.takeLast(4)}"
    }
}

class MaxPreferencesRepository(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val AI_ENABLED = booleanPreferencesKey("ai_processing_enabled")
        val PERSISTENT_NOTIF = booleanPreferencesKey("persistent_capture_notif")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE_ID = stringPreferencesKey("theme_palette_id")
        val AUTO_PERSONALITY_ACCENT = booleanPreferencesKey("auto_personality_accent")
        val MORNING_HOUR = intPreferencesKey("morning_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_minute")
        val EVENING_HOUR = intPreferencesKey("evening_hour")
        val EVENING_MINUTE = intPreferencesKey("evening_minute")
        val OEM_WIZARD_DONE = booleanPreferencesKey("oem_wizard_done")
        val AI_MONTH_KEY = stringPreferencesKey("ai_month_key")
        val AI_USAGE_COUNT = intPreferencesKey("ai_usage_count")
        val AI_MONTHLY_LIMIT = intPreferencesKey("ai_monthly_limit")
        val AI_INPUT_TOKENS = intPreferencesKey("ai_input_tokens")
        val AI_OUTPUT_TOKENS = intPreferencesKey("ai_output_tokens")
        val ACTIVE_WORKSPACE = stringPreferencesKey("active_workspace")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val MEMORY_PAUSED = booleanPreferencesKey("memory_paused")
        val REPLY_LANGUAGE = stringPreferencesKey("reply_language")
        val MORNING_BRIEFING_ENABLED = booleanPreferencesKey("morning_briefing_enabled")
        val EVENING_SHUTDOWN_ENABLED = booleanPreferencesKey("evening_shutdown_enabled")
        val STUDY_STREAK_COUNT = intPreferencesKey("study_streak_count")
        val STUDY_LAST_REVIEW_DAY = longPreferencesKey("study_last_review_day")
        val STUDY_REVIEWS_TODAY = intPreferencesKey("study_reviews_today")
        val DEFAULT_ALERT_MODE = stringPreferencesKey("default_alert_mode")
        val DEFAULT_SOUND_URI = stringPreferencesKey("default_notification_sound_uri")
        val DEFAULT_SOUND_TITLE = stringPreferencesKey("default_notification_sound_title")
        val READ_BRIEFINGS_ALOUD = booleanPreferencesKey("read_briefings_aloud")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val DAILY_FOCUS_GOAL_MINUTES = intPreferencesKey("daily_focus_goal_minutes")
        val POMODORO_ENABLED = booleanPreferencesKey("pomodoro_enabled")
        val POMODORO_SHORT_BREAK = intPreferencesKey("pomodoro_short_break_minutes")
        val POMODORO_LONG_BREAK = intPreferencesKey("pomodoro_long_break_minutes")
        val BIOMETRIC_APP_LOCK = booleanPreferencesKey("biometric_app_lock_enabled")
        val USE_CUSTOM_GEMINI_KEY = booleanPreferencesKey("use_custom_gemini_api_key")
        val ENCRYPTED_CUSTOM_GEMINI_KEY = stringPreferencesKey("encrypted_custom_gemini_api_key")
        val CUSTOM_GEMINI_MODEL = stringPreferencesKey("custom_gemini_model")
        val VOICE_PROVIDER = stringPreferencesKey("voice_provider")
        val GEMINI_TTS_VOICE = stringPreferencesKey("gemini_tts_voice")
        val ENCRYPTED_ELEVENLABS_KEY = stringPreferencesKey("encrypted_elevenlabs_api_key")
        val ELEVENLABS_VOICE_ID = stringPreferencesKey("elevenlabs_voice_id")
        val ENCRYPTED_OPENAI_KEY = stringPreferencesKey("encrypted_openai_api_key")
        val OPENAI_TTS_VOICE = stringPreferencesKey("openai_tts_voice")
        val DEFAULT_SNOOZE_MINUTES = intPreferencesKey("default_snooze_minutes")
    }

    val preferencesFlow: Flow<MaxUserPreferences> = context.maxDataStore.data.map { prefs ->
        val currentMonth = TimeFormatters.currentYearMonthKey()
        val storedMonth = prefs[Keys.AI_MONTH_KEY] ?: currentMonth
        val count = if (storedMonth == currentMonth) (prefs[Keys.AI_USAGE_COUNT] ?: 0) else 0
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        val themePaletteId = MaxColorPalette.fromId(prefs[Keys.THEME_PALETTE_ID]).id
        val wsStr = prefs[Keys.ACTIVE_WORKSPACE] ?: WorkspaceMode.PERSONAL.name
        val workspaceMode = runCatching { WorkspaceMode.valueOf(wsStr) }.getOrDefault(WorkspaceMode.PERSONAL)
        val activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID]?.takeIf { it.isNotBlank() } ?: workspaceMode.name
        val langStr = prefs[Keys.REPLY_LANGUAGE] ?: ReplyLanguage.ENGLISH.name
        val replyLanguage = runCatching { ReplyLanguage.valueOf(langStr) }.getOrDefault(ReplyLanguage.ENGLISH)

        val todayDay = TimeFormatters.epochDay(System.currentTimeMillis())
        val lastReviewDay = prefs[Keys.STUDY_LAST_REVIEW_DAY] ?: -1L
        val rawStreak = prefs[Keys.STUDY_STREAK_COUNT] ?: 0
        val effectiveStreak = if (lastReviewDay == todayDay || lastReviewDay == todayDay - 1L) rawStreak else 0
        val reviewsToday = if (lastReviewDay == todayDay) (prefs[Keys.STUDY_REVIEWS_TODAY] ?: 0) else 0

        val alertModeStr = prefs[Keys.DEFAULT_ALERT_MODE] ?: NotificationAlertMode.SOUND.name
        val defaultAlertMode = runCatching { NotificationAlertMode.valueOf(alertModeStr) }
            .getOrDefault(NotificationAlertMode.SOUND)
        val defaultSoundUri = prefs[Keys.DEFAULT_SOUND_URI]?.takeIf { it.isNotBlank() }
        val defaultSoundTitle = prefs[Keys.DEFAULT_SOUND_TITLE]?.takeIf { it.isNotBlank() } ?: "System default"
        val ttsSpeechRate = (prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.5f)

        MaxUserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            aiProcessingEnabled = prefs[Keys.AI_ENABLED] ?: true,
            persistentCaptureNotification = prefs[Keys.PERSISTENT_NOTIF] ?: false,
            themeMode = themeMode,
            themePaletteId = themePaletteId,
            autoPersonalityAccent = prefs[Keys.AUTO_PERSONALITY_ACCENT] ?: true,
            morningBriefingHour = prefs[Keys.MORNING_HOUR] ?: 8,
            morningBriefingMinute = prefs[Keys.MORNING_MINUTE] ?: 0,
            eveningShutdownHour = prefs[Keys.EVENING_HOUR] ?: 21,
            eveningShutdownMinute = prefs[Keys.EVENING_MINUTE] ?: 0,
            oemWizardDismissed = prefs[Keys.OEM_WIZARD_DONE] ?: false,
            aiUsageMonthKey = currentMonth,
            aiUsageCount = count,
            aiMonthlyLimit = prefs[Keys.AI_MONTHLY_LIMIT] ?: MaxConstants.DEFAULT_MONTHLY_AI_QUOTA,
            totalAiInputTokens = prefs[Keys.AI_INPUT_TOKENS] ?: 0,
            totalAiOutputTokens = prefs[Keys.AI_OUTPUT_TOKENS] ?: 0,
            activeWorkspace = workspaceMode,
            activeProfileId = activeProfileId,
            memoryPaused = prefs[Keys.MEMORY_PAUSED] ?: false,
            replyLanguage = replyLanguage,
            morningBriefingEnabled = prefs[Keys.MORNING_BRIEFING_ENABLED] ?: false,
            eveningShutdownEnabled = prefs[Keys.EVENING_SHUTDOWN_ENABLED] ?: false,
            studyStreakCount = effectiveStreak,
            studyLastReviewEpochDay = lastReviewDay,
            studyReviewsToday = reviewsToday,
            defaultAlertMode = defaultAlertMode,
            defaultNotificationSoundUri = defaultSoundUri,
            defaultNotificationSoundTitle = defaultSoundTitle,
            readBriefingsAloud = prefs[Keys.READ_BRIEFINGS_ALOUD] ?: false,
            ttsSpeechRate = ttsSpeechRate,
            dailyFocusGoalMinutes = (prefs[Keys.DAILY_FOCUS_GOAL_MINUTES] ?: 60).coerceIn(15, 480),
            pomodoroEnabled = prefs[Keys.POMODORO_ENABLED] ?: true,
            pomodoroShortBreakMinutes = (prefs[Keys.POMODORO_SHORT_BREAK] ?: 5).coerceIn(1, 30),
            pomodoroLongBreakMinutes = (prefs[Keys.POMODORO_LONG_BREAK] ?: 15).coerceIn(5, 60),
            biometricAppLockEnabled = prefs[Keys.BIOMETRIC_APP_LOCK] ?: false,
            useCustomGeminiApiKey = prefs[Keys.USE_CUSTOM_GEMINI_KEY] ?: false,
            encryptedCustomGeminiApiKey = prefs[Keys.ENCRYPTED_CUSTOM_GEMINI_KEY].orEmpty(),
            customGeminiModel = prefs[Keys.CUSTOM_GEMINI_MODEL]?.takeIf { it.isNotBlank() } ?: "gemini-2.5-flash",
            voiceProvider = runCatching {
                VoiceProvider.valueOf(prefs[Keys.VOICE_PROVIDER] ?: VoiceProvider.SYSTEM_TTS.name)
            }.getOrDefault(VoiceProvider.SYSTEM_TTS),
            geminiTtsVoice = prefs[Keys.GEMINI_TTS_VOICE]?.takeIf { it.isNotBlank() } ?: "Kore",
            encryptedElevenLabsApiKey = prefs[Keys.ENCRYPTED_ELEVENLABS_KEY].orEmpty(),
            elevenLabsVoiceId = prefs[Keys.ELEVENLABS_VOICE_ID]?.takeIf { it.isNotBlank() } ?: "21m00Tcm4TlvDq8ikWAM",
            encryptedOpenAiApiKey = prefs[Keys.ENCRYPTED_OPENAI_KEY].orEmpty(),
            openAiTtsVoice = prefs[Keys.OPENAI_TTS_VOICE]?.takeIf { it.isNotBlank() } ?: "alloy",
            defaultSnoozeMinutes = (prefs[Keys.DEFAULT_SNOOZE_MINUTES] ?: MaxConstants.DEFAULT_SNOOZE_MINUTES).coerceIn(1, 60),
        )
    }

    suspend fun getSnapshot(): MaxUserPreferences = preferencesFlow.first()

    suspend fun completeOnboarding(aiEnabled: Boolean, oemDone: Boolean) {
        context.maxDataStore.edit { prefs ->
            prefs[Keys.AI_ENABLED] = aiEnabled
            prefs[Keys.OEM_WIZARD_DONE] = oemDone
            prefs[Keys.ONBOARDING_DONE] = true
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.maxDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setThemePaletteId(paletteId: String) {
        val valid = MaxColorPalette.fromId(paletteId)
        context.maxDataStore.edit { it[Keys.THEME_PALETTE_ID] = valid.id }
    }

    suspend fun setAutoPersonalityAccent(enabled: Boolean) {
        context.maxDataStore.edit { it[Keys.AUTO_PERSONALITY_ACCENT] = enabled }
    }

    suspend fun setAiProcessingEnabled(enabled: Boolean) {
        context.maxDataStore.edit { it[Keys.AI_ENABLED] = enabled }
    }

    suspend fun setPersistentCaptureNotification(enabled: Boolean) {
        context.maxDataStore.edit { it[Keys.PERSISTENT_NOTIF] = enabled }
    }

    suspend fun setActiveWorkspace(mode: WorkspaceMode) {
        context.maxDataStore.edit {
            it[Keys.ACTIVE_WORKSPACE] = mode.name
            it[Keys.ACTIVE_PROFILE_ID] = mode.name
        }
    }

    suspend fun setActiveProfileId(profileId: String) {
        val clean = profileId.trim().uppercase().ifBlank { WorkspaceMode.PERSONAL.name }
        context.maxDataStore.edit {
            it[Keys.ACTIVE_PROFILE_ID] = clean
            runCatching { WorkspaceMode.valueOf(clean) }.getOrNull()?.let { ws ->
                it[Keys.ACTIVE_WORKSPACE] = ws.name
            }
        }
    }

    suspend fun setMemoryPaused(paused: Boolean) {
        context.maxDataStore.edit { it[Keys.MEMORY_PAUSED] = paused }
    }

    suspend fun setReplyLanguage(language: ReplyLanguage) {
        context.maxDataStore.edit { it[Keys.REPLY_LANGUAGE] = language.name }
    }

    suspend fun setMorningBriefingEnabled(enabled: Boolean) {
        context.maxDataStore.edit { it[Keys.MORNING_BRIEFING_ENABLED] = enabled }
    }

    suspend fun setEveningShutdownEnabled(enabled: Boolean) {
        context.maxDataStore.edit { it[Keys.EVENING_SHUTDOWN_ENABLED] = enabled }
    }

    suspend fun setMorningBriefingTime(hour: Int, minute: Int) {
        context.maxDataStore.edit {
            it[Keys.MORNING_HOUR] = hour.coerceIn(0, 23)
            it[Keys.MORNING_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setEveningShutdownTime(hour: Int, minute: Int) {
        context.maxDataStore.edit {
            it[Keys.EVENING_HOUR] = hour.coerceIn(0, 23)
            it[Keys.EVENING_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setDefaultAlertMode(mode: NotificationAlertMode) {
        context.maxDataStore.edit { it[Keys.DEFAULT_ALERT_MODE] = mode.name }
    }

    suspend fun setDefaultNotificationSound(uri: String?, title: String) {
        context.maxDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.DEFAULT_SOUND_URI)
                prefs[Keys.DEFAULT_SOUND_TITLE] = "System default"
            } else {
                prefs[Keys.DEFAULT_SOUND_URI] = uri
                prefs[Keys.DEFAULT_SOUND_TITLE] = title.ifBlank { "Custom sound" }
            }
        }
    }

    suspend fun setReadBriefingsAloud(enabled: Boolean) {
        context.maxDataStore.edit { it[Keys.READ_BRIEFINGS_ALOUD] = enabled }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.maxDataStore.edit { it[Keys.TTS_SPEECH_RATE] = rate.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setDailyFocusGoalMinutes(minutes: Int) {
        context.maxDataStore.edit { it[Keys.DAILY_FOCUS_GOAL_MINUTES] = minutes.coerceIn(15, 480) }
    }

    suspend fun setPomodoroEnabled(enabled: Boolean) {
        context.maxDataStore.edit { it[Keys.POMODORO_ENABLED] = enabled }
    }

    suspend fun setPomodoroBreakLengths(shortBreakMin: Int, longBreakMin: Int) {
        context.maxDataStore.edit {
            it[Keys.POMODORO_SHORT_BREAK] = shortBreakMin.coerceIn(1, 30)
            it[Keys.POMODORO_LONG_BREAK] = longBreakMin.coerceIn(5, 60)
        }
    }

    suspend fun setBiometricAppLockEnabled(enabled: Boolean) {
        context.maxDataStore.edit { it[Keys.BIOMETRIC_APP_LOCK] = enabled }
    }

    suspend fun saveCustomGeminiApiKey(rawApiKey: String, enableImmediately: Boolean = true) {
        val clean = rawApiKey.trim()
        context.maxDataStore.edit { prefs ->
            if (clean.isEmpty()) {
                prefs.remove(Keys.ENCRYPTED_CUSTOM_GEMINI_KEY)
                prefs[Keys.USE_CUSTOM_GEMINI_KEY] = false
            } else {
                prefs[Keys.ENCRYPTED_CUSTOM_GEMINI_KEY] = MemoryCryptoHelper.encrypt(clean)
                if (enableImmediately) prefs[Keys.USE_CUSTOM_GEMINI_KEY] = true
            }
        }
    }

    suspend fun clearCustomGeminiApiKey() {
        context.maxDataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_CUSTOM_GEMINI_KEY)
            prefs[Keys.USE_CUSTOM_GEMINI_KEY] = false
        }
    }

    suspend fun setUseCustomGeminiApiKey(enabled: Boolean) {
        context.maxDataStore.edit { it[Keys.USE_CUSTOM_GEMINI_KEY] = enabled }
    }

    suspend fun setCustomGeminiModel(modelId: String) {
        val clean = modelId.trim().removePrefix("models/").ifBlank { "gemini-2.5-flash" }
        context.maxDataStore.edit { it[Keys.CUSTOM_GEMINI_MODEL] = clean }
    }

    suspend fun setVoiceProvider(provider: VoiceProvider) {
        context.maxDataStore.edit { it[Keys.VOICE_PROVIDER] = provider.name }
    }

    suspend fun setGeminiTtsVoice(voiceName: String) {
        val clean = voiceName.trim().ifBlank { "Kore" }
        context.maxDataStore.edit { it[Keys.GEMINI_TTS_VOICE] = clean }
    }

    suspend fun saveElevenLabsApiKey(rawApiKey: String) {
        val clean = rawApiKey.trim()
        context.maxDataStore.edit { prefs ->
            if (clean.isEmpty()) prefs.remove(Keys.ENCRYPTED_ELEVENLABS_KEY)
            else prefs[Keys.ENCRYPTED_ELEVENLABS_KEY] = MemoryCryptoHelper.encrypt(clean)
        }
    }

    suspend fun clearElevenLabsApiKey() {
        context.maxDataStore.edit { it.remove(Keys.ENCRYPTED_ELEVENLABS_KEY) }
    }

    suspend fun setElevenLabsVoiceId(voiceId: String) {
        val clean = voiceId.trim().ifBlank { "21m00Tcm4TlvDq8ikWAM" }
        context.maxDataStore.edit { it[Keys.ELEVENLABS_VOICE_ID] = clean }
    }

    suspend fun saveOpenAiApiKey(rawApiKey: String) {
        val clean = rawApiKey.trim()
        context.maxDataStore.edit { prefs ->
            if (clean.isEmpty()) prefs.remove(Keys.ENCRYPTED_OPENAI_KEY)
            else prefs[Keys.ENCRYPTED_OPENAI_KEY] = MemoryCryptoHelper.encrypt(clean)
        }
    }

    suspend fun clearOpenAiApiKey() {
        context.maxDataStore.edit { it.remove(Keys.ENCRYPTED_OPENAI_KEY) }
    }

    suspend fun setOpenAiTtsVoice(voice: String) {
        val clean = voice.trim().ifBlank { "alloy" }
        context.maxDataStore.edit { it[Keys.OPENAI_TTS_VOICE] = clean }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 60)
        context.maxDataStore.edit { it[Keys.DEFAULT_SNOOZE_MINUTES] = clamped }
    }

    suspend fun recordAiQuotaConsumption(inputTokensEst: Int, outputTokensEst: Int): Boolean {
        val currentMonth = TimeFormatters.currentYearMonthKey()
        var allowed = true
        context.maxDataStore.edit { prefs ->
            val storedMonth = prefs[Keys.AI_MONTH_KEY] ?: currentMonth
            val count = if (storedMonth == currentMonth) (prefs[Keys.AI_USAGE_COUNT] ?: 0) else 0
            val limit = prefs[Keys.AI_MONTHLY_LIMIT] ?: MaxConstants.DEFAULT_MONTHLY_AI_QUOTA
            if (count >= limit) {
                allowed = false
            } else {
                prefs[Keys.AI_MONTH_KEY] = currentMonth
                prefs[Keys.AI_USAGE_COUNT] = count + 1
                prefs[Keys.AI_INPUT_TOKENS] = (prefs[Keys.AI_INPUT_TOKENS] ?: 0) + inputTokensEst
                prefs[Keys.AI_OUTPUT_TOKENS] = (prefs[Keys.AI_OUTPUT_TOKENS] ?: 0) + outputTokensEst
            }
        }
        return allowed
    }

    suspend fun recordStudyReviewForStreak(nowMs: Long = System.currentTimeMillis()) {
        val today = TimeFormatters.epochDay(nowMs)
        context.maxDataStore.edit { prefs ->
            val (nextStreak, nextDay, nextCount) = computeNextStudyStreak(
                currentStreak = prefs[Keys.STUDY_STREAK_COUNT] ?: 0,
                lastReviewDay = prefs[Keys.STUDY_LAST_REVIEW_DAY] ?: -1L,
                todayDay = today,
                currentReviewsToday = prefs[Keys.STUDY_REVIEWS_TODAY] ?: 0,
            )
            prefs[Keys.STUDY_STREAK_COUNT] = nextStreak
            prefs[Keys.STUDY_LAST_REVIEW_DAY] = nextDay
            prefs[Keys.STUDY_REVIEWS_TODAY] = nextCount
        }
    }

    companion object {
        /**
         * Pure transition for the Student daily revision streak.
         * Returns Triple(newStreakCount, newLastReviewDay, newReviewsToday).
         */
        fun computeNextStudyStreak(
            currentStreak: Int,
            lastReviewDay: Long,
            todayDay: Long,
            currentReviewsToday: Int,
        ): Triple<Int, Long, Int> {
            return when (lastReviewDay) {
                todayDay -> Triple(currentStreak.coerceAtLeast(1), todayDay, currentReviewsToday + 1)
                todayDay - 1L -> Triple(currentStreak.coerceAtLeast(0) + 1, todayDay, 1)
                else -> Triple(1, todayDay, 1)
            }
        }
    }
}
