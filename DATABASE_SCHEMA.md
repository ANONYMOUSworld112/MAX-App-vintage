# Database Schema (`max_app_v1.db`, Room v1)

## Idea Vault Tables (Track A)
- **`notes`**: `id` (PK), `title`, `audio_path` (immutable UUID `.aac`), `duration_ms`, `file_size_bytes`, `created_at_ms` (indexed), `updated_at_ms`, `processing_state` (indexed), `processing_error`, `is_pinned` (composite index with `created_at_ms`), `is_archived` (composite index with `trashed_at_ms`), `trashed_at_ms`, `tldr`, `decisions_json`, `open_questions_json`, `tags_csv`, `original_asr_json` (immutable ASR), `edited_transcript_json` (user overlay), `transcript_plain`, `waveform_json`, `launch_route`, `has_linked_action`, `ai_attempts`, `language_hint`.
- **`notes_fts`** (`@Fts4(contentEntity = NoteEntity::class)`): Indexes `title`, `tldr`, `tags_csv`, and `transcript_plain` for fast prefix full-text queries.
- **`note_bookmarks`**: FK → `notes(id)` (`ON DELETE CASCADE`), `timestamp_ms`, `label`, `created_at_ms`.
- **`note_key_points`**: FK → `notes(id)` (`ON DELETE CASCADE`), `text`, `timestamp_ms`, `sort_order`.
- **`ai_suggestions`**: FK → `notes(id)` (`ON DELETE CASCADE`), `kind` (`TASK|REMINDER|EVENT`), `title`, `parsed_due_at_ms`, `time_expression`, `source_start_ms`, `source_end_ms`, `status` (`PENDING|ACCEPTED|DISMISSED`), `created_action_id`.

## Action Engine Tables (Track B)
- **`action_items`**: NO cascade FK to `notes` (enforces I2 & I3). Contains `id` (PK), `item_type`, `title`, `notes`, `due_at_ms`, `repeat_rule`, `priority`, `is_alarm_grade`, `dismiss_challenge`, `is_completed`, `completed_at_ms`, `source_note_id` (indexed nullable), `source_note_title`, `source_start_ms`, `source_end_ms`, `source_note_deleted` (flag set on note delete).
- **`alarm_records`** (single source of truth, I6): FK → `action_items(id)` (`ON DELETE CASCADE`), unique `action_id`, `request_code`, `trigger_at_ms`, `status` (`SCHEDULED|RINGING|SNOOZED|COMPLETED|CANCELLED|MISSED`), `snooze_count`, `is_exact`, `last_scheduled_at_ms`.
- **`completion_history`**: Immutable completion log with `action_id`, `title_snapshot`, `item_type`, `had_source_note`, `completed_at_ms`.

## Preferences DataStore (`max_preferences`)
Stores `onboarding_done`, `age_confirmed_18_plus`, `ai_processing_enabled`, `persistent_capture_notif`, `theme_mode`, morning/evening briefing hours & minutes, `oem_wizard_done`, monthly AI quota counters (`ai_month_key`, `ai_usage_count`, `ai_monthly_limit`), and estimated token counters.
