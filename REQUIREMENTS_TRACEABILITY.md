# Requirements Traceability

| ID | Requirement | Status | Implementation Notes |
|---|---|---|---|
| C1 | 6 launch routes | Implemented | Assistant intent, QS Tile, Home/Lock Widget, optional Persistent Notification, App Shortcut, OEM setup wizard |
| C2 | Fast start | Implemented (unmeasured on hardware) | `QuickCaptureActivity` launches directly into foreground service; physical p95 benchmark pending |
| C3 | Microphone foreground service | Implemented | `RecordingForegroundService` with `foregroundServiceType="microphone"` and persistent Stop/Pause notification |
| C4 | AAC-LC ADTS 16 kHz mono 32 kbps CBR | Implemented | `AdtsAacRecorder` using `AudioRecord` + `MediaCodec` with 7-byte ADTS headers; 4-device spike pending |
| C5 | Controls (stop/pause/resume/discard+5s undo/bookmark/waveform) | Implemented | `QuickCaptureActivity` + `RecordingForegroundService` |
| C6 | Limits (1.5s min, 20m free cap, 90% warn) | Implemented | Enforced in `RecordingForegroundService` |
| C7 | Interruptions & recovery | Partially implemented | Handles audio focus loss, <100 MB storage floor, orphan `.aac` recovery scanner; physical call/headset test pending |
| C8 | Immediate save | Implemented | Writes Room record & UUID `.aac` immediately without waiting for AI |
| C9 | No waiting heads-up | Implemented | `MaxNotificationHelper.showSavedHeadsUp()` with Open & Add Reminder actions |
| C10 | Offline recording/playback | Implemented | Fully local; WorkManager queues AI for when connected |
| C11 | Visible recording | Implemented | Persistent notification + system mic indicator |
| V1 | List (pinned first, day-grouped, stable keys) | Implemented | `VaultScreen` LazyColumn with stable keys and `contentType` |
| V2 | Player (`±10s`, `0.75x–2x`, MediaSession) | Implemented | `AudioPlaybackService` + `NoteDetailScreen` sticky player |
| V3 | Summary structure (TL;DR, ≤7 key points, ≤3 tags) | Implemented | Schema + `AiResponseValidator` + `NoteDetailScreen` |
| V4 | Transcript overlay preserving original ASR | Implemented | Long-press edit writes `edited_transcript_json`; `original_asr_json` immutable |
| V5 | Deep link `maxapp://note/{id}?start={ms}&end={ms}` | Implemented | Manifest intent-filter + `MainActivity.parseIntent()` + bounded clip playback |
| V6 | FTS search + filters | Implemented (hardware timing pending) | Room `@Fts4` (`notes_fts`) + debounced query + pinned/linked/tag chips; 5,000-note physical benchmark pending |
| V7 | Organize (tags, pin, archive, 30-day trash) | Implemented | Supported in `VaultScreen` & `NoteRepository.purgeExpiredTrash()` |
| V8 | States (Processing/Needs network/Failed/Audio-only/Ready) | Implemented | `StatusPill` + playable audio in every state |
| V9 | Export (audio, TXT, MD, PDF via Share Sheet) | Implemented | `ExportRepository` using `FileProvider` |
| V10 | Safe delete | Implemented | Confirmation dialog; `markSourceNoteDeleted()` preserves linked reminders |
| V11 | Edit & regenerate (quota warning) | Implemented | Summary edit dialog + Regenerate quota confirmation dialog |
| V12 | Suggestions inbox (Accept/Dismiss) | Implemented | `ai_suggestions` table + Note Detail tab |
| I1–I6 | Core system invariants | Implemented | Verified in `MaxInvariantsRobolectricTest` and architecture review |
