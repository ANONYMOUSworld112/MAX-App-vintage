# MAX Design System

## Surfaces (Dark-First Charcoal Base)
| Token | Role | Hex |
|---|---|---|
| `MaxDarkBackground` | App background | `#080A0D` |
| `MaxDarkSurface` | Primary surface / nav bar / rail | `#0E1116` |
| `MaxDarkSurfaceContainerLow` | Standard card container | `#12161C` |
| `MaxDarkSurfaceContainer` | Inputs, metrics, dialogs | `#171C23` |
| `MaxDarkSurfaceContainerHigh` | Elevated controls & chips | `#1F2630` |
| `MaxDarkSurfaceContainerHighest` | Highest surface tone | `#29313C` |
| `MaxDarkOutline` | Interactive borders | `#323B47` |
| `MaxDarkOutlineVariant` | Hairline dividers & card borders | `#252B32` |
| `MaxDarkTextPrimary` | Primary text | `#F3F6FA` |
| `MaxDarkTextSecondary` | Secondary text | `#AAB4C0` |
| `MaxDarkTextDisabled` | Disabled text | `#697481` |

## Semantic Colors (Palette-Independent)
- **Dark:** Success `#4ADE80` / `#0F2D1D`, Warning `#FBBF24` / `#33240B`, Error `#F87171` / `#3A1517`, Recording `#FF6B6B`.
- **Light:** Success `#15803D` / `#DCFCE7`, Warning `#B45309` / `#FEF3C7`, Error `#C62828` / `#FEE2E2`, Recording `#C62828`.

## Typography
- **Display, headings, body, UI labels:** `Plus Jakarta Sans` (bundled locally in `res/font/`).
- **Tabular metadata, clocks, timers, mono badges:** `JetBrains Mono` (`MaxMonoLabel`, `MaxMonoClock`, `MaxMonoTimer`).

## Spacing & Shape
- Spacing tokens via `MaxThemeDefaults.spacing`: `4`, `8`, `12`, `16`, `20`, `24`, `32.dp` (screen edge `16.dp`, card padding `16.dp`).
- Shapes: `extraSmall 6.dp`, `small 10.dp`, `medium 14.dp`, `large 18.dp`, `extraLarge 24.dp`.

## Components (`core/design/`)
- `MaxComponents.kt`: `MaxCard`, `MaxPrimaryButton`, `MaxSecondaryButton`, `MaxIconButton`, `MaxSearchField`, `MaxTextField`, `MaxStatusPill` (`StatusPill` alias), `MaxTag` (`TagPill` alias), `MaxSectionHeader` (`SectionHeader` alias), `WaveformCanvas`, `MaxEmptyState` (`EmptyStateView` alias), `MaxLoadingState`, `MaxErrorState`, `AlarmHealthBanner`.
- `MaxDesignSystem.kt`: `MaxNavigationBar`, `MaxNavigationRail`, `MaxBottomSheet`, `MaxDialog`, `MaxPaletteCard`, `MaxThemePreview`.
