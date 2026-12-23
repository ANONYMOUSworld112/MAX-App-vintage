# Changelog

## v1.4.0 (2026-12-21)
- Redesigned MAX to an editorial **matte carbon (`#111110`) & burnt vermilion (`#E55A2B`)** visual system with bone-white (`#F2EFEA`) primary ink, warm stone (`#9E9B95`) secondary ink, hairline `#2B2A27` horizontal dividers, sage-mint (`#A4B8AF`) summary tint on Voice Note Detail, crisp rectangular `4dp–6dp` buttons/chips, flat bottom navigation bar/rail, and a circular `#E55A2B` voice capture FAB.
- Switched default palette to **Carbon Vermilion (`CARBON_ORANGE`)** and updated the Home, Idea Vault, Voice Note Detail, Ask MAX (plus Chat composer), Actions, Calendar (Monday-first grid), full-screen Alarm (full-bleed vermilion with vertical `MAX` wordmark), and home screen widget drawables to match the editorial mockups.
- Removed the blocking 18+ age gate so users can enter and continue working directly via streamlined onboarding.
- Updated `ThemeSystemTest.kt` for the Carbon Vermilion default and matte carbon dark base tokens (with WCAG AA contrast verification across all 10 palettes).

## v1.3.0 (2026-12-20)
- Added background foreground `FocusTimerService` (`specialUse` subtype) with lock-screen playback-style notification controls (`Pause`/`Resume`, `Skip`, `Stop`), wall-clock anchored countdown, Pomodoro work/break cycles (long break every 4 cycles), auto-persistence to Room on completion, and custom sound / Android TTS phase alerts.
- Added **Focus & Pomodoro** settings (editable daily focus goal, Pomodoro toggle, short & long break lengths) synced to `WeeklyProgressCard` and `FocusScreen`.
- Upgraded the Android home screen widget to a compact dark-first **Capture + Ask MAX** 1-tap bar (`widget_capture_btn` → Quick Capture, `widget_ask_btn` → Ask MAX Assistant).
- Added **subtasks/checklists** (`subtasks_json` column via non-destructive Room v7 migration), priority badges, priority filter chips, and Due/Priority sorting to Action Engine.
- Added **Quick-Add task/reminder** (pre-dated to the selected date) and **Focus session history** (with green calendar dot markers and filter chip) to Calendar.
- Added optional **Biometric / Device PIN App Lock** (`BiometricPrompt` with `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` via `FragmentActivity`) plus `AppLockOverlay` and toggle in Settings → Privacy & Security.
- Expanded `FocusAndVoiceTest.kt` with Pomodoro phase transition and subtask JSON encoding/decoding tests.

## v1.2.0 (2026-12-20)
- Added persistent Focus Timer (`focus_sessions`, Room v6 migration) with `15/25/45/60m` presets, task/study linking, optional mark-done/log-review on completion, `WeeklyProgressCard` (7-day Compose `Canvas` bar chart, streak, daily goal) on Home, and a Focus launch button on open tasks in Actions.
- Updated Live Voice sessions to automatically extract speaker-formatted transcripts, generate structured Gemini summaries (`title`, `tldr`, `keyPoints`, `tags`), save them as Vault notes (`LIVE_VOICE`), and show a Saved Summary card linking straight to Note Detail.
- Added multi-select batch actions to Idea Vault (`Select` button and long-press) with a contextual bottom bar for Pin/Unpin, Archive/Unarchive, Trash, Restore, and Delete forever (with confirmation dialog).
- Kept per-note sharing only (no full archive export/backup added) and added `FocusAndVoiceTest.kt` unit tests covering weekly bucketing, rounding, and streak logic.

## v1.1.0-redesign (2026-12-20)
- Implemented dark-first charcoal base (`#080A0D`–`#29313C`) with **10 selectable accent palettes** (`Obsidian Blue` default, `Graphite Violet`, `Carbon Emerald`, `Midnight Cyan`, `Onyx Amber`, `Charcoal Rose`, `Gunmetal Teal`, `Carbon Orange`, `Slate Indigo`, `Platinum Mono`) and independent semantic status colors.
- Added `AppearanceScreen` (`ROUTE_APPEARANCE`) with `System` / `Light` / `Dark` selector, live interactive `MaxThemePreview`, 2-column 10-palette picker, `Reset to default`, `Cancel`, and `Apply`.
- Persisted `theme_palette_id` in the existing `max_preferences` DataStore and defaulted unset `theme_mode` to `DARK` while preserving existing stored selections.
- Synced edge-to-edge transparent system bar styling in `MainActivity.kt` with active dark/light mode.
- Expanded `MaxComponents.kt` and added `MaxDesignSystem.kt` (`MaxNavigationBar`, `MaxNavigationRail`, `MaxPrimaryButton`, `MaxSecondaryButton`, `MaxIconButton`, `MaxSearchField`, `MaxTextField`, `MaxStatusPill`, `MaxTag`, `MaxSectionHeader`, `MaxBottomSheet`, `MaxDialog`, `MaxEmptyState`, `MaxLoadingState`, `MaxErrorState`, `MaxPaletteCard`, `MaxThemePreview`).
- Redesigned `HomeScreen` (overview metrics, Quick Actions, consolidated AI Briefing, Continue Where You Left Off), organized `SettingsScreen` into 10 labeled groups, added an optional quick palette strip to `OnboardingScreen`, and refined `VaultScreen`, `NoteDetailScreen`, `CalendarScreen`, and `ChatTab`.
- Added `ThemeSystemTest.kt` (including WCAG AA contrast checks across all 10 palettes) and design documentation (`UI_UX_AUDIT.md`, `REDESIGN_PLAN.md`, `DESIGN_SYSTEM.md`, `COLOR_PALETTE_REFERENCE.md`, `THEME_IMPLEMENTATION.md`, `NAVIGATION_DESIGN.md`, `ACCESSIBILITY_AUDIT.md`, `UI_TESTING_REPORT.md`).

## v1.0.0-alpha (2026-12-20)
- Replaced template UI with minimal slate + electric cobalt Material 3 design system, custom adaptive launcher icon, and locally bundled `Plus Jakarta Sans` + `JetBrains Mono` typography.
- Implemented Two-Track Room database (`notes`, `notes_fts`, `note_bookmarks`, `note_key_points`, `ai_suggestions`, `action_items`, `alarm_records`, `completion_history`) and DataStore Preferences.
- Added native `AdtsAacRecorder` (`AudioRecord` + `MediaCodec`, AAC-LC ADTS 16 kHz mono 32 kbps CBR) and `RecordingForegroundService` with pause/resume, bookmark, 5-second discard undo, limits, and instant save.
- Added `AudioPlaybackService` with `MediaSession`, `0.75x–2x` playback speeds, `±10s` seek, and bounded clip playback for Alarm **Hear the idea** and `maxapp://note/{id}?start={ms}&end={ms}` deep links.
- Added centralized `AlarmScheduler`, `AlarmReceiver`, `AlarmActionReceiver`, `BootRecoveryReceiver`, `AlarmHealthMonitor`, and full-screen `AlarmActivity` with dismiss-by-doing checks.
- Integrated Firebase AI Logic (`gemini-4-hydrogen` → `gemini-3.5-flash-lite` failover) with App Check attestation, `AiResponseValidator`, WorkManager queueing, and monthly quota enforcement.
- Built Onboarding (18+ gate, AI opt-in, permissions, OEM wizard), Home, Idea Vault, Note Detail, Action Engine, local Calendar, and Settings screens.
- Added unit and Robolectric invariant tests plus 16 engineering documentation files.
