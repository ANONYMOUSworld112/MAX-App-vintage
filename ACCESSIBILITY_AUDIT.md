# Accessibility Audit

## Implemented Controls
- **Contrast Verification (JVM-tested):** `ThemeSystemTest.allPalettes_meetWcagAaContrastForCorePairsInDarkAndLight` checks `>= 4.5:1` contrast across all 10 palettes in both dark and light modes for `onSurface`/`background`, `onSurfaceVariant`/`surface`, `onPrimary`/`primary`, `onPrimaryContainer`/`primaryContainer`, and `primary`/`background`.
- **Touch Targets (`>= 48.dp`):** `MaxPrimaryButton`, `MaxSecondaryButton` use `heightIn(min = 48.dp)`; `MaxIconButton` uses `size(48.dp)`; onboarding accent swatches wrap `30.dp` circles inside `48.dp` clickable boxes; `ChatTab` send button uses `size(48.dp)`.
- **Semantics & Labels:** Palette cards expose `Role.RadioButton` + `selected` semantics; nav items keep `alwaysShowLabel = true`; action icons include explicit `contentDescription`; `testTag` attributes cover primary actions, palette cards, mode toggles, Apply/Cancel/Reset, and Quick Actions.
- **Typography Scale:** Uses `sp` sizing with bundled `Plus Jakarta Sans` and `JetBrains Mono` (`labelSmall` raised to `11.5.sp` / `15.sp` line height).

## Device-Only Checks Pending
- TalkBack traversal announcements across all screens.
- Large system font scaling (`1.5x`–`2.0x`) visual wrapping checks on compact phones.
- Physical display glare and OLED low-brightness readability testing.
