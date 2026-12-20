# Security

- **Zero Client-Side API Keys:** `.env.example` contains no `GEMINI_API_KEY`; all Gemini requests use Firebase AI Logic attested via Firebase App Check (`DebugAppCheckProviderFactory` in debug with synchronous `.commit()` of launch intent token; `RecaptchaAppCheckProviderFactory` in release).
- **App-Private Audio Storage:** Recordings are stored as UUID-named `.aac` files inside `context.filesDir/recordings/` protected by `.nomedia` — invisible to gallery and media scanners. `android:allowBackup="false"` prevents silent unencrypted cloud backups.
- **Least-Privilege Exports:** `FileProvider` exposes only `recordings/` and `exports/` cache subdirectories with `FLAG_GRANT_READ_URI_PERMISSION` upon explicit user Share Sheet action.
- **Input & AI Output Validation:** `AiResponseValidator` validates JSON structure, clamps timestamps within `[0, durationMs]`, caps key points (7) and tags (3), and treats all AI output strictly as unaccepted suggestions (Invariant I4).
- **Explicit Consent:** Mandatory 18+ age gate and opt-in AI processing toggle during onboarding and Settings.
- **No Accessibility Hacks:** Hardware button guidance uses official OEM settings instructions only.
