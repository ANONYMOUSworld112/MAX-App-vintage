# Architecture

MAX-App uses a single-module, feature-oriented MVVM architecture with unidirectional data flow (UDF) and lazy constructor injection (`MaxAppContainer`).

## Layers
- **UI Layer (`features/`, `core/design/`, `core/navigation/`):** Jetpack Compose Material 3 screens consuming `StateFlow` via `collectAsStateWithLifecycle()`. Adaptive layout switches between bottom `NavigationBar` (compact) and `NavigationRail` (≥600 dp).
- **Domain Layer (`domain/models/`, `domain/validation/`):** `@Immutable` data models and `AiResponseValidator` (strict JSON validation, timestamp clamping, ISO date parsing).
- **Data Layer (`data/repository/`, `core/database/`, `core/datastore/`, `core/audio/`):** Room database with FTS4 search, Preferences DataStore, UUID `.aac` internal storage manager, and Share Sheet `ExportRepository`.
- **System Services (`services/`):**
  - `RecordingForegroundService` (type `microphone`) running `AdtsAacRecorder` (`AudioRecord` + `MediaCodec` AAC-LC ADTS 16 kHz mono 32 kbps CBR).
  - `AudioPlaybackService` (type `mediaPlayback`) with `MediaSession`, speeds `0.75x–2x`, and bounded clip playback.
  - `AlarmScheduler` (single centralized AlarmManager source of truth), `AlarmReceiver`, `AlarmActionReceiver`, `BootRecoveryReceiver`.
  - `MaxAiProcessingWorker` (WorkManager `CoroutineWorker` for persistent offline-queued Gemini processing).
  - `MaxQuickCaptureTileService` & `MaxCaptureWidgetProvider` (launch routes).

## Core Invariants Enforced
1. **I1:** Original audio file path and `original_asr_json` are never overwritten by edits.
2. **I2:** Completing, snoozing, or deleting an `action_items` record never changes or deletes its source note.
3. **I3:** Deleting a note calls `actionDao.markSourceNoteDeleted()` before deletion so linked reminders keep working and display `"Original deleted"`.
4. **I4:** AI results write exclusively to `ai_suggestions` (`status = PENDING`); users must explicitly Accept or Dismiss.
5. **I5:** Recording starts only via explicit user gesture or configured shortcut inside `QuickCaptureActivity`.
6. **I6:** All alarm scheduling, snoozing, cancellation, completion, and reboot recovery pass through `AlarmScheduler` and the `alarm_records` table.
