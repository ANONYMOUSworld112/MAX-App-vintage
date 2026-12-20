# Known Issues & Open Items

1. **Physical Hardware Benchmarks Pending:** Capture latency (C2), 5,000-note FTS timing (V6), 4-device ADTS codec verification (C4), and OEM overnight alarm soak tests have not yet been executed on real devices.
2. **Baseline Profile / Macrobenchmark Module:** Not yet added to the single-module Gradle build to avoid modifying tested AGP/template build structure. Add a dedicated `:benchmark` module when preparing Play release tracks.
3. **Morning Briefing / Evening Shutdown Push Scheduling:** Currently surfaced as live dynamic dashboard cards on `HomeScreen` with time-of-day switching; scheduled daily reminder notifications can be routed through `AlarmScheduler` in v1.0.x.
4. **In-Memory Orphan Check Scope:** `NoteRepository.recoverOrphanedAudioFiles()` currently checks pending AI note paths rather than all historical audio paths; expand to a lightweight `SELECT audio_path FROM notes` DAO query before enabling automatic startup orphan recovery.
5. **v1.0 Out-of-Scope (Intentional):** Google Play Billing, Google Calendar OAuth sync, multi-device cloud sync, live voice chat, deep research, and Hindi UI translation toggle are deferred per spec section 5.
