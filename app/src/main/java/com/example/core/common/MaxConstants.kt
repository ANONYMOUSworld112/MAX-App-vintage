package com.example.core.common

object MaxConstants {
    // Capture limits (spec C6 & C7)
    const val MIN_RECORDING_MS = 1_500L
    const val MAX_FREE_RECORDING_MS = 20 * 60 * 1_000L
    const val MAX_PRO_RECORDING_MS = 60 * 60 * 1_000L
    const val RECORDING_WARNING_RATIO = 0.90f
    const val MIN_FREE_STORAGE_BYTES = 100L * 1024L * 1024L // 100 MB
    const val DISCARD_UNDO_MS = 5_000L

    // Audio format (spec C4)
    const val AUDIO_SAMPLE_RATE_HZ = 16_000
    const val AUDIO_CHANNEL_COUNT = 1
    const val AUDIO_BITRATE_BPS = 32_000
    const val MAX_INLINE_AUDIO_BYTES = 19L * 1024L * 1024L // safely below 20 MB limit

    // Vault & Retention (spec V7)
    const val TRASH_RETENTION_DAYS = 30L
    const val DEFAULT_MONTHLY_AI_QUOTA = 40

    // Alarm defaults
    const val DEFAULT_SNOOZE_MINUTES = 10
    const val EXTRA_LAUNCH_ROUTE = "launch_route"
    const val EXTRA_NAVIGATE_TO = "navigate_to"
    const val EXTRA_NOTE_ID = "note_id"
    const val EXTRA_START_MS = "start_ms"
    const val EXTRA_END_MS = "end_ms"
    const val EXTRA_ALARM_ID = "alarm_id"
    const val EXTRA_ACTION_ID = "action_id"
    const val ACTION_QUICK_CAPTURE = "com.example.action.QUICK_CAPTURE"
    const val ACTION_DISMISS_ALARM = "com.example.action.DISMISS_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.example.action.SNOOZE_ALARM"
}
