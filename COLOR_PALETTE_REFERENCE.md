# Color Palette Reference — MAX-App

All 10 palettes share the exact same dark charcoal base surfaces (`#080A0D`–`#29313C`) and independent semantic status colors. **Obsidian Blue** is the default palette.

| Palette ID | Display Name | Descriptor | Dark Primary | Dark Secondary | Dark Tertiary | Light Primary |
|---|---|---|---|---|---|---|
| `obsidian_blue` | Obsidian Blue | Focused, calm, default | `#78AFFF` | `#A9B8D0` | `#5CD6E8` | `#1D56B8` |
| `graphite_violet` | Graphite Violet | Creative & refined | `#B69CFF` | `#D4B9FF` | `#84A7FF` | `#5C3AC7` |
| `carbon_emerald` | Carbon Emerald | Balanced & crisp | `#55D6A3` | `#A1E5C8` | `#42C6B8` | `#0F7652` |
| `midnight_cyan` | Midnight Cyan | Cool & analytical | `#51D7E8` | `#83B8FF` | `#B3E9E9` | `#0C6F80` |
| `onyx_amber` | Onyx Amber | Warm & intentional | `#FFBE61` | `#F1D18A` | `#EA966A` | `#9A5A06` |
| `charcoal_rose` | Charcoal Rose | Expressive & poised | `#FF91B2` | `#E5A9C0` | `#B3A2FF` | `#B0285A` |
| `gunmetal_teal` | Gunmetal Teal | Steady & composed | `#5AD6C5` | `#A7DDD3` | `#6FBAE8` | `#0D7366` |
| `carbon_orange` | Carbon Orange | Energetic & bold | `#FF9A62` | `#FFC08C` | `#D98B70` | `#B24313` |
| `slate_indigo` | Slate Indigo | Modern & executive | `#A4ADFF` | `#C7BEFF` | `#7CCBFF` | `#3F4BC4` |
| `platinum_mono` | Platinum Mono | Minimalist monochrome | `#E0E6EF` | `#B9C4D3` | `#8FA2B8` | `#243040` |

## Contrast Guarantees
- Dark mode uses `#080A0D` for `onPrimary`, `onSecondary`, and `onTertiary`.
- Light mode uses `#FFFFFF` for `onPrimary`, `onSecondary`, and `onTertiary`.
- `ThemeSystemTest` asserts WCAG AA contrast (`>= 4.5:1`) for core text/surface, `onPrimary`/`primary`, `onPrimaryContainer`/`primaryContainer`, and `primary`/`background` pairs across all 10 palettes in both dark and light modes.
