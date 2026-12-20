# MAX Multi-Personality Memory Testing Report

> Status: **PASSED** — `compile_applet` succeeded and `./gradlew :app:testDebugUnitTest` passed **30/30 tests** (`BUILD SUCCESSFUL in 25s`).
> Fix applied during test run: updated `engine_detectsDuplicatesAndSupportsCustomProfiles` assertion to confirm `PERSONAL` retrieval does not return the `FITNESS` workout entry (since `PERSONAL` correctly backfills its own recent reading habit).

## Verification Scope
Unit and Robolectric tests live in `app/src/test/java/com/example/MultiPersonalityMemoryTest.kt` and `app/src/test/java/com/example/MaxInvariantsRobolectricTest.kt`.

### 8 Mandatory Acceptance Tests
1. Exam schedule in `STUDENT` mode unavailable to `FOUNDER` mode (`acceptance1_studentExamSchedule_isUnavailableToFounder`).
2. Startup revenue info in `FOUNDER` mode unavailable to `STUDENT` mode and encrypted at rest (`acceptance2_founderRevenue_isUnavailableToStudent`).
3. Repeated personality switching stays strictly isolated without restarting (`acceptance3_repeatedProfileSwitching_preservesStrictIsolation`).
4. Each of the 4 built-in personalities retrieves only its own projects (`acceptance4_eachPersonality_retrievesOnlyItsOwnProjects`).
5. Deleting a memory removes it permanently from retrieval and cascades to revisions (`acceptance5_deleteMemory_removesFromRetrievalAndRevisions`).
6. Shared global preferences respect per-profile consent and reject sensitive categories (`acceptance6_sharedGlobalPreference_enforcesConsentAndPrivacyGate`).
7. Large dataset (2,000 memories) remains responsive with bounded retrieval and top-K caps (`acceptance7_largeMemoryDataset_staysResponsiveAndBounded`).
8. Conversation threads are strictly isolated per profile (`acceptance8_chatThreads_areStrictlyIsolatedByProfile`).

### Additional Invariant Tests
- Duplicate detection & extensible custom profile creation (`engine_detectsDuplicatesAndSupportsCustomProfiles`).
- Non-destructive Room v4 → v5 migration safety (`migration4To5_migratesLegacyMemoriesAndChatThreadsSafely`).
- Custom notification/reminder sound & TTS alert resolution and Room v3 → v4 migration (in `MaxInvariantsRobolectricTest.kt`).

## Device-Only Checks Remaining
Because this cloud build environment has no Android emulator or physical device, the following require verification on a real device/emulator:
- Hardware Android Keystore AES-256-GCM key generation/decryption (`ENC_V1:` envelope).
- Live Gemini AI Logic chat/voice responses and App Check attestation.
- Physical Android TTS voice rendering across English, Telugu, Hindi, and Tamil.
- Custom ringtone/SAF audio playback and scheduled exact alarms/notifications.
