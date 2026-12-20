# Theme Implementation

## Architecture
- `app/src/main/java/com/example/ui/theme/Color.kt` defines shared dark charcoal base surfaces, light neutral base surfaces, and palette-independent semantic colors.
- `app/src/main/java/com/example/ui/theme/MaxPalettes.kt` defines `MaxColorPalette` (10 enum entries with `dark` and `light` `MaxPaletteTokens`), `DEFAULT = OBSIDIAN_BLUE`, and safe fallback `fromId(id: String?)`.
- `app/src/main/java/com/example/ui/theme/Theme.kt` builds a Material 3 `ColorScheme` dynamically via `buildMaxColorScheme(palette, darkTheme)` and exposes `MaxTheme`, `LocalMaxSemanticColors`, `LocalMaxColorPalette`, `LocalMaxSpacing`, and `MaxThemeDefaults`.

## Persistence & Defaults
- Stored inside the existing `max_preferences` DataStore (`MaxPreferences.kt`)—no second DataStore created.
- Keys: `theme_mode` (unset fallback changed to `ThemeMode.DARK`; existing stored `SYSTEM`/`LIGHT`/`DARK` values preserved) and `theme_palette_id` (fallback `obsidian_blue`).
- `MainActivity.kt` resolves both `darkTheme` and `MaxColorPalette.fromId(prefs.themePaletteId)`, syncs transparent edge-to-edge `SystemBarStyle`, and passes them into `MaxTheme`.

## Draft Preview & Apply Flow
- `AppearanceScreen` holds `draftMode` and `draftPalette` in Compose state.
- `MaxThemePreview` wraps its preview card in a nested `MaxTheme(darkTheme = previewDark, palette = draftPalette)` so changes preview immediately without mutating persisted state until **Apply theme** is tapped.
- Tapping **Cancel** or pressing Back discards draft changes; **Reset to default** restores `DARK` + `OBSIDIAN_BLUE` in the draft state for review before applying.
