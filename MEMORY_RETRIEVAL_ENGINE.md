# MAX Memory Retrieval Engine

## Retrieval Pipeline (`MaxMemoryEngine.retrieveRelevantMemories`)
1. **Normalize & Cache Lookup**: Normalizes `profileId`, clamps `topK` to `[1, 24]` (default `8`), and checks the profile's own bounded `LruCache`.
2. **Query Tokenization**: Lowercases the prompt, removes punctuation and common stop words, and extracts up to 10 query tokens.
3. **Hybrid Candidate Gathering**:
   - **FTS4 Prefix Search**: Up to 6 sanitized tokens joined with `OR` (`token*`) against `profile_memories_fts`, strictly constrained by `m.profile_id = :profileId AND m.is_deleted = 0 AND m.is_active = 1`, capped at 80 rows.
   - **Recent/High-Importance Backfill**: Fetches active candidates (`LIMIT 120`, ordered by `importance DESC, updated_at_ms DESC`) so broad queries and encrypted entries (which omit plaintext FTS keywords) remain retrievable without scanning the entire table.
4. **Runtime Isolation Filter & Decryption**: Confirms `entity.profileId == normProfile`, then decrypts matching candidates via `MemoryCryptoHelper.decrypt`.
5. **Weighted Ranking (`scoreMemoryCandidate`)**:
   - Title token hit: `+3.0`
   - Content/category/keyword token hit: `+2.0`
   - Query coverage ratio boost: `+(hits / tokenCount) * 2.5`
   - Importance boost: `+importance * 0.65` (1–5 scale)
   - Recency boost: linear decay over 60 days, up to `+1.2`
6. **Optional Shared Preferences Merge**: Only if `profile.allowSharedMemory == true`, appends up to 8 active `SHARED_GLOBAL` entries that pass the allowed-category check.
7. **Prompt Injection Budgeting**: `buildPromptContextPrefix(...)` truncates per-item content (`260` chars scoped, `140` chars shared) and skips all retrieval entirely when `memoryPaused == true`.

## Performance Characteristics
- Indexed queries on `(profile_id, is_deleted, is_active, updated_at_ms)` and FTS4 avoid full-table scans on thousands of entries.
- Bounded candidate pool (`120` rows) + bounded `topK` (`<= 24`) ensure predictable prompt size and UI responsiveness.
- Duplicate checks use a single indexed lookup on `(profile_id, content_hash)` instead of scanning plaintext rows.
