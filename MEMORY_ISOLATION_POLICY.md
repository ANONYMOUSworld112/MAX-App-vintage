# MAX Memory Isolation Policy

## Hard Boundaries
1. **Strict Partitioning**: Every read, write, FTS4 search, revision lookup, duplicate check, and delete in `MemoryEngineDao` requires an explicit `profile_id` predicate.
2. **Defense-in-Depth Runtime Filtering**: `MaxMemoryEngine.retrieveRelevantMemories(...)` re-filters database rows with `it.profileId == normProfile` before decrypting or scoring.
3. **Isolated Retrieval Caches**: Each profile owns a distinct bounded `LruCache` instance (`CACHE_ENTRIES_PER_PROFILE = 24`) inside a map keyed by normalized `profile_id`. Writes, updates, or deletes evict only that profile's cache (or all caches when `SHARED_GLOBAL` changes).
4. **Isolated Conversation History**: `ChatThreadEntity` stores `profile_id`. `AssistantViewModel` observes threads via `chatDao.observeThreadsForProfile(activeProfileId)` and immediately clears the active in-memory chat buffer upon switching profiles.

## Shared Global Memory Policy (`SHARED_GLOBAL`)
Cross-profile sharing is opt-in and tightly allow-listed:
- **Allowed categories ONLY**: `PREFERRED_LANGUAGE`, `RESPONSE_STYLE`, `ACCESSIBILITY`, `INTERACTION_PREF`.
- **Rejected automatically**: All other categories (including `FINANCIAL`, `CUSTOMER_CLIENT`, `COMPANY_DETAIL`, `EXAM_SCHEDULE`, `CREDENTIALS_NOTE`, `CONTEXT`, `PROJECT`, `DAILY_ROUTINE`) are rejected by `MaxMemoryEngine.saveMemory(...)` with `SaveMemoryResult.Rejected`.
- **Per-profile Consent Gate**: `SHARED_GLOBAL` entries are injected only when the active profile has `allow_shared_memory = true`.

## Encryption & Sensitive Data
- Sensitive categories (`FINANCIAL`, `CUSTOMER_CLIENT`, `COMPANY_DETAIL`, `EXAM_SCHEDULE`, `CREDENTIALS_NOTE`) are forced to `isEncrypted = true` on non-shared profiles.
- On Android devices, `MemoryCryptoHelper` encrypts title and content using Android Keystore **AES-256-GCM** (`ENC_V1:` envelope). Encrypted entries omit plaintext `keywords_csv` so tokens are not leaked into the FTS index.
- In plain JVM/Robolectric tests without `AndroidKeyStore`, `MemoryCryptoHelper` uses a deterministic local envelope (`LOCAL_V1:`).

## Deletion & User Control
- Nothing is auto-saved silently. Suggestions remain advisory until user confirmation.
- Single memory deletion performs a hard `DELETE` scoped by `(id, profile_id)` and cascades to `profile_memory_revisions`.
- Clearing a profile deletes only that profile's `profile_memories` and `profile_preferences`, leaving all other personalities untouched.
