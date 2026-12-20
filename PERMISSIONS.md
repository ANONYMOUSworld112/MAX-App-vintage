# Permissions Matrix

| Permission | Type | Why Required | Graceful Fallback |
|---|---|---|---|
| `RECORD_AUDIO` | Runtime | Explicit voice capture (`QuickCaptureActivity`) | Clear permission prompt; recording never starts without grant |
| `POST_NOTIFICATIONS` | Runtime (API 33+) | Recording controls, Saved heads-up, Alarms | `AlarmHealthBanner` flags missing permission honestly |
| `SCHEDULE_EXACT_ALARM` | Special (API 31+) | Precise AlarmManager delivery | Falls back to `setAndAllowWhileIdle` and warns user in Alarm Health |
| `USE_FULL_SCREEN_INTENT` | Special (API 34+) | Full-screen `AlarmActivity` | High-priority notification with Snooze/Done actions |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MICROPHONE` | Normal + FGS type | Screen-off recording with visible indicator | N/A |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Normal + FGS type | Screen-off `MediaSession` audio playback | N/A |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Normal | WorkManager AI queue connectivity check & Firebase AI Logic | 100% offline capture, playback, Vault search, and Action Engine |
| `VIBRATE` / `RECEIVE_BOOT_COMPLETED` / `WAKE_LOCK` | Normal | Haptic ticks, alarm vibration, reboot alarm recovery | N/A |

**Excluded permissions:** No `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `ACCESS_FINE_LOCATION`, or `BIND_ACCESSIBILITY_SERVICE`.
