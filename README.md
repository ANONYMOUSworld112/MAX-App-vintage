> ## Download MAX for Android
>
> `[ ANDROID APK ]` · **Release `MAX V1.3` (`tag: apk`) on GitHub**
>
> [![Download MAX APK](https://img.shields.io/badge/DOWNLOAD_APK-app--release.apk-E55A2B?style=for-the-badge&logo=android&logoColor=F2EFEA&labelColor=111110)](https://github.com/ANONYMOUSworld112/MAX-App-vintage/releases/download/apk/app-release.apk)
> [![GitHub Release](https://img.shields.io/badge/RELEASE-MAX_V1.3_%28tag%3A_apk%29-111110?style=for-the-badge&logo=github&logoColor=F2EFEA)](https://github.com/ANONYMOUSworld112/MAX-App-vintage/releases/tag/apk)
> [![All Releases](https://img.shields.io/badge/RELEASES-VIEW_ALL-111110?style=for-the-badge&labelColor=1C1C19&color=9E9B95)](https://github.com/ANONYMOUSworld112/MAX-App-vintage/releases)
>
> ```text
> ┌─[ RELEASE MANIFEST // VERIFIED ]──────────────────────────────────────────────
> │ FILE          app-release.apk (19,224,856 bytes · ~18.3 MiB)
> │ PACKAGE       com.aistudio.maxapp.vqkrmx (versionName 1.0 · versionCode 1)
> │ APK SHA-256   2467e91113f60640faff315189c098fbc53401b33bc496680fe90d759b5ad135
> │ CERT SHA-256  56eb3df4879874aca592b18dd4bd8470d088134531f986d70e7ca24cd8079654
> │ SIGNING       CN=MAX App, O=MAX, C=US (APK Signature Scheme v2)
> │ TARGET        10447cd2d119d9a4cf3d11241d3fc07589be7cb7 (main)
> └───────────────────────────────────────────────────────────────────────────────
> ```
>
> **Direct APK:** [`app-release.apk`](https://github.com/ANONYMOUSworld112/MAX-App-vintage/releases/download/apk/app-release.apk) · **Release Tag:** [GitHub Releases](https://github.com/ANONYMOUSworld112/MAX-App-vintage/releases) ·
> Local-first subsystems—voice capture, Idea Vault playback and FTS4 search, Action Engine, exact alarms, local Calendar, Focus/Pomodoro timer, Biometric/PIN App Lock, isolated memory management, and JSON backup/restore—operate **offline out of the box**. Cloud Gemini AI capabilities require a build compiled with a provisioned Firebase `google-services.json` configuration (not tracked in this repository and absent from the published `app-release.apk` resource bundle). See [Firebase and AI Configuration](#firebase-and-ai-configuration).

---

```text
 ██████╗██╗   ██╗██████╗ ███████╗██████╗ ██████╗ ██╗      █████╗  ██████╗██╗  ██╗
██╔════╝╚██╗ ██╔╝██╔══██╗██╔════╝██╔══██╗██╔══██╗██║     ██╔══██╗██╔════╝██║ ██╔╝
██║      ╚████╔╝ ██████╔╝█████╗  ██████╔╝██████╔╝██║     ███████║██║     █████╔╝ 
██║       ╚██╔╝  ██╔══██╗██╔══╝  ██╔══██╗██╔══██╗██║     ██╔══██║██║     ██╔═██╗ 
╚██████╗   ██║   ██████╔╝███████╗██║  ██║██████╔╝███████╗██║  ██║╚██████╗██║  ██╗
 ╚═════╝   ╚═╝   ╚═════╝ ╚══════╝╚═╝  ╚═╝╚═════╝ ╚══════╝╚═╝  ╚═╝ ╚═════╝╚═╝  ╚═╝
                                       CYBERBLACK-MAX-phone v1.3 
```

# MAX

**`[ VOICE-FIRST AI PRODUCTIVITY ASSISTANT ]`** · **`[ A CYBERBLACK PRODUCT ]`**

> *Say it once. Hear it again. Get reminded until it is done.*

MAX is a native, local-first Android productivity system developed under **CYBERBLACK**. It couples instant `AAC-LC ADTS` voice capture with a searchable Idea Vault, strictly partitioned multi-personality AI assistance via Firebase AI Logic, and an independent alarm-grade Action Engine.

[![CYBERBLACK](https://img.shields.io/badge/CYBERBLACK-PRODUCT-111110?style=flat-square&labelColor=E55A2B&color=111110)](https://github.com/ANONYMOUSworld112/MAX-App-vintage)
[![Android](https://img.shields.io/badge/ANDROID-API_24%E2%80%9337-111110?style=flat-square&logo=android&logoColor=A4B8AF&labelColor=1C1C19)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/KOTLIN-2.4.21-111110?style=flat-square&logo=kotlin&logoColor=E55A2B&labelColor=1C1C19)](gradle/libs.versions.toml)
[![Jetpack Compose](https://img.shields.io/badge/COMPOSE-BOM_2026.06.01-111110?style=flat-square&logo=jetpackcompose&logoColor=A4B8AF&labelColor=1C1C19)](gradle/libs.versions.toml)
[![Latest Release](https://img.shields.io/badge/RELEASE-MAX_V1.3-E55A2B?style=flat-square&labelColor=1C1C19)](https://github.com/ANONYMOUSworld112/MAX-App-vintage/releases/tag/apk)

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

### 2. Idea Vault
`[ RUNTIME: OFFLINE ]` · `[ INDEX: ROOM @Fts4 ]`
- **Vault Lifecycle & Filters:** Pinning, archiving, 30-day recoverable Trash (auto-purged at startup), multi-select batch actions (Pin, Archive, Trash, Restore, Delete forever), and filters for Pinned, Linked Action, Date Range, Processing State, and Tags.
- **Instant Prefix Search:** Debounced (`150 ms`) SQLite `@Fts4` queries across note titles, TL;DRs, tags, and transcripts.
- **Immutable Ground Truth + Editable Overlays:** Original `.aac` files and `original_asr_json` stay untouched while users revise summaries, tags, or transcript segments (`edited_transcript_json`).
- **MediaSession Playback & Deep Links:** `AudioPlaybackService` delivers background playback, `0.75x`–`2x` speed control, `±10 s` seeking, timestamp bookmarks, and `maxapp://note/{id}?start={ms}&end={ms}` bounded clip links.
- **Scoped Share Exports:** Per-note exports via `FileProvider` in `.aac` audio, `.txt` transcript, `.md` summary, and rendered `.pdf` summary formats.

### 3. AI Assistant
`[ RUNTIME: ONLINE · FIREBASE AI LOGIC ]` · `[ STREAMING ]`
- **Multi-Model Chat (`ChatTab`):** Persistent conversation threads isolated by personality profile with streaming responses across `Carbon` (`gemini-4-carbon`), `Neon` (`gemini-4-neon`), `Helium` (`gemini-helium`), and `Flash-Lite` (`gemini-3.5-flash-lite`) with transient failover.
- **Seven Assistant Modes:** `MAX Coach`, `Explain`, `Teach Me` (Socratic), `Test Me` (active recall), `Explain Error`, `Strategist`, and `Quick Helper`.
- **Grounded & Contextual:** Optional live Google Search grounding via `gemini-helium` with clickable citation chips, Vault note attachment, isolated profile memory injection, TTS read-aloud, pin-to-memory, and save-to-Vault actions.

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
- **Deterministic Alarm Pipeline:** Routes alarms through `AlarmScheduler` and `alarm_records` (`setAlarmClock` when exact alarms are permitted, `setAndAllowWhileIdle` fallback), survives reboots/time changes/updates via `BootRecoveryReceiver`, and launches the full-screen `AlarmActivity` with **Hear the idea** playback, dismiss challenges (`TAP`, `MATH`, `CONFIRM_PHRASE`), 10-minute snooze, custom alert audio, and Android TTS readout (`SOUND`, `SPEAK`, `SOUND_AND_SPEAK`).

### 9. Local Calendar
`[ RUNTIME: LOCAL-ONLY ]` · `[ NO EXTERNAL CALENDAR SYNC ]`
- **On-Device Monthly Schedule (`CalendarScreen`):** Monday-first calendar aggregating Tasks, Study revisions, Client follow-ups, and logged Focus sessions with category filtering and Quick-Add creation.
- **Explicit Boundary:** Calendar records reside strictly in Room SQLite; Google Calendar OAuth synchronization is **not implemented**.

### 10. Focus and Pomodoro
`[ RUNTIME: OFFLINE ]` · `[ SERVICE: FocusTimerService ]`
- **Wall-Clock Pomodoro Engine:** `specialUse` foreground service (`pomodoro_focus_timer`) with lock-screen notification controls (`Pause`/`Resume`, `Skip`, `Stop`), `15/25/45/60m` presets, short/long break rotation every 4 cycles, optional task/study auto-completion, 7-day `Canvas` progress chart, daily focus target, and opt-in WorkManager Morning Briefing and Evening Shutdown alerts (`DailyBriefingWorker`).

### 11. Security and Privacy
`[ RUNTIME: OFFLINE ]` · `[ CRYPTO: KEYSTORE AES-256-GCM ]`
- **App Lock:** Optional `BiometricPrompt` gate (`BIOMETRIC_STRONG` / `DEVICE_CREDENTIAL`) via `MaxAppLock` and `AppLockOverlay`, locking automatically on background exit.
- **Selective At-Rest Encryption:** Sensitive categories (`FINANCIAL`, `CUSTOMER_CLIENT`, `COMPANY_DETAIL`, `EXAM_SCHEDULE`, `CREDENTIALS_NOTE`) and user-protected `profile_memories` entries are encrypted via Android Keystore **AES-256-GCM** (`MemoryCryptoHelper`).
- **Backup & Export Guardrails:** Zero-permission Storage Access Framework JSON backup/restore (`BackupRepository` across 18 Room tables + non-sensitive prefs), `android:allowBackup="false"`, `.nomedia` recording folder, and `FileProvider` scoped strictly to `recordings/` and `exports/`.

### 12. Personalization and Settings
`[ RUNTIME: OFFLINE ]` · `[ THEMES: 10 PALETTES · 3 MODES ]`
- **Adaptive Matte Carbon Visual System:** `Dark`, `Light`, and `System` modes with 10 WCAG AA-verified color palettes (`Carbon Vermilion` default), live theme preview (`AppearanceScreen`), and optional per-personality accent switching.
- **Multilingual AI & TTS:** UI copy stays in English while Gemini replies and TTS alerts support `English`, `Telugu`, `Hindi`, and `Tamil` (`ReplyLanguage`), paired with configurable speech rate and alert audio.
- **Alarm Diagnostics & Transparency:** Real-time `AlarmHealthMonitor`, 5-second test alarm, OEM battery setup guidance (`DeviceManufacturerHelper`), monthly AI quota gauge, and local audio storage readout.

---

## How MAX Works

`[ 03  EXECUTION FLOW ]` · `[ OFFLINE vs. ONLINE BOUNDARY ]`

```mermaid
flowchart TD
    IN["Voice / Text Input<br/>(Quick Capture, Chat, Live Voice, Research)"] --> UI["MAX UI Layer<br/>(Jetpack Compose + Material 3)"]
    UI --> LOCAL["Local Processing & Services<br/>(AdtsAacRecorder, AudioPlaybackService,<br/>AlarmScheduler, FocusTimerService)"]
    UI --> AI_GATE{"User AI Opt-In +<br/>Network + Firebase?"}

    AI_GATE -- "Offline / Audio-Only" --> DB["Local Persistence<br/>(Room v7 SQLite + FTS4 +<br/>DataStore + App-Private .aac)"]
    LOCAL --> DB

    AI_GATE -- "Online + Attested" --> CLOUD["Firebase AI Logic + App Check<br/>(Gemini Models + Google Search Grounding)"]
    CLOUD --> VAL["Validation & Human Review<br/>(AiResponseValidator -> PENDING Suggestions,<br/>User-Approved Client/Memory Writes)"]
    VAL --> DB

    DB --> SURFACES["Idea Vault / Actions /<br/>Local Calendar / Memory Manager"]
    SURFACES --> FEEDBACK["User Feedback<br/>(Full-Screen Alarms, Notifications,<br/>TTS Readout, Share Sheet Exports)"]

    style IN fill:#111110,stroke:#9E9B95,color:#F2EFEA
    style UI fill:#111110,stroke:#9E9B95,color:#F2EFEA
    style LOCAL fill:#111110,stroke:#9E9B95,color:#F2EFEA
    style FEEDBACK fill:#111110,stroke:#9E9B95,color:#F2EFEA
    style AI_GATE fill:#1C1C19,stroke:#E55A2B,color:#F2EFEA
    style CLOUD fill:#1C1C19,stroke:#E55A2B,color:#F2EFEA
    style VAL fill:#1C1C19,stroke:#E55A2B,color:#F2EFEA
    style DB fill:#111110,stroke:#A4B8AF,color:#F2EFEA
    style SURFACES fill:#111110,stroke:#A4B8AF,color:#F2EFEA
```

- **Offline Boundary:** Audio recording, `.aac` file management, MediaSession playback, Vault FTS4 search, Action Engine, exact alarms, local Calendar, Focus timer, Biometric App Lock, and JSON backup/restore execute **100% locally** with zero network calls.
- **Online Boundary:** Network requests occur only inside user-opted AI flows—WorkManager note transcription/structuring (`MaxAiProcessingWorker`), Chat, Deep Research, Live Voice, Ask MAX synthesis, Study Coach, Briefings, and Client/Discovery extraction—via Firebase AI Logic and Firebase App Check.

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
| **Media & Speech** | `AudioRecord`, `MediaCodec` (AAC-LC ADTS), `MediaPlayer`, `TextToSpeech` | `16 kHz` mono `32 kbps` capture, speed playback, TTS alerts |
| **AI & Attestation** | Firebase BOM `35.1.0` (`firebase-ai`, `firebase-appcheck-recaptcha`, `debug`) | Gemini JSON structuring, Search grounding, Live Voice, App Check |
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
│   ├── notifications/               # MaxNotificationChannels, MaxNotificationHelper, MaxAlertTtsPlayer
│   └── security/                    # MaxAppLock, MemoryCryptoHelper (Android Keystore AES-256-GCM)
├── data/repository/                 # Action, AiGateway, Backup, Export, Focus, MaxAssistant, MaxIntelligence, Note
├── domain/                          # MaxModels, PersonalityRegistry, AiResponseValidator
├── features/                        # actions, alarm, assistant, calendar, capture, focus, home, memory, note_details, onboarding, settings, vault
├── services/                        # MaxAiProcessingWorker, AlarmScheduler/Receivers, AudioPlaybackService, DailyBriefingWorker, FocusTimerService, RecordingForegroundService/Tile/Widget
└── ui/theme/                        # Color, MaxPalettes (10 palettes), Theme, Type (Inter Tight + JetBrains Mono)
```

### Runtime Layer Breakdown
- **Presentation (`features/`, `core/design/`, `core/navigation/`):** Compose screens observing `StateFlow` with `collectAsStateWithLifecycle()`. Switches automatically between bottom `MaxNavigationBar` (`< 600 dp`) and side `MaxNavigationRail` (`>= 600 dp`).
- **ViewModels (`AssistantViewModel`, `MaxHubViewModel`, `MemoryManagementViewModel`):** Coordinate streaming chat, Live Voice turns, multi-step Deep Research, profile switching, and Intelligence Hub actions.
- **Domain (`domain/`):** Immutable UI projections, `PersonalityRegistry` isolation contracts, and `AiResponseValidator` (strict `org.json` parsing clamping timestamps to `[0, durationMs]` and keeping extracted actions `PENDING`).
- **Repository & Memory (`data/repository/`, `core/memory/`):** Orchestrate Room DAOs, SAF JSON backup/restore, PDF/MD/TXT/AAC exports, and per-profile memory storage/ranking.
- **Persistence (`core/database/`, `core/datastore/`):** Room v7 (`max_app_v1.db`) with FTS4 tables (`notes_fts`, `profile_memories_fts`) and Preferences DataStore (`max_preferences`).
- **Background Execution (`services/`):** `RecordingForegroundService`, `AudioPlaybackService`, `FocusTimerService`, `MaxAiProcessingWorker`, `DailyBriefingWorker`, `AlarmScheduler`, `AlarmReceiver`, `AlarmActionReceiver`, and `BootRecoveryReceiver`.

---

## Installation and Build Instructions

`[ 06  DEPLOY & BUILD ]` · `[ RELEASE APK + SOURCE COMPILE ]`

### A. Install the Published APK

1. Download **`app-release.apk`** from the [MAX V1.3 GitHub Release](https://github.com/ANONYMOUSworld112/MAX-App-vintage/releases/download/apk/app-release.apk).
2. *(Optional integrity check)* Verify the SHA-256 checksum matches `2467e91113f60640faff315189c098fbc53401b33bc496680fe90d759b5ad135`.
3. Open `app-release.apk` on your Android device (Android 7.0 / API 24 or higher; runtime checks primarily target Android 10–16+).
4. On Android 8.0+, enable **Allow from this source** for your browser or file manager under *Install unknown apps*.
5. Complete installation and open **MAX**.
6. Walk through onboarding (select a palette, toggle optional AI summaries, and grant Microphone, Notification, or Exact Alarm permissions—all editable later in **Settings**).

> [!WARNING]
> **Signing & Upgrade Constraint:** `app-release.apk` is signed with `CN=MAX App, O=MAX, C=US` (`SHA-256: 56eb3df4879874aca592b18dd4bd8470d088134531f986d70e7ca24cd8079654`). Android blocks upgrading over a locally compiled debug build (`debug.keystore`) or a different release keystore unless the existing installation is uninstalled first.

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

`[ 07  AI GATEWAY ]` · `[ FIREBASE AI LOGIC + ISOLATED MEMORY ]`

### Fresh Clone Build vs. Live AI Execution
- **Compiling Without `google-services.json`:** `app/google-services.json` is intentionally not tracked. Because [`app/build.gradle.kts`](app/build.gradle.kts) configures `MissingGoogleServicesStrategy.WARN` and [`gradle.properties`](gradle.properties) enables `googleServices.missing.passthrough=true`, both `:app:assembleDebug` and `:app:testDebugUnitTest` compile cleanly on a fresh clone.
- **Live Cloud AI Scope:** Without a provisioned `app/google-services.json`, local features remain functional while cloud Gemini transcription, Chat, Live Voice, Deep Research, Ask MAX synthesis, Study Coach, Briefings, and Client Extraction cannot reach Firebase AI Logic.

### Wiring Your Own Firebase Project
1. Register Android application ID `com.aistudio.maxapp.vqkrmx` (or modify `applicationId` in [`app/build.gradle.kts`](app/build.gradle.kts)) in the Firebase Console.
2. Enable **Firebase AI Logic** (Gemini Developer API / Vertex AI in Firebase) and **Firebase App Check**.
3. Place the downloaded configuration at `app/google-services.json` (never commit private credentials).
4. **App Check Setup ([`AppCheckInit.kt`](app/src/main/java/com/example/core/common/AppCheckInit.kt)):**
   - **Debug builds:** Installs `DebugAppCheckProviderFactory` and reads an optional `FIREBASE_APPCHECK_DEBUG_TOKEN` Intent extra synchronously before initialization.
   - **Release builds:** Installs `RecaptchaAppCheckProviderFactory` using `R.string.recaptcha_site_key` in [`app/src/main/res/values/firebase_applet_config.xml`](app/src/main/res/values/firebase_applet_config.xml); replace that site key when deploying with your own Firebase/reCAPTCHA project.
5. **No Embedded Gemini Keys:** Per [`.env.example`](.env.example), MAX does not consume or store a client-side `GEMINI_API_KEY`.

### Wired Gemini Models & Quota Enforcement

| Workflow | Primary Model | Fallback / Secondary Model | Source |
|---|---|---|---|
| Voice transcription & JSON structuring | `gemini-4-hydrogen` (`ThinkingLevel.LOW`, 25s) | `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`, 35s) | [`AiGatewayRepository.kt`](app/src/main/java/com/example/data/repository/AiGatewayRepository.kt) |
| Assistant Chat (selectable models) | `gemini-4-carbon`, `gemini-4-neon`, `gemini-helium`, `gemini-3.5-flash-lite` | `gemini-3.5-flash-lite` on transient errors | [`MaxAssistantRepository.kt`](app/src/main/java/com/example/data/repository/MaxAssistantRepository.kt) |
| Search-grounded Chat | `gemini-helium` + `Tool.googleSearch()` | `gemini-3.5-flash-lite` | [`MaxAssistantRepository.kt`](app/src/main/java/com/example/data/repository/MaxAssistantRepository.kt) |
| Deep Web Research | `gemini-helium` (plan + search), `gemini-4-carbon` (report) | `gemini-helium` → `gemini-3.5-flash-lite` | [`MaxAssistantRepository.kt`](app/src/main/java/com/example/data/repository/MaxAssistantRepository.kt) |
| Live Voice *(Preview API)* | `gemini-4-live` (`Aoede` voice) | `gemini-helium` / `gemini-3.5-flash-lite` (post-call summary) | [`MaxAssistantRepository.kt`](app/src/main/java/com/example/data/repository/MaxAssistantRepository.kt) |
| Intelligence Hub (Ask MAX, Study, Founder, Briefings) | `gemini-4-hydrogen` (`ThinkingLevel.LOW`) | `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) | [`MaxIntelligenceRepository.kt`](app/src/main/java/com/example/data/repository/MaxIntelligenceRepository.kt) |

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
| `INTERNET` & `ACCESS_NETWORK_STATE` | Normal | WorkManager connectivity checks & Firebase AI Logic requests | Offline Vault, Actions, Calendar, and Focus remain usable |
| `VIBRATE`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK` | Normal | Haptic cues, alarm vibration, reboot/timezone alarm recovery | N/A |
| `USE_BIOMETRIC` *(merged from `androidx.biometric`)* | Normal | Optional Biometric / device PIN lock (`MaxAppLock`) | Disabled when device lacks enrolled credentials |

MAX does **not** request `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_*`, `ACCESS_FINE_LOCATION`, or `BIND_ACCESSIBILITY_SERVICE`.

---

## Privacy and Security

`[ 09  SECURITY POSTURE ]` · `[ KEYSTORE AES-256-GCM + APP SANDBOX ]`

- **Private Recording Directory:** Recorded `.aac` clips live inside `context.filesDir/recordings/` using UUID filenames and a `.nomedia` sentinel so gallery/media scanners ignore them.
- **Selective At-Rest Memory Encryption:** `MemoryCryptoHelper` encrypts `title` and `content` using Android Keystore **AES-256-GCM** (`ENC_V1:` envelope, `256`-bit key) for sensitive categories (`FINANCIAL`, `CUSTOMER_CLIENT`, `COMPANY_DETAIL`, `EXAM_SCHEDULE`, `CREDENTIALS_NOTE`) and user-protected `profile_memories` entries (stripping plaintext `keywords_csv` from FTS). Standard Room tables (`notes`, `action_items`, `chat_messages`, etc.) and user-initiated JSON exports (`BackupRepository`) are **not** encrypted by MAX and depend on Android's sandbox / user storage handling. *(Non-Keystore JVM/Robolectric test hosts use a reversible `LOCAL_V1:` test envelope.)*
- **Backup & Share Isolation:** `android:allowBackup="false"` blocks silent cloud Auto Backup. Share Sheet exports (`ExportRepository`) run via `FileProvider` restricted strictly to `recordings/` and `exports/` paths ([`file_paths.xml`](app/src/main/res/xml/file_paths.xml)).
- **App Lock:** Optional `BiometricPrompt` lock (`BIOMETRIC_STRONG` / `DEVICE_CREDENTIAL` on API 30+; `BIOMETRIC_WEAK` / `DEVICE_CREDENTIAL` on API 24–29) re-locks MAX on background exit.
- **AI Safety & Attestation:** Cloud traffic routes through Firebase AI Logic + App Check; `AiResponseValidator` validates JSON schemas and enforces Invariant I4 (AI-extracted actions stay `PENDING` until user confirmation, and client briefs require explicit save approval).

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

### Pending Instrumentation & Hardware Matrix
- **Instrumentation Stub:** [`ExampleInstrumentedTest.kt`](app/src/androidTest/java/com/example/ExampleInstrumentedTest.kt) (`useAppContext`) requires a physical Android device or emulator (`connectedDebugAndroidTest`).
- **Pending Physical-Device Benchmarks (Not Yet Executed):**
  - Cold/warm `QuickCaptureActivity` launch timing (`<= 1.5s` / `<= 800ms` budget).
  - 4-device AAC-LC ADTS recording survival after forced process termination and call/Bluetooth handoffs.
  - 5,000-note FTS4 query benchmark (`< 150 ms` target).
  - Overnight Doze, reboot, and timezone-shift alarm soak tests.
  - Hardware Android Keystore `ENC_V1:` cryptographic verification, live Firebase App Check + Gemini end-to-end attestation, multi-language TTS playback, TalkBack navigation, and R8 release + Baseline Profile profiling.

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
> Several architecture and design documents below capture earlier `v1.0`–`v1.1` milestones (for example, `DATABASE_SCHEMA.md` covers Room v1 prior to v7 tables, `DESIGN_SYSTEM.md` describes the earlier charcoal palette, `SECURITY.md` mentions a since-removed 18+ age gate, and `KNOWN_ISSUES.md` lists Live Voice and Deep Research as deferred prior to implementation). Where documents diverge, the Kotlin sources and Gradle configuration are authoritative.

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
- **Physical Benchmarks Pending:** Capture cold-start latency, 4-device ADTS codec recovery, 5,000-note FTS4 timing, overnight Doze alarm soak tests, and TalkBack audits await hardware execution.
- **No `:benchmark` / R8 Baseline Profile Module:** Automated Macrobenchmark profiling is not added yet, and release R8 shrinking (`isMinifyEnabled = false`) is currently disabled in [`app/build.gradle.kts`](app/build.gradle.kts).
- **Orphaned Recording Recovery Scope:** `NoteRepository.recoverOrphanedAudioFiles()` is not auto-triggered at launch and currently scans pending AI note paths rather than all persisted notes.
- **Audio Excluded from JSON Backups:** `BackupRepository` serializes all 18 user Room tables and non-sensitive preferences to JSON; `.aac` audio clips remain in app-private storage (shareable individually per note).
- **Local-Only Scope:** Google Calendar OAuth sync, cross-device cloud sync, Play Billing, and non-English UI localization are **not implemented**.
- **Firebase Config Dependency:** Live cloud Gemini features require supplying `app/google-services.json` from a configured Firebase project (omitted from fresh clones and from the published `MAX V1.3` APK bundle).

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
