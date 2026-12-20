# Device Compatibility

- **Runtime Compatibility:** Designed for Android 10 (API 29) through Android 16+. (Note: Gradle template preserves `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24` to stay aligned with pre-tested dependencies.)
- **API-Gated Behaviors:**
  - Notification runtime permission (`POST_NOTIFICATIONS`) checked on API 33+.
  - Exact alarm check (`canScheduleExactAlarms()`) on API 31+.
  - Full-screen intent check (`canUseFullScreenIntent()`) on API 34+.
  - Quick Settings Tile `startActivityAndCollapse(PendingIntent)` on API 34+.
  - `MediaPlayer.setPlaybackParams` speed control guarded on API 23+.
- **OEM Battery & Button Guidance (`DeviceManufacturerHelper`):** Tailored setup instructions for Xiaomi/Redmi/POCO, Samsung Galaxy, OnePlus/OPPO/Realme, Vivo/iQOO, and stock/Pixel Android without accessibility-service hacks.
- **Adaptive Layouts:** `BoxWithConstraints` switches bottom `NavigationBar` (<600 dp) to side `NavigationRail` (≥600 dp) for foldables and tablets.
