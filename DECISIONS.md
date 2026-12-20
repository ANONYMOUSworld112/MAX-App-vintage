# Architecture Decision Records (ADRs)

## ADR-001: Two-Track Architecture (Idea Vault vs Action Engine)
- **Decision:** Separate permanent recordings/summaries from time-sensitive tasks/alarms, connected only by an optional non-cascading one-way link (`source_note_id`, `source_start_ms`, `source_end_ms`, `source_note_deleted`).
- **Rationale:** Finishing a task must never erase its origin (I2); deleting a note must never break an active alarm (I3).

## ADR-002: Local-First Room + DataStore for v1.0
- **Decision:** Use Room (`@Fts4` full-text index) and Preferences DataStore instead of cloud Firestore in v1.0.
- **Rationale:** Matches offline-first spec, avoids login friction, supports instant capture, and defers multi-device sync to v2.0.

## ADR-003: Firebase AI Logic over Client API Keys
- **Decision:** Route all Gemini calls through `Firebase.ai` with App Check (`gemini-4-hydrogen` primary → `gemini-3.5-flash-lite` fallback).
- **Rationale:** Zero client-side API keys, built-in attestation, transient processing, and split-timeout resilience.

## ADR-004: Native AudioRecord + MediaCodec ADTS Stream
- **Decision:** Encode AAC-LC (`16 kHz`, mono, `32 kbps CBR`) with 7-byte ADTS frame headers rather than MP4/M4A `MediaRecorder`.
- **Rationale:** ADTS streams remain playable up to the last flushed frame if the OS kills the process mid-recording, and CBR enables reliable millisecond seeking.

## ADR-005: Single Centralized AlarmScheduler
- **Decision:** Route every alarm schedule/snooze/cancel/reboot recovery through `AlarmScheduler` backed by `alarm_records`.
- **Rationale:** Prevents duplicate/ghost alarms and guarantees honest exact-alarm permission reporting.

## ADR-006: Zero Extra Media/Serialization Dependencies
- **Decision:** Use built-in `MediaPlayer` + `android.media.session.MediaSession` and `org.json` validator instead of ExoPlayer/Moshi/Retrofit.
- **Rationale:** Keeps APK lean and build reliable for v1.0 while meeting every playback and JSON validation requirement.
