# Project Butter

Make Truckie **feel** fast: smooth frames, snappy taps/typing, predictable cold start, and G-NAF import that does not starve the UI.

## Performance budgets

| Area | Budget (dogfood phone) | Measure with |
| --- | --- | --- |
| Cold start → interactive map-home | ≤ 2.5 s P50 / ≤ 4.0 s P95 | Macrobenchmark + Perfetto |
| Screen transition | ≤ 300 ms perceived | Macrobenchmark / frame timing |
| Frame time (drawer / map pan) | ≤ 16.7 ms @ 60 Hz; ≤ 5% frames > 32 ms | JankStats / FrameTiming |
| Input → first UI response | ≤ 100 ms | JankStats |
| Address suggest (local SQLite) | ≤ 150 ms P50 after debounce | Unit timing + Macrobenchmark |
| Address suggest (Nominatim) | ≤ 800 ms P50 (off main) | Async IO path |
| Memory (steady) | No sustained idle climb | Memory Profiler |

## G-NAF pack import

- **Background:** `AddressPackImportWorker` (WorkManager unique work + dataSync foreground notification). Not tied to a screen.
- **Nearest-first:** last-known location → capital-city distance; else registration state (when available); else ACT…WA catalog order.
- **Resumable:** SQLite `import_checkpoint` every 5 000 rows; kill/resume skips committed rows; `state_meta` only when a state finishes (then searchable).
- **Progress:** CabView indicator uses completed/total across resume.

## Related PRs

- Pack-import lag (priority / WAL / main progress) — separate PR
- Autocomplete off main + stable factory — separate PR

## Decisions still needed

- Pause/throttle import while interacting or on battery/metered network.
- FTS5 for `LIKE '%token%'` at full AU scale.
- Vehicle jurisdiction field for rego-state fallback.
