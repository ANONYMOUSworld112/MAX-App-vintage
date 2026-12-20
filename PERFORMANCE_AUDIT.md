# Performance Audit

## Architectural Controls Applied
- **Startup:** `MaxApplication.onCreate()` creates notification channels and schedules background trash cleanup only. `MaxAppContainer` instantiates Room, DataStore, AudioStorage, AlarmScheduler, and Firebase AI models lazily.
- **Main Thread Protection:** All Room writes, audio encoding (`max-adts-recorder` thread), PDF/MD exports, and AI streaming run off the main thread (`Dispatchers.IO`).
- **Compose Rendering:** Domain models annotated `@Immutable`, `LazyColumn` uses explicit `key` and `contentType`, live amplitude waveform renders inside isolated `WaveformCanvas`, and search input is debounced (`150 ms`).
- **Lightweight Visuals:** Flat `1.dp` bordered M3 cards replace heavy shadows, blurs, and glassmorphism.
- **Theme Switching:** Dynamic `buildMaxColorScheme(palette, darkTheme)` uses immutable token objects (`MaxPaletteTokens`, `MaxSemanticColors`, `MaxSpacingTokens`), with zero extra dependencies or nested scroll containers (`AppearanceScreen` renders its 2-column palette grid via chunked rows inside a single `LazyColumn`).
- **APK Size Optimization:** Unused template dependencies (`retrofit`, `okhttp`, `moshi`, `logging-interceptor`) are commented out.

## Pending Measurements
No physical Android device or ADB emulator is available in the cloud build environment. Baseline Profiles, Macrobenchmark traces, Perfetto frame histograms, release R8 shrinking, and 4 GB RAM device capture timings must be run locally on hardware before claiming target pass.
