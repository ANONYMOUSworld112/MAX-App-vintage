# Testing Strategy

## Automated JVM & Robolectric Tests
- `AiResponseValidatorTest`: Verifies timestamp clamping, max 7 key points, max 3 tags, ISO date parsing, fallback titles, and blank input rejection.
- `MaxInvariantsRobolectricTest`: Uses in-memory Room database under Robolectric to verify:
  - Invariant **I1** (transcript overlay keeps `original_asr_json` untouched).
  - Invariant **I3** (deleting a note marks linked actions `source_note_deleted = true` without deleting them).
  - Room `@Fts4` prefix full-text search accuracy.
- Run locally via: `./gradlew :app:testDebugUnitTest`

## Pending Physical-Device & Integration Matrix
Because no emulator or ADB device exists in this cloud container, validate on real mid-range (4 GB RAM) Android 10–16 hardware:
1. Cold & warm `QuickCaptureActivity` start latency (target ≤1.5s cold / ≤800ms warm).
2. AAC-LC ADTS recording playability after forced process kill (`am force-stop`).
3. Incoming phone call pause & Bluetooth headset disconnect continuity.
4. 5,000-note FTS4 query benchmark (`< 150 ms`).
5. Overnight alarm soak test across Doze mode, reboot, and timezone change.
6. Release R8 build + Baseline Profile / Macrobenchmark frame-timing verification.
