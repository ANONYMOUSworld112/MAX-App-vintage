# Changelog

## v1.0.0-alpha (2026-12-20)
- Replaced template UI with minimal slate + electric cobalt Material 3 design system, custom adaptive launcher icon, and locally bundled `Plus Jakarta Sans` + `JetBrains Mono` typography.
- Implemented Two-Track Room database (`notes`, `notes_fts`, `note_bookmarks`, `note_key_points`, `ai_suggestions`, `action_items`, `alarm_records`, `completion_history`) and DataStore Preferences.
- Added native `AdtsAacRecorder` (`AudioRecord` + `MediaCodec`, AAC-LC ADTS 16 kHz mono 32 kbps CBR) and `RecordingForegroundService` with pause/resume, bookmark, 5-second discard undo, limits, and instant save.
- Added `AudioPlaybackService` with `MediaSession`, `0.75x–2x` playback speeds, `±10s` seek, and bounded clip playback for Alarm **Hear the idea** and `maxapp://note/{id}?start={ms}&end={ms}` deep links.
- Added centralized `AlarmScheduler`, `AlarmReceiver`, `AlarmActionReceiver`, `BootRecoveryReceiver`, `AlarmHealthMonitor`, and full-screen `AlarmActivity` with dismiss-by-doing checks.
- Integrated Firebase AI Logic (`gemini-4-hydrogen` → `gemini-3.5-flash-lite` failover) with App Check attestation, `AiResponseValidator`, WorkManager queueing, and monthly quota enforcement.
- Built Onboarding (18+ gate, AI opt-in, permissions, OEM wizard), Home, Idea Vault, Note Detail, Action Engine, local Calendar, and Settings screens.
- Added unit and Robolectric invariant tests plus 16 engineering documentation files.
