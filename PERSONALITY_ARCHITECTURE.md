# MAX Multi-Personality Architecture

## Overview
MAX supports multiple independent AI personalities operating over isolated local memory namespaces and profile-scoped conversation history. Each personality acts as a specialized assistant with its own system instructions, tone, categories, preferences, permissions, and retrieval cache.

## Built-in Profiles (`PersonalityRegistry`)
| Profile ID | Display Name | Logical Namespace | Primary Focus |
|---|---|---|---|
| `PERSONAL` | MAX Personal | `max_mem_personal` | Daily routines, personal goals, habits, commitments, plans |
| `STUDENT` | MAX Student | `max_mem_student` | Courses, syllabus, exam schedules, study plans, weak/strong areas, placements |
| `FOUNDER` | MAX Founder | `max_mem_founder` | Startup info, roadmaps, market research, clients, financials, revenue goals |
| `DEVELOPER` | MAX Developer | `max_mem_developer` | Languages, repos, tech stacks, architecture decisions, bugs & solutions |
| `SHARED_GLOBAL` | Shared Global | `max_mem_shared_global` | Strictly restricted to non-sensitive general preferences only |

## Extensible Custom Profiles
Users can create additional personalities (e.g., Fitness, Researcher, Designer) from the Memory Manager (`+ New` button) without changing code or database schema:
- `PersonalityRegistry.createCustomProfile(...)` normalizes a unique slug ID and persists a `PersonalityProfileEntity` in `memory_profiles`.
- Each custom profile automatically receives its own logical namespace (`max_mem_<slug>`), category list, system prompt, `allow_shared_memory` flag, `memory_collection_enabled` flag, and bounded per-profile `LruCache`.

## Runtime Switching Flow
Switching personalities in Home, Assistant, or Memory Manager:
1. Updates `activeProfileId` in DataStore (`MaxPreferencesRepository`).
2. Calls `AssistantViewModel.switchProfile(profileId)`, which immediately cancels any in-flight stream, clears the active message buffer, and switches `savedThreads` via `flatMapLatest { chatDao.observeThreadsForProfile(it) }`.
3. Subsequent Chat and Live Voice turns load the active profile's `systemInstruction` and retrieve memory context strictly from `MaxMemoryEngine.buildPromptContextPrefix(activeProfileId, ...)`.
4. No app restart is required.

## Core Files
- `domain/personality/PersonalityRegistry.kt` — canonical IDs, built-in prompts, category guards, custom profile factory.
- `core/memory/MaxMemoryEngine.kt` — isolated CRUD, duplicate detection, revisions, hybrid retrieval, bounded caches.
- `core/security/MemoryCryptoHelper.kt` — AES-256-GCM Keystore encryption + SHA-256 normalized hashing.
- `features/memory/MemoryManagementViewModel.kt` & `MemoryManagementScreen.kt` — M3 management console.
