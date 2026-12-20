# Performance Budget

| Metric | Target | Current Verification Status |
|---|---|---|
| Warm capture start | P95 ≤ 800 ms | Pending physical device Macrobenchmark |
| Cold capture start | P95 ≤ 1.5 s | Pending physical device Macrobenchmark |
| UI frame budget | ≤ 16.7 ms (60 FPS) | Designed via lightweight M3 surfaces, no blur/glass |
| 5,000-note Vault search | < 150 ms | Backed by Room `@Fts4` index; hardware timing pending |
| Crash-free sessions | ≥ 99.5% | Requires closed-beta telemetry |
| App-attributable missed alarms | < 0.1% | Single `AlarmScheduler` + boot/time recovery; soak test pending |
| Target RAM class | 4 GB mid-range Android 10+ | Zero eager AI/DB loading on `Application.onCreate()` |
