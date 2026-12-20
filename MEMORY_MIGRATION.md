# MAX Memory Migration Guide (Room v4 → v5)

## Non-Destructive Strategy
`MaxDatabase.MIGRATION_4_5` preserves the legacy `memory_items` table intact while creating the new isolated schema:
- `memory_profiles`
- `profile_memories` (with 4 composite/reference indexes)
- `profile_memory_revisions` (with cascading FK on `memory_id`)
- `profile_preferences`
- `profile_memories_fts` (`FTS4` content table backed by `profile_memories`)
- Adds `profile_id TEXT NOT NULL DEFAULT 'PERSONAL'` and composite index `(profile_id, updated_at_ms)` to `chat_threads`.

## Legacy Data Classification Rules
Existing rows from `memory_items` are copied with `INSERT OR IGNORE` using conservative privacy routing:
- `workspace IN ('STUDENT', 'FOUNDER', 'PERSONAL', 'DEVELOPER')` → copied into the matching `profile_id` and namespace `max_mem_<workspace>`.
- `workspace = 'ALL'` **AND** `category IN ('PREFERRED_LANGUAGE', 'RESPONSE_STYLE', 'ACCESSIBILITY', 'INTERACTION_PREF')` → copied into `SHARED_GLOBAL` (`is_shared_global = 1`).
- `workspace = 'ALL'` with any other category (e.g., `CONTEXT`, `GOAL`, private notes) → safely routed to `PERSONAL` (`is_shared_global = 0`) so no private data can leak globally after upgrade.
- Rows with `source_note_id != NULL` retain `source_type = 'VAULT_NOTE'` and `source_ref_id = source_note_id` without duplicating recordings or transcripts.

## FTS4 Rebuild
At the end of `MIGRATION_4_5`, MAX executes:
```sql
INSERT INTO `profile_memories_fts`(`profile_memories_fts`) VALUES('rebuild')
```
so all migrated rows are immediately searchable via FTS4.

## Existing Chat Threads
All pre-v5 threads in `chat_threads` default safely to `profile_id = 'PERSONAL'`, keeping history intact without leaking into `STUDENT`, `FOUNDER`, or `DEVELOPER`.

## Verification
Covered by `MultiPersonalityMemoryTest.migration4To5_migratesLegacyMemoriesAndChatThreadsSafely`.
