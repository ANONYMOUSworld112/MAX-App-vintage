# UI/UX Audit — MAX-App

## Baseline Strengths
- Native Kotlin + Jetpack Compose with Material 3 foundations.
- Five clear top-level destinations (`Home`, `Vault`, `AI`, `Actions`, `Calendar`) matching Android navigation guidance, with adaptive `NavigationRail` on expanded screens (`>= 600.dp`).
- Persistent Quick Voice Capture FAB and locally bundled `Plus Jakarta Sans` + `JetBrains Mono` typography.
- Isolated `WaveformCanvas` drawing and `LazyColumn` stable keys.

## Gaps Identified
1. **Fixed palette:** `Color.kt` locked the app to a single slate + electric cobalt theme with no palette selection or live preview.
2. **Default mode:** New installs defaulted to `ThemeMode.SYSTEM` rather than the dark-first charcoal identity.
3. **Redundant Home cards:** `Daily Chief of Staff` and `Morning briefing` duplicated daily summary content and actions.
4. **Settings organization:** Settings cards appeared sequentially without cohesive group headers or an Appearance & Themes palette picker.
5. **Minor polish inconsistencies:** `CalendarScreen` displayed a stale `"LOCAL v1.0"` badge; `NoteDetailScreen` `TopAppBar` lacked explicit dark background matching; `ChatTab` composer lacked a hairline top divider and explicit `imePadding()`.
6. **Raw navigation & inputs:** `MaxAppRoot` used unstyled Material `NavigationBar`/`NavigationRail` directly; `VaultScreen` used raw `OutlinedTextField` instead of a reusable `MaxSearchField`.

## Resolutions Implemented
- Introduced a centralized 10-palette theme engine (`MaxPalettes.kt`, `Theme.kt`, `Color.kt`) over unified dark charcoal surfaces (`#080A0D`–`#29313C`) with independent semantic status colors.
- Added `AppearanceScreen` with `System` / `Light` / `Dark` selector, live interactive `MaxThemePreview`, 2-column 10-palette grid, `Reset to default`, `Cancel`, and `Apply`.
- Persisted `themePaletteId` in the existing `MaxPreferencesRepository` DataStore and switched unset `themeMode` defaults to `DARK` while preserving stored preferences.
- Expanded `MaxComponents.kt` and added `MaxDesignSystem.kt` (`MaxNavigationBar`, `MaxNavigationRail`, `MaxPrimaryButton`, `MaxSecondaryButton`, `MaxIconButton`, `MaxSearchField`, `MaxTextField`, `MaxStatusPill`, `MaxTag`, `MaxSectionHeader`, `MaxBottomSheet`, `MaxDialog`, `MaxEmptyState`, `MaxLoadingState`, `MaxErrorState`, `MaxPaletteCard`, `MaxThemePreview`).
- Consolidated `HomeScreen`, organized `SettingsScreen` into 10 labeled groups, added an optional palette swatch strip to `OnboardingScreen`, and resolved polish gaps on `VaultScreen`, `NoteDetailScreen`, `CalendarScreen`, and `ChatTab`.
