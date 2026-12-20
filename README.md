# MAX-App v1.0

**Say it once. Hear it again exactly as you thought it. Get reminded until it is done.**

MAX-App is a native, offline-first Android voice productivity app built with Kotlin and Jetpack Compose for students, developers, freelancers, and early founders (18+).

## Core Concept: Two Tracks, One Link
- **Idea Vault (Track A):** Permanent memory. Native AAC-LC ADTS voice capture (`16 kHz`, mono, `32 kbps CBR`), immutable original audio in app-private UUID storage, timestamped editable transcript overlay (preserving raw ASR), structured Gemini summaries, tags, FTS4 full-text search, and Share Sheet export (audio, `.txt`, `.md`, `.pdf`).
- **Action Engine (Track B):** Independent time-pressure engine. Tasks, reminders, centralized `AlarmManager` scheduling, full-screen alarm screen with **Hear the idea** clip playback and dismiss-by-doing checks, in-app local Calendar, and Morning Briefing / Evening Shutdown daily rhythm.
- **Optional one-way link:** Reminders reference `sourceNoteId` + `[sourceStartMs, sourceEndMs]`. Deleting a note never breaks linked reminders — they show *"Original deleted"*.

## AI Gateway
Uses **Firebase AI Logic** (`Firebase.ai` with App Check attestation — no client-side API key) powered by `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic transient failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`). Runs inside WorkManager with network constraints, monthly free-tier quotas, and exponential backoff.

## Documentation Index
See `PROJECT_AUDIT.md`, `ARCHITECTURE.md`, `DATABASE_SCHEMA.md`, `REQUIREMENTS_TRACEABILITY.md`, `PERFORMANCE_BUDGET.md`, `PERFORMANCE_AUDIT.md`, `SECURITY.md`, `PERMISSIONS.md`, `AI_INTEGRATION.md`, `TESTING_STRATEGY.md`, `DEVICE_COMPATIBILITY.md`, `KNOWN_ISSUES.md`, `CHANGELOG.md`, `BUILD_AND_RELEASE.md`, and `DECISIONS.md`.
