# Navigation Design

## Primary Destinations (Preserved)
| Route | Label | Purpose |
|---|---|---|
| `ROUTE_HOME` (`home`) | Home | Dashboard: overview, quick actions, AI briefing, recent work |
| `ROUTE_VAULT` (`vault`) | Vault | Searchable permanent voice note archive |
| `ROUTE_ASSISTANT` (`assistant`) | AI | Chat, Deep Research, Live Voice, Student/Founder Hub |
| `ROUTE_ACTIONS` (`actions`) | Actions | Tasks, alarm-grade reminders, custom sound/TTS alerts |
| `ROUTE_CALENDAR` (`calendar`) | Calendar | Combined tasks, study revisions, and client follow-ups |

## Adaptive Shell
- **Compact (`< 600.dp`):** `MaxNavigationBar` with `1.dp` top hairline border, visible labels, and active `primaryContainer` indicator pill.
- **Expanded (`>= 600.dp`):** `MaxNavigationRail` with `1.dp` trailing hairline border.
- **Quick Capture FAB:** Persists on `Home`, `Vault`, `Actions`, and `Calendar`; hidden on `Assistant`, `Settings`, `Appearance`, and `Memory` to avoid crowding focused views.

## Secondary Routes
- `ROUTE_SETTINGS` (`settings`): Reorganized into 10 labeled groups; entry card links to Appearance & Themes and Memory Management.
- `ROUTE_APPEARANCE` (`appearance`): Full-focus theme picker hiding the bottom bar/rail/FAB and using a sticky action footer (`Cancel`, `Apply theme`, `Reset to default`).
- `ROUTE_MEMORY` (`memory`): Isolated multi-personality memory manager.
- Full-screen `NoteDetailScreen`: Preserves sticky audio player and deep-link bounded clip playback.
