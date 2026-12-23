> ## Download MAX for Android
>
> `[ ANDROID APK ]` · **Version `MAX V2.0` (`main` · `apk_file/MAX.apk`)**
>
> [![Download MAX v2.0 APK](https://img.shields.io/badge/DOWNLOAD_APK-MAX.apk_%28v2.0%29-E55A2B?style=for-the-badge&logo=android&logoColor=F2EFEA&labelColor=111110)](https://github.com/ANONYMOUSworld112/MAX-App-vintage/raw/main/apk_file/MAX.apk)
> [![Version MAX V2.0](https://img.shields.io/badge/VERSION-MAX_V2.0-111110?style=for-the-badge&logo=github&logoColor=F2EFEA)](https://github.com/ANONYMOUSworld112/MAX-App-vintage)
> [![All Releases](https://img.shields.io/badge/RELEASES-VIEW_ALL-111110?style=for-the-badge&labelColor=1C1C19&color=9E9B95)](https://github.com/ANONYMOUSworld112/MAX-App-vintage/releases)
>
> ```text
> ┌─[ ARTIFACT MANIFEST // MAX V2.0 ]─────────────────────────────────────────────
> │ FILE          apk_file/MAX.apk (27,120,772 bytes · ~25.9 MiB)
> │ PACKAGE       com.aistudio.maxapp.vqkrmx (Gradle versionName 1.0 · versionCode 1)
> │ APK SHA-256   05d059a08ac061a39b99b868c060529886d53730f32d95e3c7331a5461fa3241
> │ CERT SHA-256  a172b96dea15807349fd26c0ddc24870c32579204f7358242553c7df560592fb
> │ SIGNING       CN=Android Debug, O=Android, C=US (APK Signature Scheme v2)
> │ CODEBASE      6bd016343c98703641ed3c4d3c4bcd1a7079c1c4 (main)
> └───────────────────────────────────────────────────────────────────────────────
> ```
>
> **Tracked APK:** [`apk_file/MAX.apk`](https://github.com/ANONYMOUSworld112/MAX-App-vintage/raw/main/apk_file/MAX.apk) · **GitHub Releases:** [Releases (`tag: apk`)](https://github.com/ANONYMOUSworld112/MAX-App-vintage/releases) *(note: `tag: apk` on GitHub Releases currently still serves the earlier `MAX V1.3` `app-release.apk` until a v2.0 release asset is uploaded)*.
> Local-first subsystems—voice capture, Idea Vault playback and FTS4 search, Action Engine, exact alarms, local Calendar, Focus/Pomodoro timer, Biometric/PIN App Lock, isolated memory management, on-device Android TTS & `SpeechRecognizer` voice input, and JSON backup/restore—operate **offline out of the box**. Cloud AI capabilities work either via a build compiled with Firebase `google-services.json` (Firebase AI Logic + App Check) **or** via **v2.0 Bring-Your-Own-Key (BYOK)** credentials configured in Settings (custom Gemini API key, Gemini Voice, ElevenLabs, and OpenAI TTS). See [Firebase and AI Configuration](#firebase-and-ai-configuration).

---

```text
 ██████╗██╗   ██╗██████╗ ███████╗██████╗ ██████╗ ██╗      █████╗  ██████╗██╗  ██╗
██╔════╝╚██╗ ██╔╝██╔══██╗██╔════╝██╔══██╗██╔══██╗██║     ██╔══██╗██╔════╝██║ ██╔╝
██║      ╚████╔╝ ██████╔╝█████╗  ██████╔╝██████╔╝██║     ███████║██║     █████╔╝ 
██║       ╚██╔╝  ██╔══██╗██╔══╝  ██╔══██╗██╔══██╗██║     ██╔══██║██║     ██╔═██╗ 
╚██████╗   ██║   ██████╔╝███████╗██║  ██║██████╔╝███████╗██║  ██║╚██████╗██║  ██╗
 ╚═════╝   ╚═╝   ╚═════╝ ╚══════╝╚═╝  ╚═╝╚═════╝ ╚══════╝╚═╝  ╚═╝ ╚═════╝╚═╝  ╚═╝
                                       CYBERBLACK-MAX-phone v2.0 
```

# MAX

**`[ VOICE-FIRST AI PRODUCTIVITY ASSISTANT ]`** · **`[ A CYBERBLACK PRODUCT ]`**

> *Say it once. Hear it again. Get reminded until it is done.*

MAX (`v2.0`) is a native, local-first Android productivity system developed under **CYBERBLACK**. It couples instant `AAC-LC ADTS` voice capture with a searchable Idea Vault, full-app AI command control, multi-provider cloud/on-device voice synthesis, strictly partitioned multi-personality AI assistance (via Firebase AI Logic or BYOK Gemini API keys), and an independent alarm-grade Action Engine.

[![CYBERBLACK](https://img.shields.io/badge/CYBERBLACK-PRODUCT-111110?style=flat-square&labelColor=E55A2B&color=111110)](https://github.com/ANONYMOUSworld112/MAX-App-vintage)
[![Android](https://img.shields.io/badge/ANDROID-API_24%E2%80%9337-111110?style=flat-square&logo=android&logoColor=A4B8AF&labelColor=1C1C19)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/KOTLIN-2.4.21-111110?style=flat-square&logo=kotlin&logoColor=E55A2B&labelColor=1C1C19)](gradle/libs.versions.toml)
[![Jetpack Compose](https://img.shields.io/badge/COMPOSE-BOM_2026.06.01-111110?style=flat-square&logo=jetpackcompose&logoColor=A4B8AF&labelColor=1C1C19)](gradle/libs.versions.toml)
[![Version](https://img.shields.io/badge/VERSION-MAX_V2.0-E55A2B?style=flat-square&labelColor=1C1C19)](https://github.com/ANONYMOUSworld112/MAX-App-vintage)

<details>
<summary><code>[ QUICK NAVIGATION ]</code></summary>

| ID | Section | ID | Section |
|---|---|---|---|
| `00` | [Download MAX for Android](#download-max-for-android) | `08` | [Permissions](#permissions) |
| `01` | [What Is MAX?](#what-is-max) | `09` | [Privacy and Security](#privacy-and-security) |
| `02` | [Key Features](#key-features) | `10` | [Testing](#testing) |
| `03` | [How MAX Works](#how-max-works) | `11` | [Device Compatibility](#device-compatibility) |
| `04` | [Technology Stack](#technology-stack) | `12` | [Documentation Index](#documentation-index) |
| `05` | [Architecture](#architecture) | `13` | [Roadmap and Known Limitations](#roadmap-and-known-limitations) |
| `06` | [Installation and Build Instructions](#installation-and-build-instructions) | `14` | [Contributions and Support](#contributions-and-support) |
| `07` | [Firebase and AI Configuration](#firebase-and-ai-configuration) | `15` | [License and Ownership](#license-and-ownership) |

</details>

---

## What Is MAX?

`[ 01  OVERVIEW ]` · `[ MODEL: TWO-TRACK / ONE-LINK ]`

MAX is engineered for **students, developers, freelancers, and early founders** who think out loud faster than they type—and need spoken context to turn into durable records and reliable execution without cloud lock-in.

Most voice-memo tools stop at flat audio files, while task managers discard spoken nuance. MAX bridges that gap with a **Two-Track, One-Link** model:

```text
[ TRACK A // IDEA VAULT ] ◄──── non-cascading link ──── [ TRACK B // ACTION ENGINE ]
  Immutable .aac + ASR          (sourceNoteId,            Tasks, subtasks & exact
  FTS4 search + overlays         startMs..endMs)          AlarmManager reminders
```

- **Idea Vault (`Track A` — Permanent Memory):** Writes spoken thoughts directly to app-private `.aac` audio, indexes transcripts with SQLite FTS4, and attaches structured summaries without mutating the original recording or raw ASR transcript.
- **Action Engine (`Track B` — Time Pressure):** Schedules tasks, checklists, recurring habits, and exact `AlarmManager` alerts independently of the Idea Vault lifecycle.
- **Non-Cascading One-Way Link:** A reminder can pin a clip window (`sourceNoteId`, `sourceStartMs`, `sourceEndMs`) so the full-screen alarm screen lets you tap **Hear the idea**. Completing or deleting a task never modifies the note; permanently deleting a note stamps linked reminders as `"Original deleted"` so alarms keep firing.

Local-first persistence keeps recording, playback, FTS4 search, task completion, alarms, calendar scheduling, and focus tracking operational with zero internet connectivity.

---

## Key Features

`[ 02 CAPABILITIES ]` · `[ SUBSYSTEM INVENTORY ]`

### 1. Voice Intelligence
`[ RUNTIME: OFFLINE-FIRST ]` · `[ AUDIO: AAC-LC ADTS · 16 kHz MONO · 32 kbps CBR ]`
- **Six Capture Entry Points:** In-app circular capture FAB, Android App Shortcut (`APP_SHORTCUT`), Quick Settings Tile (`MaxQuickCaptureTileService`), Home/Lock-screen Widget (`MaxCaptureWidgetProvider`), optional persistent notification shortcut, and `ASSIST` / `VOICE_COMMAND` intent filters (`QuickCaptureActivity`).
- **Crash-Resilient Native Encoding:** `AdtsAacRecorder` encodes `AudioRecord` PCM through `MediaCodec` into AAC-LC frames with 7-byte ADTS headers, keeping flushed audio playable if the OS kills the process mid-capture.
- **Live Capture Telemetry:** Real-time amplitude `WaveformCanvas`, pause/resume (including automatic pause on audio focus loss), moment bookmarking, 5-second discard undo, `< 100 MB` free-space guard, `1.5 s` minimum / `20 min` free-tier cap (90% warning), and immediate save without waiting on AI.
- **One-Tap Voice Command Input *(New in v2.0)*:** `VoiceCommandRecognizer` wraps Android's `SpeechRecognizer` (`<queries>` `android.speech.RecognitionService`) for hands-free spoken prompts in both `ChatTab` (with automatic spoken response playback) and Settings' AI Command Console.

### 2. Idea Vault
`[ RUNTIME: OFFLINE ]` · `[ INDEX: ROOM @Fts4 ]`
- **Vault Lifecycle & Filters:** Pinning, archiving, 30-day recoverable Trash (auto-purged at startup), multi-select batch actions (Pin, Archive, Trash, Restore, Delete forever), and filters for Pinned, Linked Action, Date Range, Processing State, and Tags.
- **Instant Prefix Search:** Debounced (`150 ms`) SQLite `@Fts4` queries across note titles, TL;DRs, tags, and transcripts.
- **Immutable Ground Truth + Editable Overlays:** Original `.aac` files and `original_asr_json` stay untouched while users revise summaries, tags, or transcript segments (`edited_transcript_json`).
- **MediaSession Playback & Deep Links:** `AudioPlaybackService` delivers background playback, `0.75x`–`2x` speed control, `±10 s` seeking, timestamp bookmarks, and `maxapp://note/{id}?start={ms}&end={ms}` bounded clip links.
- **Scoped Share Exports:** Per-note exports via `FileProvider` in `.aac` audio, `.txt` transcript, `.md` summary, and rendered `.pdf` summary formats.

### 3. AI Assistant
`[ RUNTIME: ONLINE · FIREBASE AI LOGIC / BYOK GEMINI ]` · `[ STREAMING + APP CONTROL ]`
- **Full-App AI Command Engine *(New in v2.0)*:** `MaxAppCommandEngine` (enabled by default via the `Control` chip in `ChatTab` and available in Settings' **AI Command Console** with 40-message persistence in `AiConsoleHistoryStore`) builds a live snapshot of tasks, subtasks, Vault counts, focus stats, and active profile memories, and executes up to 10 validated JSON commands per turn across 16 tools (`create_action`, `complete_action`, `reopen_action`, `update_action`, `reschedule_tomorrow`, `delete_action`, `toggle_subtask`, `create_note`, `pin_note`, `archive_note`, `trash_note`, `restore_note`, `save_memory`, `delete_memory`, `log_focus_session`, `update_setting`). Non-destructive edits support one-tap **Undo**; destructive commands (`delete_action`, `trash_note`, `delete_memory`) pause for explicit **Confirm / Cancel** approval.
- **Custom Gemini API Key Support *(New in v2.0)*:** `DirectGeminiApiClient` lets users supply their own Google AI Studio key in Settings (`gemini-2.5-flash` default, `gemini-2.5-flash-lite`, `gemini-2.5-pro`, or discovered `/v1beta/models`) for Chat (non-search), AI Command Console, Home **AI Agenda** drafting, voice-note processing, and Live Voice summaries—without requiring Firebase `google-services.json`.
- **Multi-Model Chat (`ChatTab`):** Persistent conversation threads isolated by personality profile with streaming responses across `Carbon` (`gemini-4-carbon`), `Neon` (`gemini-4-neon`), `Helium` (`gemini-helium`), and `Flash-Lite` (`gemini-3.5-flash-lite`) with transient failover when using Firebase AI Logic.
- **Seven Assistant Modes:** `MAX Coach`, `Explain`, `Teach Me` (Socratic), `Test Me` (active recall), `Explain Error`, `Strategist`, and `Quick Helper`.
- **Grounded & Contextual:** Optional live Google Search grounding via `gemini-helium` (`Web` chip, Firebase AI Logic) with clickable citation chips, Vault note attachment, isolated profile memory injection, TTS read-aloud, pin-to-memory, and save-to-Vault actions.

### 4. Live Voice
`[ RUNTIME: ONLINE · @PublicPreviewAPI ]` · `[ MODEL: gemini-4-live ]`
- **Bidirectional Audio Session (`VoiceLiveTab`):** Connects to `gemini-4-live` via Firebase AI Logic's `@PublicPreviewAPI` `LiveGenerativeModel` (`Aoede` voice, audio + input/output transcription) supporting mid-turn interruption and in-call text messages.
- **Automatic Vault Archival:** Ending a call with captured turns summarizes the dialogue via Gemini and archives both transcript segments and structured summary in the Idea Vault (`LIVE_VOICE`). *(Requires `RECORD_AUDIO`, network, and Firebase setup; subject to preview API limits.)*

### 5. Deep Research
`[ RUNTIME: ONLINE · SEARCH GROUNDED ]` · `[ MULTI-PHASE ]`
- **Structured Web Synthesis (`ResearchTab`):** Breaks queries into 3 search sub-questions (`gemini-helium`), runs Google Search-grounded lookups per sub-question, streams partial briefs, and compiles a cited Markdown report (`gemini-4-carbon` with `gemini-helium` / `gemini-3.5-flash-lite` fallbacks), inline `[1]`/`[2]` links, and one-tap Vault saving.

### 6. Intelligence Hub
`[ RUNTIME: HYBRID · LOCAL SEARCH + GEMINI SYNTHESIS ]`
- **Ask MAX:** Queries local Idea Vault (FTS4), open actions, active projects, open clients, study topics, and active profile memories, then synthesizes grounded answers with source chips (`MaxIntelligenceRepository`).
- **MAX Student Tools:** AI Study Coach (structured JSON study packages with concepts, formulas, flashcards, revision questions, doubts), interactive `FlashcardDeckDialog` with Android TTS readout and daily streak tracking, Exam Prep Planner, and Spaced Repetition grading (`Weak +1d`, `OK +3d`, `Strong +7d`).
- **MAX Founder Tools:** Human-approved Client & Meeting brief extraction, Follow-up / Business Proposal / Statement of Work drafting, Customer Discovery interview analyzer, and Project Tracker (objective, blockers, decisions).

### 7. Personal Memory
`[ RUNTIME: OFFLINE ]` · `[ ISOLATION: PARTITIONED BY profile_id ]`
- **Isolated Namespaces:** Strict memory partitioning across `PERSONAL`, `STUDENT`, `FOUNDER`, `DEVELOPER`, and custom user profiles (`PersonalityRegistry`, `MaxMemoryEngine`), plus an allow-listed `SHARED_GLOBAL` layer restricted to `PREFERRED_LANGUAGE`, `RESPONSE_STYLE`, `ACCESSIBILITY`, and `INTERACTION_PREF`.
- **Versioned Retrieval Engine:** SHA-256 duplicate detection, immutable `profile_memory_revisions` history, hybrid FTS4 + recency/importance scoring, per-profile `LruCache`, and clean context isolation when switching profiles.

### 8. Action Engine
`[ RUNTIME: OFFLINE ]` · `[ SCHEDULER: AlarmManager + ROOM ]`
- **Tasks, Reminders & Events:** `LOW` / `MEDIUM` / `HIGH` priorities, checklists (`subtasks_json`), recurrence (`NONE`, `DAILY`, `WEEKDAYS`, `WEEKLY`), due dates, and Priority/Due sorting.
- **Deterministic Alarm Pipeline:** Routes alarms through `AlarmScheduler` and `alarm_records` (`setAlarmClock` when exact alarms are permitted, `setAndAllowWhileIdle` fallback), survives reboots/time changes/updates via `BootRecoveryReceiver`, and launches the full-screen `AlarmActivity` with **Hear the idea** playback, dismiss challenges (`TAP`, `MATH`, `CONFIRM_PHRASE`), configurable snooze (`5m`/`10m`/`15m`/`30m`, default `10m`, mirrored in notification Snooze actions and **Preview Alarm Screen**), custom alert audio, and spoken alerts (`SOUND`, `SPEAK`, `SOUND_AND_SPEAK`) powered by Android TTS or pre-cached cloud voice clips.

### 9. Local Calendar
`[ RUNTIME: LOCAL-ONLY ]` · `[ NO EXTERNAL CALENDAR SYNC ]`
- **On-Device Monthly Schedule (`CalendarScreen`):** Monday-first calendar aggregating Tasks, Study revisions, Client follow-ups, and logged Focus sessions with category filtering and Quick-Add creation.
- **Explicit Boundary:** Calendar records reside strictly in Room SQLite; Google Calendar OAuth synchronization is **not implemented**.

### 10. Focus and Pomodoro
`[ RUNTIME: OFFLINE ]` · `[ SERVICE: FocusTimerService ]`
- **Wall-Clock Pomodoro Engine:** `specialUse` foreground service (`pomodoro_focus_timer`) with lock-screen notification controls (`Pause`/`Resume`, `Skip`, `Stop`), `15/25/45/60m` presets, short/long break rotation every 4 cycles, optional task/study auto-completion, 7-day `Canvas` progress chart, daily focus target, and opt-in WorkManager Morning Briefing and Evening Shutdown alerts (`DailyBriefingWorker`).

### 11. Security and Privacy
`[ RUNTIME: OFFLINE ]` · `[ CRYPTO: KEYSTORE AES-256-GCM ]`
- **App Lock:** Optional `BiometricPrompt` gate (`BIOMETRIC_STRONG` / `DEVICE_CREDENTIAL`) via `MaxAppLock` and `AppLockOverlay`, locking automatically on background exit with an explicit **Lock & re-verify now** trigger in Settings and focus-safe prompt guards.
- **Selective At-Rest Encryption:** Sensitive memory categories (`FINANCIAL`, `CUSTOMER_CLIENT`, `COMPANY_DETAIL`, `EXAM_SCHEDULE`, `CREDENTIALS_NOTE`), user-protected `profile_memories` entries, and **v2.0 BYOK API keys** (custom Gemini, ElevenLabs, OpenAI) are encrypted via Android Keystore **AES-256-GCM** (`MemoryCryptoHelper`).
- **API Key Hygiene & Backup Guardrails:** BYOK credentials are transmitted strictly in HTTPS headers (`x-goog-api-key`, `xi-api-key`, `Authorization: Bearer`), excluded from `BackupRepository` JSON exports (18 Room tables + non-sensitive prefs) and `AiConsoleHistoryStore`, and scrubbed from errors/logs. `android:allowBackup="false"`, `.nomedia` recording storage, and `FileProvider` scoped strictly to `recordings/` and `exports/` remain enforced.

### 12. Personalization and Settings
`[ RUNTIME: OFFLINE + OPTIONAL CLOUD VOICE ]` · `[ THEMES: 10 PALETTES · 3 MODES ]`
- **Adaptive Matte Carbon Visual System:** `Dark` (`#121211` base, `#EDEBE5` ink), `Light`, and `System` modes with 10 WCAG AA-verified color palettes (`Carbon Vermilion` `#D9582E` default, `#9FB1A9` sage-mint detail tint), updated launcher & monochrome icons, live theme preview (`AppearanceScreen`), and optional per-personality accent switching.
- **Multi-Provider AI Voice Engine *(New in v2.0)*:** `VoiceApiSection` + `CloudVoiceApiClient` let users choose between `On-device TTS` (offline), `Gemini Voice` (`gemini-2.5-flash-preview-tts`), `ElevenLabs` (`eleven_multilingual_v2`), and `OpenAI TTS` (`gpt-4o-mini-tts`) for alarms, Hear the idea, briefings, and chat read-aloud—with LRU-pruned local caching (`filesDir/cached_alarm_tts`, up to 40 clips) for offline alarm firing and automatic fallback to Android TTS.
- **Home Streaks & AI Agenda *(New in v2.0)*:** Home displays live completion streak, daily focus progress (`STREAK · FOCUS · DONE`), and one-tap **AI Agenda** drafting alongside Morning/Evening briefings.
- **Multilingual AI & TTS:** UI copy stays in English while Gemini replies and TTS alerts support `English`, `Telugu`, `Hindi`, and `Tamil` (`ReplyLanguage`), paired with configurable speech rate and alert audio.
- **Alarm Diagnostics & Transparency:** Real-time `AlarmHealthMonitor`, 5-second test alarm, **Preview Alarm Screen** launcher, configurable snooze presets (`5m`–`30m`), OEM battery setup guidance (`DeviceManufacturerHelper`), monthly AI quota gauge, and local audio storage readout.

---

## How MAX Works

`[ 03  EXECUTION FLOW ]` · `[ OFFLINE vs. ONLINE BOUNDARY ]`

```mermaid
flowchart TD
    IN["Voice / Text Input<br/>(Quick Capture, SpeechRecognizer, Chat, Live Voice, Research)"] --> UI["MAX UI Layer<br/>(Jetpack Compose + Material 3)"]
    UI --> LOCAL["Local Processing & Services<br/>(AdtsAacRecorder, AudioPlaybackService,<br/>AlarmScheduler, FocusTimerService)"]
    UI --> AI_GATE{"User AI Opt-In +<br/>Network + Firebase or BYOK?"}

    AI_GATE -- "Offline / Audio-Only" --> DB["Local Persistence<br/>(Room v7 SQLite + FTS4 +<br/>DataStore + App-Private .aac)"]
    LOCAL --> DB

    AI_GATE -- "Firebase AI Logic" --> CLOUD["Firebase AI Logic + App Check<br/>(Gemini Models + Google Search + Live Voice)"]
    AI_GATE -- "BYOK HTTPS Headers" --> BYOK["Direct HTTPS APIs<br/>(DirectGeminiApiClient + CloudVoiceApiClient:<br/>Gemini / ElevenLabs / OpenAI TTS)"]
    CLOUD --> VAL["Validation & Human Review<br/>(AiResponseValidator -> PENDING Suggestions,<br/>MaxAppCommandEngine Confirm/Undo Gates)"]
    BYOK --> VAL
    VAL --> DB

    DB --> SURFACES["Idea Vault / Actions /<br/>Local Calendar / Memory Manager"]
    SURFACES --> FEEDBACK["User Feedback<br/>(Full-Screen Alarms, Notifications,<br/>Cached Cloud/Android TTS, Share Sheet Exports)"]

    style IN fill:#111110,stroke:#9E9B95,color:#F2EFEA
    style UI fill:#111110,stroke:#9E9B95,color:#F2EFEA
    style LOCAL fill:#111110,stroke:#9E9B95,color:#F2EFEA
    style FEEDBACK fill:#111110,stroke:#9E9B95,color:#F2EFEA
    style AI_GATE fill:#1C1C19,stroke:#E55A2B,color:#F2EFEA
    style CLOUD fill:#1C1C19,stroke:#E55A2B,color:#F2EFEA
    style BYOK fill:#1C1C19,stroke:#E55A2B,color:#F2EFEA
    style VAL fill:#1C1C19,stroke:#E55A2B,color:#F2EFEA
    style DB fill:#111110,stroke:#A4B8AF,color:#F2EFEA
    style SURFACES fill:#111110,stroke:#A4B8AF,color:#F2EFEA
```

- **Offline Boundary:** Audio recording, `.aac` file management, MediaSession playback, Vault FTS4 search, Action Engine, exact alarms, local Calendar, Focus timer, Biometric App Lock, cached alarm voice clips, and JSON backup/restore execute **100% locally** with zero network calls.
- **Online Boundary:** Network requests occur only inside user-opted AI or Cloud Voice flows—via **Firebase AI Logic + App Check** (voice-note AI worker, Chat, Web Search grounding, Deep Research, Live Voice, Ask MAX, Study Coach, Briefings, Client/Discovery extraction) or via **Direct HTTPS BYOK clients** (`DirectGeminiApiClient` for custom Gemini API keys and `CloudVoiceApiClient` for Gemini Voice, ElevenLabs, and OpenAI TTS). On-device `SpeechRecognizer` (`VoiceCommandRecognizer`) delegates to the device's installed recognition service.

---

## Technology Stack

`[ 04  STACK ]` · `[ VERIFIED FROM GRADLE & VERSION CATALOG ]`

All versions below are verified directly against [`gradle/libs.versions.toml`](gradle/libs.versions.toml), [`app/build.gradle.kts`](app/build.gradle.kts), and [`gradle/wrapper/gradle-wrapper.properties`](gradle/wrapper/gradle-wrapper.properties).

| Layer | Technology / Library | Purpose |
|---|---|---|
| **Language** | Kotlin `2.4.21` | Application and host unit/Robolectric test codebase |
| **UI Framework** | Jetpack Compose BOM `2026.06.01`, Material 3 | Declarative UI, adaptive `NavigationBar` / `NavigationRail` |
| **Build System** | AGP `9.1.1`, Gradle `9.3.1`, KSP `2.3.14`, Java `11` bytecode | Android build, Room KSP codegen, Compose compiler |
| **Android SDK** | `minSdk = 24`, `targetSdk = 37`, `compileSdk = 37` | Platform compatibility & API surface |
| **Architecture** | MVVM, Unidirectional Data Flow, `MaxAppContainer` | Lazy constructor injection & reactive `StateFlow` UI |
| **Concurrency** | `kotlinx-coroutines-android` / `core` `1.10.2` | Off-main-thread I/O, streaming, and flow pipelines |
| **Persistence** | Room `2.7.0` (SQLite + FTS4, DB v7), DataStore `1.1.7` | Local relational store, full-text index, typed settings |
| **Background Work** | WorkManager `2.10.1`, `AlarmManager`, Foreground Services, `MediaSession` | AI job queue, exact alarms, capture/playback, Focus timer |
| **Media & Speech** | `AudioRecord`, `MediaCodec` (AAC-LC ADTS), `MediaPlayer`, `SpeechRecognizer`, `TextToSpeech` | `16 kHz` mono `32 kbps` capture, speed playback, voice commands, cloud/local TTS alerts |
| **AI & Voice APIs** | Firebase BOM `35.1.0` (`firebase-ai`, `firebase-appcheck-recaptcha`, `debug`), `HttpURLConnection` REST | Gemini JSON/Search/Live Voice via App Check + direct BYOK Gemini, ElevenLabs & OpenAI TTS |
| **Security** | `androidx.biometric:biometric` `1.1.0`, Keystore `AES/GCM/NoPadding`, `FileProvider` | Biometric/PIN lock, 256-bit memory crypto, scoped sharing |
| **Testing** | JUnit `4.13.2`, Robolectric `4.16.1` (`sdk = 36`), `kotlinx-coroutines-test` `1.10.2` | Host JVM unit, Room SQL, invariant, and theme suites |

---

## Architecture

`[ 05  TOPOLOGY ]` · `[ SINGLE-MODULE MVVM :app ]`

MAX runs as a single `:app` module organized by core platform primitives, repositories, domain rules, and feature packages wired through [`MaxAppContainer.kt`](app/src/main/java/com/example/di/MaxAppContainer.kt), backed by Room v7 (`max_app_v1.db`, 20 entities). See [ARCHITECTURE.md](ARCHITECTURE.md) for invariants `I1`–`I6`.

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # FragmentActivity host, App Check init, Biometric lock, deep links
├── MaxApplication.kt                # Notification channels + background 30-day trash purge
├── di/MaxAppContainer.kt            # Lazy manual dependency graph
├── core/
│   ├── alarms/                      # AlarmHealthMonitor
│   ├── audio/                       # AdtsAacRecorder, AudioStorageManager
│   ├── common/                      # AppCheckInit, DeviceManufacturerHelper, MaxConstants, TimeFormatters
│   ├── database/                    # MaxDatabase (v7), 6 DAOs, 20 entities (FTS4 + Room tables)
│   ├── datastore/                   # MaxPreferencesRepository
│   ├── design/                      # MaxComponents, MaxDesignSystem, WaveformCanvas
│   ├── memory/                      # MaxMemoryEngine (isolated profiles, LRU caches, FTS4 retrieval)
│   ├── navigation/                  # MaxAppRoot (adaptive NavigationBar / NavigationRail + routes)
│   ├── notifications/               # CloudVoiceApiClient, MaxAlertTtsPlayer, MaxNotificationChannels/Helper
│   ├── security/                    # MaxAppLock, MemoryCryptoHelper (Android Keystore AES-256-GCM)
│   └── voice/                       # VoiceCommandRecognizer (on-device SpeechRecognizer wrapper)
├── data/repository/                 # Action, AiConsoleHistoryStore, AiGateway, Backup, DirectGeminiApiClient, Export, Focus, MaxAppCommandEngine, MaxAssistant, MaxIntelligence, Note
├── domain/                          # MaxModels, PersonalityRegistry, AiResponseValidator
├── features/                        # actions, alarm, assistant, calendar, capture, focus, home, memory, note_details, onboarding, settings (incl. ApiKeyAiConsoleSection, VoiceApiSection), vault
├── services/                        # MaxAiProcessingWorker, AlarmScheduler/Receivers, AudioPlaybackService, DailyBriefingWorker, FocusTimerService, RecordingForegroundService/Tile/Widget
└── ui/theme/                        # Color, MaxPalettes (10 palettes), Theme, Type (Inter Tight + JetBrains Mono)
```

### Runtime Layer Breakdown
- **Presentation (`features/`, `core/design/`, `core/navigation/`):** Compose screens observing `StateFlow` with `collectAsStateWithLifecycle()`. Switches automatically between bottom `MaxNavigationBar` (`< 600 dp`) and side `MaxNavigationRail` (`>= 600 dp`).
- **ViewModels (`AssistantViewModel`, `MaxHubViewModel`, `MemoryManagementViewModel`):** Coordinate streaming chat, Live Voice turns, multi-step Deep Research, profile switching, and Intelligence Hub actions.
- **Domain (`domain/`):** Immutable UI projections, `PersonalityRegistry` isolation contracts, and `AiResponseValidator` (strict `org.json` parsing clamping timestamps to `[0, durationMs]` and keeping extracted actions `PENDING`).
- **Repository, Command Engine & Memory (`data/repository/`, `core/memory/`):** Orchestrate Room DAOs, `MaxAppCommandEngine` (full-app AI snapshot + 16 validated tools + undo/confirmation), `DirectGeminiApiClient` (BYOK Gemini HTTPS client), `AiConsoleHistoryStore`, SAF JSON backup/restore, PDF/MD/TXT/AAC exports, and per-profile memory storage/ranking.
- **Persistence (`core/database/`, `core/datastore/`):** Room v7 (`max_app_v1.db`) with FTS4 tables (`notes_fts`, `profile_memories_fts`) and Preferences DataStore (`max_preferences`).
- **Background Execution (`services/`):** `RecordingForegroundService`, `AudioPlaybackService`, `FocusTimerService`, `MaxAiProcessingWorker`, `DailyBriefingWorker`, `AlarmScheduler`, `AlarmReceiver`, `AlarmActionReceiver`, and `BootRecoveryReceiver`.

---

## Installation and Build Instructions

`[ 06  DEPLOY & BUILD ]` · `[ RELEASE APK + SOURCE COMPILE ]`

### A. Install the v2.0 APK

1. Download **`apk_file/MAX.apk`** directly from [`apk_file/MAX.apk`](https://github.com/ANONYMOUSworld112/MAX-App-vintage/raw/main/apk_file/MAX.apk) (or check [GitHub Releases](https://github.com/ANONYMOUSworld112/MAX-App-vintage/releases) for packaged release builds).
2. *(Optional integrity check)* Verify `apk_file/MAX.apk` matches SHA-256 `05d059a08ac061a39b99b868c060529886d53730f32d95e3c7331a5461fa3241`.
3. Open `MAX.apk` on your Android device (Android 7.0 / API 24 or higher; runtime checks primarily target Android 10–16+).
4. On Android 8.0+, enable **Allow from this source** for your browser or file manager under *Install unknown apps*.
5. Complete installation and open **MAX**.
6. Walk through streamlined onboarding (zero age gate; optionally pick a palette, toggle AI summaries, and grant Microphone, Notification, or Exact Alarm permissions—all editable later in **Settings**, where you can also plug in your own Gemini, ElevenLabs, or OpenAI API keys).

> [!WARNING]
> **Signing & Upgrade Constraint:** `apk_file/MAX.apk` is signed with the workspace debug key (`CN=Android Debug, O=Android, C=US`, `SHA-256: a172b96dea15807349fd26c0ddc24870c32579204f7358242553c7df560592fb`), whereas the earlier `MAX V1.3` release `app-release.apk` was signed with `CN=MAX App, O=MAX, C=US` (`SHA-256: 56eb3df4879874aca592b18dd4bd8470d088134531f986d70e7ca24cd8079654`). Android blocks installing across different signing certificates unless the existing installation is uninstalled first.

### B. Build from Source

#### Prerequisites
- **JDK 21** (verified with OpenJDK Temurin `21.0.13.1`; `compileOptions` target Java 11)
- **Android SDK** with `compileSdk = 37` (`android-37.0` platform) and Android Build Tools (`36.0.0` verified)
- **Gradle Wrapper `9.3.1`** (`gradlew` + `gradle/wrapper/gradle-wrapper.jar`)
- **AGP `9.1.1`**, **Kotlin `2.4.21`**, **KSP `2.3.14`**

#### Clone and Point to Android SDK
```bash
git clone https://github.com/ANONYMOUSworld112/MAX-App-vintage.git
cd MAX-App-vintage
```
Ensure `ANDROID_HOME` is exported or create a gitignored `local.properties`:
```properties
sdk.dir=/path/to/Android/Sdk
```

#### Build & Test Commands

**Linux / macOS (and Git Bash / WSL on Windows):**
```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

**Windows Command Prompt / PowerShell:**
> [!NOTE]
> Only the Unix `gradlew` wrapper script is tracked in this repository (`gradlew.bat` is not present). On Windows, run via Git Bash (`bash ./gradlew ...`), Android Studio, or invoke `GradleWrapperMain` directly with JDK 21:
```powershell
java -Xmx64m "-Dorg.gradle.appname=gradlew" -classpath ".\gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain :app:assembleDebug
java -Xmx64m "-Dorg.gradle.appname=gradlew" -classpath ".\gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain :app:testDebugUnitTest
```

**Release Builds (`:app:assembleRelease`):**
[`app/build.gradle.kts`](app/build.gradle.kts) reads release signing inputs from environment variables (`KEYSTORE_PATH` defaulting to `my-upload-key.jks`, `STORE_PASSWORD`, and `KEY_PASSWORD`) using key alias `"upload"`. Supply your own keystore and environment variables when building signed releases; no signing secrets are stored in the repository.

---

## Firebase and AI Configuration

`[ 07  AI GATEWAY ]` · `[ FIREBASE AI LOGIC + BYOK API KEYS + ISOLATED MEMORY ]`

### Fresh Clone Build vs. Live AI Execution
- **Compiling Without `google-services.json`:** `app/google-services.json` is intentionally not tracked. Because [`app/build.gradle.kts`](app/build.gradle.kts) configures `MissingGoogleServicesStrategy.WARN` and [`gradle.properties`](gradle.properties) enables `googleServices.missing.passthrough=true`, both `:app:assembleDebug` and `:app:testDebugUnitTest` compile cleanly on a fresh clone.
- **v2.0 Bring-Your-Own-Key (BYOK) Path (No Firebase Required for Direct Flows):** In Settings (`Custom Gemini API key` and `AI Voice engine`), users can supply their own Gemini, ElevenLabs, or OpenAI API keys at runtime. When **Custom Gemini API key** is active, voice-note transcription/structuring (`AiGatewayRepository`), Chat without Web Search (`MaxAssistantRepository`), Live Voice transcript summarization (`summarizeVoiceTranscript`), `MaxAppCommandEngine` (Chat Control, Settings AI Command Console, Home **AI Agenda**), and `Gemini Voice` TTS bypass Firebase and connect directly over HTTPS (`x-goog-api-key`).
- **Firebase AI Logic Scope:** Without a provisioned `app/google-services.json`, Search-grounded Chat (`Web`), Deep Web Research, Live Voice bidirectional audio (`gemini-4-live`), and Intelligence Hub workflows (`MaxIntelligenceRepository`: Ask MAX, Study Coach, Exam Planner, Client Brief Extraction, Proposal Drafting, Customer Discovery) cannot reach Firebase AI Logic.

### Wiring Your Own Firebase Project
1. Register Android application ID `com.aistudio.maxapp.vqkrmx` (or modify `applicationId` in [`app/build.gradle.kts`](app/build.gradle.kts)) in the Firebase Console.
2. Enable **Firebase AI Logic** (Gemini Developer API / Vertex AI in Firebase) and **Firebase App Check**.
3. Place the downloaded configuration at `app/google-services.json` (never commit private credentials).
4. **App Check Setup ([`AppCheckInit.kt`](app/src/main/java/com/example/core/common/AppCheckInit.kt)):**
   - **Debug builds:** Installs `DebugAppCheckProviderFactory` and reads an optional `FIREBASE_APPCHECK_DEBUG_TOKEN` Intent extra synchronously before initialization.
   - **Release builds:** Installs `RecaptchaAppCheckProviderFactory` using `R.string.recaptcha_site_key` in [`app/src/main/res/values/firebase_applet_config.xml`](app/src/main/res/values/firebase_applet_config.xml); replace that site key when deploying with your own Firebase/reCAPTCHA project.
5. **No Bundled Keys:** Per [`.env.example`](.env.example), MAX bundles zero compile-time Gemini, ElevenLabs, or OpenAI keys; any runtime BYOK keys are user-entered in Settings and encrypted locally with Android Keystore.

### Wired Gemini & Voice Models

| Workflow | Primary Model (Firebase / Direct BYOK) | Fallback / Secondary Model | Source |
|---|---|---|---|
| Voice transcription & JSON structuring | `gemini-4-hydrogen` (`LOW`) · or BYOK `gemini-2.5-flash` | `gemini-3.5-flash-lite` (`MINIMAL`) | [`AiGatewayRepository.kt`](app/src/main/java/com/example/data/repository/AiGatewayRepository.kt) |
| Assistant Chat (selectable models) | `gemini-4-carbon`, `gemini-4-neon`, `gemini-helium`, `gemini-3.5-flash-lite` · or BYOK `gemini-2.5-flash` / `-lite` / `-pro` | `gemini-3.5-flash-lite` on transient errors | [`MaxAssistantRepository.kt`](app/src/main/java/com/example/data/repository/MaxAssistantRepository.kt), [`DirectGeminiApiClient.kt`](app/src/main/java/com/example/data/repository/DirectGeminiApiClient.kt) |
| Full-App AI Command Engine & Agenda | BYOK `gemini-2.5-flash` (when active) · or Firebase `gemini-4-hydrogen` (`LOW`) | `gemini-3.5-flash-lite` (`MINIMAL`) | [`MaxAppCommandEngine.kt`](app/src/main/java/com/example/data/repository/MaxAppCommandEngine.kt) |
| Search-grounded Chat | `gemini-helium` + `Tool.googleSearch()` (Firebase AI Logic) | `gemini-3.5-flash-lite` | [`MaxAssistantRepository.kt`](app/src/main/java/com/example/data/repository/MaxAssistantRepository.kt) |
| Deep Web Research | `gemini-helium` (plan + search), `gemini-4-carbon` (report) | `gemini-helium` → `gemini-3.5-flash-lite` | [`MaxAssistantRepository.kt`](app/src/main/java/com/example/data/repository/MaxAssistantRepository.kt) |
| Live Voice *(Preview API)* | `gemini-4-live` (`Aoede` voice) | `gemini-helium` / `gemini-3.5-flash-lite` or BYOK summary | [`MaxAssistantRepository.kt`](app/src/main/java/com/example/data/repository/MaxAssistantRepository.kt) |
| Intelligence Hub (Ask MAX, Study, Founder, Briefings) | `gemini-4-hydrogen` (`ThinkingLevel.LOW`) | `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) | [`MaxIntelligenceRepository.kt`](app/src/main/java/com/example/data/repository/MaxIntelligenceRepository.kt) |
| AI Voice Synthesis *(New in v2.0)* | `gemini-2.5-flash-preview-tts`, `eleven_multilingual_v2`, `gpt-4o-mini-tts` | On-device Android `TextToSpeech` | [`CloudVoiceApiClient.kt`](app/src/main/java/com/example/core/notifications/CloudVoiceApiClient.kt), [`MaxAlertTtsPlayer.kt`](app/src/main/java/com/example/core/notifications/MaxAlertTtsPlayer.kt) |

- **Opt-In Processing & Cap:** AI note processing defaults to explicit user consent (onboarding + **Settings → AI & Personalities**) with a **`40` background AI note jobs/month** limit enforced by `MaxPreferencesRepository`. Disabling AI keeps MAX in local **Audio-only** mode.

### Multi-Personality Isolated Memory Engine
- Built-in profiles in [`PersonalityRegistry.kt`](app/src/main/java/com/example/domain/personality/PersonalityRegistry.kt): `PERSONAL`, `STUDENT`, `FOUNDER`, and `DEVELOPER`, plus user-created custom profiles.
- Every DAO query, FTS4 index lookup (`profile_memories_fts`), SHA-256 deduplication check, revision history (`profile_memory_revisions`), bounded `LruCache` (`24` entries/profile), and `chat_threads` history is isolated by `profile_id`.
- `SHARED_GLOBAL` rejects categories outside `PREFERRED_LANGUAGE`, `RESPONSE_STYLE`, `ACCESSIBILITY`, and `INTERACTION_PREF` and merges only when the active profile opts into `allow_shared_memory`.

---

## Permissions

`[ 08  MANIFEST SCOPE ]` · `[ LEAST-PRIVILEGE MATRIX ]`

Every permission below is verified directly against [`app/src/main/AndroidManifest.xml`](app/src/main/AndroidManifest.xml) and merged library manifests:

| Permission | Scope | Purpose | Fallback When Denied |
|---|---|---|---|
| `RECORD_AUDIO` | Runtime | Quick voice capture (`QuickCaptureActivity`) and Live Voice (`VoiceLiveTab`) | Prompts clearly; mic capture never auto-starts |
| `POST_NOTIFICATIONS` | Runtime (API 33+) | Recording banner, saved confirmation, alarms, Pomodoro timer, briefings | `AlarmHealthBanner` flags missing permission |
| `SCHEDULE_EXACT_ALARM` | Special (API 31+) | Exact `AlarmManager.setAlarmClock()` reminder firing | Falls back to `setAndAllowWhileIdle()` and warns |
| `USE_FULL_SCREEN_INTENT` | Special (API 34+) | Full-screen `AlarmActivity` over lock screen | High-priority notification with Snooze / Done actions |
| `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_MICROPHONE` | Normal + FGS | Screen-off AAC-LC capture with active mic indicator | N/A |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Normal + FGS | Screen-off Idea Vault playback via `MediaSession` | N/A |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Normal + FGS | Background Focus/Pomodoro timer (`pomodoro_focus_timer`) | N/A |
| `INTERNET` & `ACCESS_NETWORK_STATE` | Normal | WorkManager connectivity checks, Firebase AI Logic, and BYOK Gemini/TTS HTTPS requests | Offline Vault, Actions, Calendar, Focus, and cached/Android TTS remain usable |
| `VIBRATE`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK` | Normal | Haptic cues, alarm vibration, reboot/timezone alarm recovery | N/A |
| `USE_BIOMETRIC` *(merged from `androidx.biometric`)* | Normal | Optional Biometric / device PIN lock (`MaxAppLock`) | Disabled when device lacks enrolled credentials |
| `<queries>` `android.speech.RecognitionService` *(New in v2.0)* | Package Visibility | Allows `VoiceCommandRecognizer` to bind the system `SpeechRecognizer` on Android 11+ | Surfaces clear unavailable message; text input stays usable |

MAX does **not** request `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_*`, `ACCESS_FINE_LOCATION`, or `BIND_ACCESSIBILITY_SERVICE`.

---

## Privacy and Security

`[ 09  SECURITY POSTURE ]` · `[ KEYSTORE AES-256-GCM + APP SANDBOX ]`

- **Private Recording Directory:** Recorded `.aac` clips live inside `context.filesDir/recordings/` using UUID filenames and a `.nomedia` sentinel so gallery/media scanners ignore them.
- **Selective At-Rest Encryption:** `MemoryCryptoHelper` encrypts `title` and `content` using Android Keystore **AES-256-GCM** (`ENC_V1:` envelope, `256`-bit key) for sensitive memory categories (`FINANCIAL`, `CUSTOMER_CLIENT`, `COMPANY_DETAIL`, `EXAM_SCHEDULE`, `CREDENTIALS_NOTE`) and user-protected `profile_memories` entries (stripping plaintext `keywords_csv` from FTS), as well as user-entered **BYOK API keys** (`encryptedCustomGeminiApiKey`, `encryptedElevenLabsApiKey`, `encryptedOpenAiApiKey`) stored in `max_preferences` DataStore. Standard Room tables (`notes`, `action_items`, `chat_messages`, etc.) and user-initiated JSON exports (`BackupRepository`) are **not** encrypted by MAX and depend on Android's sandbox / user storage handling. *(Non-Keystore JVM/Robolectric test hosts use a reversible `LOCAL_V1:` test envelope.)*
- **Network & Backup Isolation:** `android:allowBackup="false"` blocks silent cloud Auto Backup. BYOK API keys are sent strictly via HTTP headers (`x-goog-api-key`, `xi-api-key`, `Authorization: Bearer`)—never query parameters—excluded from `BackupRepository` JSON exports and `AiConsoleHistoryStore` transcripts, and scrubbed (`[REDACTED]` / `[REDACTED_KEY]`) from errors/logs; ElevenLabs Voice IDs are validated against `^[A-Za-z0-9_-]{4,64}$`. Share Sheet exports (`ExportRepository`) run via `FileProvider` restricted strictly to `recordings/` and `exports/` paths ([`file_paths.xml`](app/src/main/res/xml/file_paths.xml)).
- **App Lock:** Optional `BiometricPrompt` lock (`BIOMETRIC_STRONG` / `DEVICE_CREDENTIAL` on API 30+; `BIOMETRIC_WEAK` / `DEVICE_CREDENTIAL` on API 24–29) re-locks MAX on background exit or on demand via **Lock & re-verify now**.
- **AI Safety & Command Confirmation:** Cloud traffic routes through Firebase AI Logic + App Check or direct HTTPS BYOK clients; `AiResponseValidator` validates JSON schemas and enforces Invariant I4 (`PENDING` suggestions, user-approved client briefs), while `MaxAppCommandEngine` requires explicit UI confirmation before executing destructive commands (`delete_action`, `trash_note`, `delete_memory`).

---

## Testing

`[ 10  VERIFICATION ]` · `[ 44 / 44 UNIT + ROBOLECTRIC PASS ]`

### Executed Unit & Robolectric Suite
Verified on host JVM (`OpenJDK 21.0.13.1`, Robolectric `4.16.1` pinned to `sdk = 36` in [`robolectric.properties`](app/src/test/resources/robolectric.properties)):

```bash
./gradlew :app:testDebugUnitTest
```

```text
STATUS // PASS : 44 / 44 tests executed (0 failed, 0 skipped) across 7 test suites
```

| Test Suite | Tests | Verified Coverage |
|---|---|---|
| [`MaxInvariantsRobolectricTest.kt`](app/src/test/java/com/example/MaxInvariantsRobolectricTest.kt) | 15 | Invariants I1 & I3, Vault FTS4 search, `AlarmScheduler` FK cleanup, spaced repetition, source-note links, daily briefings, reply languages, chat cascade, study streaks, flashcard fallback, custom alert/TTS routing, Room v3→v4 migration |
| [`MultiPersonalityMemoryTest.kt`](app/src/test/java/com/example/MultiPersonalityMemoryTest.kt) | 10 | All 8 multi-personality isolation acceptance tests, duplicate hashing, custom profiles, Room v4→v5 migration safety |
| [`FocusAndVoiceTest.kt`](app/src/test/java/com/example/FocusAndVoiceTest.kt) | 8 | Weekly focus bucketing/streaks, Pomodoro short/long break rotation, subtask JSON serialization |
| [`ThemeSystemTest.kt`](app/src/test/java/com/example/ThemeSystemTest.kt) | 6 | 10-palette registry, default matte carbon tokens, personality accents, WCAG AA contrast (`>= 4.5:1`) across all 10 dark/light themes |
| [`AiResponseValidatorTest.kt`](app/src/test/java/com/example/AiResponseValidatorTest.kt) | 3 | Timestamp clamping, max 7 key points / 3 tags, ISO date parsing, fallback titles |
| [`ExampleRobolectricTest.kt`](app/src/test/java/com/example/ExampleRobolectricTest.kt) | 1 | Robolectric application context check |
| [`ExampleUnitTest.kt`](app/src/test/java/com/example/ExampleUnitTest.kt) | 1 | Host JUnit baseline check |

### Pending Instrumentation, v2.0 Coverage & Hardware Matrix
- **New v2.0 Unit Test Gaps:** Dedicated unit/Robolectric tests for `MaxAppCommandEngine`, `DirectGeminiApiClient`, `CloudVoiceApiClient`, `VoiceCommandRecognizer`, and `AiConsoleHistoryStore` have not been added yet.
- **Instrumentation Stub:** [`ExampleInstrumentedTest.kt`](app/src/androidTest/java/com/example/ExampleInstrumentedTest.kt) (`useAppContext`) requires a physical Android device or emulator (`connectedDebugAndroidTest`).
- **Pending Physical-Device Benchmarks (Not Yet Executed):**
  - Cold/warm `QuickCaptureActivity` launch timing (`<= 1.5s` / `<= 800ms` budget).
  - 4-device AAC-LC ADTS recording survival after forced process termination and call/Bluetooth handoffs.
  - 5,000-note FTS4 query benchmark (`< 150 ms` target).
  - Overnight Doze, reboot, and timezone-shift alarm soak tests.
  - Hardware Android Keystore `ENC_V1:` cryptographic verification (memories + BYOK keys), live Firebase App Check + Gemini + BYOK + Cloud Voice end-to-end tests, multi-language TTS playback, TalkBack navigation, and R8 release + Baseline Profile profiling.

---

## Device Compatibility

`[ 11  TARGET MATRIX ]` · `[ MIN SDK 24 // TARGET SDK 37 ]`

- **Configured SDK Envelope:** `minSdk = 24` (Android 7.0), `targetSdk = 37`, `compileSdk = 37`.
- **Primary Runtime Target:** Designed and API-guarded chiefly for **Android 10 (API 29) through Android 16+**, including runtime checks for `PlaybackParams` (API 23+), Notification Channels (API 26+), `SCHEDULE_EXACT_ALARM` (API 31+), `POST_NOTIFICATIONS` (API 33+), `USE_FULL_SCREEN_INTENT` and `TileService` `PendingIntent` behavior (API 34+), and `BiometricManager` strong/credential authenticators (API 30+).
- **Adaptive Layouts:** `BoxWithConstraints` switches cleanly between bottom `MaxNavigationBar` (`< 600 dp`) and side `MaxNavigationRail` (`>= 600 dp`) for tablets and foldables.
- **OEM Battery Mitigation:** Aggressive process killing on Xiaomi/Redmi/POCO, Samsung Galaxy, OnePlus/OPPO/Realme, and Vivo/iQOO ROMs can delay exact alarms or foreground capture. Built-in setup guides in [`DeviceManufacturerHelper.kt`](app/src/main/java/com/example/core/common/DeviceManufacturerHelper.kt) link users directly to standard Android battery/autostart settings without accessibility workarounds.
- **Compatibility Disclaimer:** Comprehensive physical multi-OEM hardware testing remains pending; uniform behavior across custom vendor firmware is not yet verified.

---

## Documentation Index

`[ 12 TECHNICAL DOCS ]` · `[ REPOSITORY ARCHIVE ]`

> [!NOTE]
> Several architecture and design documents below capture earlier `v1.0`–`v1.4` milestones (for example, `DATABASE_SCHEMA.md` covers Room v1 prior to v7 tables, `DESIGN_SYSTEM.md` describes the earlier charcoal palette, `SECURITY.md` mentions a since-removed 18+ age gate, `KNOWN_ISSUES.md` lists Live Voice and Deep Research as deferred prior to implementation, and `CHANGELOG.md` ends at `v1.4.0` prior to the `v2.0` BYOK, AI Command Engine, and Cloud Voice release). Where documents diverge, the Kotlin sources and Gradle configuration are authoritative.

| Documentation | Scope |
|---|---|
| [ARCHITECTURE.md](ARCHITECTURE.md) | Layered MVVM structure, services, and Core Invariants (`I1`–`I6`) |
| [PROJECT_AUDIT.md](PROJECT_AUDIT.md) | Initial template audit and dependency alignment notes |
| [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md) | Base Two-Track Room schema (v1 Idea Vault & Action Engine tables) |
| [MEMORY_DATABASE_SCHEMA.md](MEMORY_DATABASE_SCHEMA.md) | Isolated Multi-Personality Memory schema (added in Room v5) |
| [MEMORY_ISOLATION_POLICY.md](MEMORY_ISOLATION_POLICY.md) | Partitioning guarantees, `SHARED_GLOBAL` allow-list, and AES-256-GCM rules |
| [MEMORY_RETRIEVAL_ENGINE.md](MEMORY_RETRIEVAL_ENGINE.md) | Hybrid FTS4 + recency/importance scoring and prompt budgeting |
| [MEMORY_MIGRATION.md](MEMORY_MIGRATION.md) | Non-destructive Room v4 → v5 legacy memory migration specification |
| [MEMORY_TESTING_REPORT.md](MEMORY_TESTING_REPORT.md) | Acceptance test report for the Multi-Personality Memory Engine |
| [PERSONALITY_ARCHITECTURE.md](PERSONALITY_ARCHITECTURE.md) | Built-in and extensible custom personality profiles |
| [REQUIREMENTS_TRACEABILITY.md](REQUIREMENTS_TRACEABILITY.md) | Capture (`C1`–`C11`), Vault (`V1`–`V12`), and Invariant traceability matrix |
| [AI_INTEGRATION.md](AI_INTEGRATION.md) | Voice-note Gemini gateway, failover, and quota policy (pre-Live/Research expansion) |
| [PERMISSIONS.md](PERMISSIONS.md) | Android permission matrix and graceful fallback behavior |
| [SECURITY.md](SECURITY.md) | Security posture and privacy boundaries |
| [DEVICE_COMPATIBILITY.md](DEVICE_COMPATIBILITY.md) | API-gated features, OEM guidance, and adaptive layout notes |
| [PERFORMANCE_AUDIT.md](PERFORMANCE_AUDIT.md) | Main-thread protection, Compose optimizations, and pending benchmarks |
| [PERFORMANCE_BUDGET.md](PERFORMANCE_BUDGET.md) | Latency, frame-time, and search performance targets |
| [TESTING_STRATEGY.md](TESTING_STRATEGY.md) | Automated unit/Robolectric strategy and physical-device test matrix |
| [BUILD_AND_RELEASE.md](BUILD_AND_RELEASE.md) | Gradle build setup and Play release checklist |
| [CHANGELOG.md](CHANGELOG.md) | Milestone changelog (`v1.0.0-alpha` through `v1.4.0`) |
| [KNOWN_ISSUES.md](KNOWN_ISSUES.md) | Known open technical items and historical backlog notes |
| [DECISIONS.md](DECISIONS.md) | Architecture Decision Records (`ADR-001` through `ADR-006`) |
| [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) | Design system tokens, typography, and component catalog (`v1.1` baseline) |
| [UI_UX_AUDIT.md](UI_UX_AUDIT.md) | UI/UX audit and component consolidation summary |
| [ACCESSIBILITY_AUDIT.md](ACCESSIBILITY_AUDIT.md) | WCAG AA contrast verification, touch targets, and TalkBack pending checks |

Additional design/milestone records at repository root: [COLOR_PALETTE_REFERENCE.md](COLOR_PALETTE_REFERENCE.md), [NAVIGATION_DESIGN.md](NAVIGATION_DESIGN.md), [REDESIGN_PLAN.md](REDESIGN_PLAN.md), [THEME_IMPLEMENTATION.md](THEME_IMPLEMENTATION.md), and [UI_TESTING_REPORT.md](UI_TESTING_REPORT.md).

---

## Roadmap and Known Limitations

`[ 13 GAPS & HORIZON ]` · `[ VERIFIED CONSTRAINTS ]`

### Verified Current Limitations
- **Physical Benchmarks & v2.0 Test Suites Pending:** Dedicated unit tests for `MaxAppCommandEngine`, `DirectGeminiApiClient`, `CloudVoiceApiClient`, and `VoiceCommandRecognizer`, plus capture cold-start latency, 4-device ADTS codec recovery, 5,000-note FTS4 timing, overnight Doze alarm soak tests, and TalkBack audits await execution.
- **No `:benchmark` / R8 Baseline Profile Module:** Automated Macrobenchmark profiling is not added yet, and release R8 shrinking (`isMinifyEnabled = false`) is currently disabled in [`app/build.gradle.kts`](app/build.gradle.kts).
- **Orphaned Recording Recovery Scope:** `NoteRepository.recoverOrphanedAudioFiles()` is not auto-triggered at launch and currently scans pending AI note paths rather than all persisted notes.
- **Audio & Encrypted Keys Excluded from JSON Backups:** `BackupRepository` serializes all 18 user Room tables and non-sensitive preferences to JSON; `.aac` audio clips, `cached_alarm_tts` voice caches, and encrypted BYOK API keys stay strictly on-device.
- **Local-Only Scope:** Google Calendar OAuth sync, cross-device cloud sync, Play Billing, and non-English UI localization are **not implemented**.
- **Hybrid AI Config Dependency:** Direct Gemini Chat (non-search), AI Command Console, Home AI Agenda, voice-note processing, and Gemini/ElevenLabs/OpenAI Voice TTS work with runtime BYOK keys in Settings; Search-grounded Chat, Deep Research, Live Voice, and Intelligence Hub still require `app/google-services.json` from a configured Firebase project.

### Future Exploration *(Unscheduled)*
- Automated physical-device Macrobenchmark + Baseline Profile generation (`:benchmark` module) and verified R8 shrinking.
- Full-table startup orphaned `.aac` scanner (`SELECT audio_path FROM notes`) and optional encrypted audio backup bundles.
- Optional cloud account sync or external calendar bridges in a future architectural milestone.

---

## Contributions and Support

`[ 14  MAINTAINER CHANNELS ]` · `[ ISSUES & PATCHES ]`

- **Bug Reports & Feature Requests:** Open an issue via [GitHub Issues](https://github.com/ANONYMOUSworld112/MAX-App-vintage/issues) with device model, Android version, reproduction steps, and logs.
- **Technical Questions:** Use [GitHub Issues](https://github.com/ANONYMOUSworld112/MAX-App-vintage/issues) for architecture, build, or Firebase configuration inquiries.
- **Security Disclosures:** Review [SECURITY.md](SECURITY.md) before reporting vulnerabilities and avoid posting credentials or exploit payloads publicly.
- **Direct Email (Queries & Patch Fixes):** [`anonyy063@gmail.com`](mailto:anonyy063@gmail.com)
- **Contribution Baseline:** No separate `CONTRIBUTING.md` is currently included; align changes with the MVVM/Two-Track invariants in [ARCHITECTURE.md](ARCHITECTURE.md) and verify with `./gradlew :app:testDebugUnitTest`.

---

## License and Ownership

`[ 15  RIGHTS & BRAND ]` · `[ CYBERBLACK ]`

**No `LICENSE` file is currently included in this repository.** All rights remain reserved unless an explicit license file is added; public repository visibility does not grant rights to reuse, modify, or redistribute source code or compiled binaries.

**MAX** is developed and maintained under the **CYBERBLACK** brand (`ANONYMOUSworld112`).

```text
┌────────────────────────────────────────────────────────────┐
│  MAX  ×  CYBERBLACK                                        │
│  Voice-First AI Productivity Assistant // Android Native   │
└────────────────────────────────────────────────────────────┘
```
