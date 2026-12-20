# MAX Multi-Personality Memory Database Schema

MAX stores personality memory locally in Room (`MaxDatabase`, version **5**, database file `max_app_v1.db`).

## Tables

### 1. `memory_profiles`
Dynamic registry of built-in and custom personalities.
- `id` (`TEXT PK`) — e.g. `PERSONAL`, `STUDENT`, `FOUNDER`, `DEVELOPER`, or custom slug.
- `display_name`, `tagline`, `system_instruction`, `tone_style`, `categories_csv`
- `is_built_in` (`INTEGER`), `is_active_enabled` (`INTEGER` — indexed)
- `allow_shared_memory` (`INTEGER`) — per-profile opt-in for `SHARED_GLOBAL` preferences.
- `memory_collection_enabled` (`INTEGER`) — per-profile toggle.
- `created_at_ms`, `updated_at_ms`

### 2. `profile_memories`
Strictly isolated memory rows belonging to exactly one `profile_id`.
- `id` (`TEXT PK`)
- `profile_id` (`TEXT`) — isolation partition key.
- `namespace` (`TEXT`) — logical namespace, e.g., `max_mem_student`.
- `category` (`TEXT`), `title` (`TEXT`), `content` (`TEXT` — ciphertext when `is_encrypted = 1`).
- `keywords_csv` (`TEXT` — cleared when encrypted so plaintext keywords are not exposed).
- `importance` (`INTEGER`, 1–5)
- `is_encrypted` (`INTEGER`), `is_shared_global` (`INTEGER`)
- `is_active` (`INTEGER`), `is_deleted` (`INTEGER`)
- `version` (`INTEGER`), `content_hash` (`TEXT`, first 24 hex chars of SHA-256 normalized text).
- `source_type` (`MANUAL`, `CHAT`, `VOICE`, `VAULT_NOTE`, `ACTION`, `LEGACY_MIGRATION`)
- `source_ref_id` (`TEXT?` — reference-only pointer to Idea Vault note / action without duplicating audio or transcripts).
- `created_at_ms`, `updated_at_ms`

**Composite Indexes**:
- `(profile_id, is_deleted, is_active, updated_at_ms)`
- `(profile_id, category)`
- `(profile_id, content_hash)`
- `(source_ref_id)`

### 3. `profile_memory_revisions`
Immutable snapshot table populated automatically before every memory update.
- `id` (`TEXT PK`)
- `memory_id` (`TEXT FK -> profile_memories.id ON DELETE CASCADE`)
- `profile_id` (`TEXT`)
- `version` (`INTEGER`)
- `previous_title`, `previous_content`, `is_encrypted`, `changed_at_ms`

Deleting a memory cascades and permanently removes all of its revision snapshots.

### 4. `profile_preferences`
Isolated per-personality key/value preferences.
- Primary key: `(profile_id, pref_key)`
- `pref_value`, `updated_at_ms`

### 5. `profile_memories_fts` (`@Fts4`)
External-content FTS4 virtual table mirroring `profile_memories` (`profile_id`, `category`, `title`, `content`, `keywords_csv`). Always joined with `WHERE m.profile_id = :profileId` during retrieval.

### 6. `chat_threads` (Updated in v5)
Added `profile_id TEXT NOT NULL DEFAULT 'PERSONAL'` and composite index `(profile_id, updated_at_ms)` so conversation threads never cross personalities.
