# Redesign Plan — MAX-App

## Design Direction
- **Dark-first minimalism:** Deep charcoal layered surfaces (`#080A0D` to `#29313C`) paired with restrained accent palettes and subtle `1.dp` hairline borders (`#252B32`).
- **Principles adopted:** Material 3 dynamic theming consistency, clear navigation hierarchy, clean workspace organization, compact linear status clarity, and dark surfaces with disciplined accent use—without cloning any external app.

## Execution Phases
1. **Audit:** Inspect theme files, component library, navigation shell, and core screens.
2. **Design System & Palette Engine:** Update `Color.kt`, create `MaxPalettes.kt` (10 palettes + `OBSIDIAN_BLUE` default), upgrade `Theme.kt` (`buildMaxColorScheme`, `MaxSpacingTokens`, semantic invariance), refine `Type.kt`, persist `themePaletteId` + dark-first default in `MaxPreferences.kt`, sync system bar style in `MainActivity.kt`.
3. **Reusable Components:** Expand `MaxComponents.kt` (preserving backward compatibility) and create `MaxDesignSystem.kt`.
4. **Appearance & Themes Screen:** Build `AppearanceScreen.kt` with mode switcher, live preview, 10-palette grid, `Reset to default`, `Cancel`, and `Apply`, wired via `ROUTE_APPEARANCE`.
5. **Screen Integration:** Update `MaxAppRoot.kt`, `HomeScreen.kt`, `SettingsScreen.kt`, `OnboardingScreen.kt`, `VaultScreen.kt`, `NoteDetailScreen.kt`, `CalendarScreen.kt`, and `ChatTab.kt`.
6. **Documentation & Verification:** Author design docs, update `PERFORMANCE_AUDIT.md` & `CHANGELOG.md`, add `ThemeSystemTest.kt`, run `compile_applet` and `./gradlew :app:testDebugUnitTest`.
