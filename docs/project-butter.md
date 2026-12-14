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

<<<<<<< HEAD
- **Background:** `AddressPackImportWorker` (WorkManager unique work + dataSync foreground notification). Not tied to a screen.
- **Nearest-first:** last-known location → capital-city distance; else registration state (when available); else ACT…WA catalog order.
- **Resumable:** SQLite `import_checkpoint` every 5 000 rows; kill/resume skips committed rows; `state_meta` only when a state finishes (then searchable).
- **Progress:** CabView indicator uses completed/total across resume.
- **FGS contract (ATNA-166):** expedited `CoroutineWorker` **must** override `getForegroundInfo()`; app manifest merges `SystemForegroundService` with `foregroundServiceType="dataSync"`. Missing either crashes cold start after #115.

## Cold-start deferrals (`startup_defer`)

Catalog: `StartupDeferCatalog` · Gherkin: `features/startup_defer.feature`

| Before | After |
| --- | --- |
| 2× `setEnabled` DataStore `runBlocking` edits every launch (disclaimer + Licenses) | `seedIfAbsent` only — **0** force edits; persisted user-off respected |
| `RoomActiveTour` ctor `runBlocking` hydrate on Application main | Hydrate on **first** tour read/write |
| `AddressAutocompleteFactory.create` opens SQLite + parses pack during map-home compose | Deferred until address-field **focus** / first suggest; pack **import** still starts at cold start |

## Related PRs

- #112 Full AU G-NAF streamed import + progress UI — merged
- #113 Pack-import lag (priority / WAL / main progress) — merged
- #114 Autocomplete off main + stable factory — merged
- #115 WorkManager / nearest-first / resumable import — merged (ATNA-166 FGS fix follows)
=======
- **Background:** `AddressPackImportWorker` (WorkManager unique work + dataSync foreground notification).
- **Nearest-first / resumable:** capital-city order + SQLite `import_checkpoint` every 5 000 rows.
- **Progress:** CabView indicator; listeners on main looper; SQLite WAL.

## Measurement tooling

Modules:

- `:baselineprofile` — `BaselineProfileGenerator` (cold startup → map-home)
- `:macrobenchmark` — `StartupBenchmark` + `ButterBudgets` (budget placeholders; hard asserts gated)

Budget smoke coverage lives in `:app` `ButterToolingCatalogTest` (`com.android.test` modules have no unit-test configuration).

```bash
./gradlew :baselineprofile:generateNonMinifiedReleaseBaselineProfile
./gradlew :macrobenchmark:connectedDebugAndroidTest
```

StartupTracing / Perfetto: capture cold start with `adb shell am start -W …`, then inspect main-thread work against the cold-start budget.

Optional JankStats dogfood hook: `ff_jank_stats` (default off).

## Related PRs

- #113–#115 pack import + autocomplete — merged
- Startup deferrals — separate PR
- R8 / Compose metrics — separate PR
>>>>>>> fd81a9f (Add Macrobenchmark and Baseline Profile measurement tooling.)

## Decisions still needed

- Pause/throttle import while interacting or on battery/metered network.
- FTS5 for `LIKE '%token%'` at full AU scale.
- Vehicle jurisdiction field for rego-state fallback.
