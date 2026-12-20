# AI Integration

- **Gateway:** Firebase AI Logic (`Firebase.ai.generativeModel`) with App Check attestation (no API key).
- **Models:**
  - Primary: `gemini-4-hydrogen` (`ThinkingLevel.LOW`, `maxOutputTokens = 8192`, `25s` timeout).
  - Fallback: `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`, `maxOutputTokens = 8192`, `35s` timeout).
- **Failover Policy:** Triggers ONLY on transient failures (`TimeoutCancellationException`, `RequestTimeoutException`, `QuotaExceededException`, HTTP `429/503/504` `ServerException`). Never falls back on HTTP `400`, `403` (App Check), or `CancellationException`.
- **Structured Output:** Uses `Schema.obj(...)` + `responseMimeType = "application/json"` with `generateContentStream()` collected into a `StringBuilder`, parsed directly via `AiResponseValidator` without markdown fence stripping.
- **Multimodal Audio:** Sends `.aac` bytes inline (`audio/aac`) strictly capped below 19 MB (`MaxConstants.MAX_INLINE_AUDIO_BYTES`).
- **Quota & Privacy:** Monthly free-tier limit enforced in DataStore (`40` requests/month default). Users can opt out anytime to stay in *Audio-only* mode.
- **Queueing:** `MaxAiProcessingWorker` runs via WorkManager with `NetworkType.CONNECTED` and exponential backoff (`30s`).
