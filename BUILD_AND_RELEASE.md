# Build and Release Guide

## Build Requirements
- Native Android project managed with Gradle Kotlin DSL (`build.gradle.kts`, `gradle/libs.versions.toml`).
- Unique `applicationId`: `com.aistudio.maxapp.vqkrmx` (keeps template `namespace = "com.example"`).
- Firebase provisioned via `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` (no `GEMINI_API_KEY` required).

## Key Commands
- Compile / Assemble Debug: handled by AI Studio `compile_applet` or `./gradlew :app:assembleDebug`.
- Run JVM & Robolectric unit tests: `./gradlew :app:testDebugUnitTest`.

## Release Checklist
1. Verify `recaptcha_site_key` is populated in `firebase_applet_config.xml` for release App Check attestation.
2. Enable R8 minification in release builds only after verifying Firebase AI / Room ProGuard keep rules on hardware.
3. Add a `:benchmark` module for Baseline Profile generation before Play production rollout.
4. Complete Google Play declarations for `FOREGROUND_SERVICE_MICROPHONE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `SCHEDULE_EXACT_ALARM`, and `USE_FULL_SCREEN_INTENT`.
