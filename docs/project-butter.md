# Project Butter

Make Truckie **appear and act** fast: smooth frames, snappy taps/typing, predictable cold start, and G-NAF import that does not starve the UI.

Plan SoT: coordinator `plans/project-butter.plan.md` (agent store).

## Performance budgets (targets)

| Area | Budget (dogfood phone) | How we measure |
| --- | --- | --- |
| Cold start → interactive map-home | ≤ 2.5 s (P50), ≤ 4.0 s (P95) | Macrobenchmark `StartupTimingMetric` + Perfetto |
| Screen transition (tab / Settings) | ≤ 300 ms perceived | Macrobenchmark / FrameTiming |
| Frame time (drawer drag, map pan) | ≤ 16.7 ms (60 Hz); jank ≤ 5% frames > 32 ms | JankStats / Macrobenchmark `FrameTimingMetric` |
| Input → first UI response | ≤ 100 ms | JankStats interaction / Systrace |
| Address suggest (local SQLite, after import) | ≤ 150 ms P50 after debounce | Unit timing + Macrobenchmark text input |
| Address suggest (Nominatim miss path) | ≤ 800 ms P50 network-bound | Existing async path; not on main |
| Memory (steady, post-import) | no sustained climb while idle; import RSS rise expected then settle | Android Studio Memory / Macrobenchmark |

Budget constants for asserts live in:

- `:macrobenchmark` → `ButterBudgets` (device Macrobenchmark; constants mirrored in app catalog tests)
- `:app` → `ButterToolingCatalog` (+ `ButterToolingCatalogTest`)

Hard Macrobenchmark budget fails stay **off** (`ButterBudgets.assertBudgetsEnabled = false`) until a stable dogfood baseline is recorded on device.

## Measurement modules

| Module | Role |
| --- | --- |
| `:baselineprofile` | `com.android.test` producer — `BaselineProfileGenerator` (cold start → map-home) |
| `:macrobenchmark` | `com.android.test` — `StartupBenchmark` (`StartupTimingMetric`, None vs Partial) |
| `:app` | Consumer — `profileinstaller` + `androidx.baselineprofile` plugin; **R8 minify stays false** here |

Critical journey: **cold startup → map-home** (`MainActivity` launcher). MapLibre style load is async; harness waits for idle after `startActivityAndWait()`.

### Run commands

```bash
# JVM smoke (no emulator) — budgets + module wiring
./gradlew :core-flags:test :app:testDebugUnitTest --tests 'com.truckie1.app.ui.ButterToolingCatalogTest' --tests 'com.truckie1.flags.LocalFeatureFlagsTest'

# Generate Baseline Profile (needs API 28+ device/emulator; API 33+ without root)
./gradlew :app:generateReleaseBaselineProfile

# Measure cold start (needs device/emulator)
./gradlew :macrobenchmark:connectedBenchmarkAndroidTest
```

Catalog task names (for docs / TDD):

- `:app:generateReleaseBaselineProfile`
- `:macrobenchmark:connectedBenchmarkAndroidTest`

Generated profiles land under `app/src/<variant>/generated/baselineProfiles/` when generation succeeds.

## StartupTracing / Perfetto checklist

Use this when diagnosing cold start or jank outside Macrobenchmark.

1. **Device prep**
   - Physical dogfood phone or API 33+ emulator.
   - Disable battery savers / charging-only restrictions for the run.
   - Force-stop Truckie before each cold start sample.
2. **Android Studio App Inspection / Profiling**
   - Run → Profile 'app' → select **System Trace** / **Capture System Activities**.
   - Mark sections with `androidx.tracing` / `Trace.beginSection` if adding temporary spans (do not leave noisy production spans).
3. **Perfetto (on-device or UI)**
   - Open [ui.perfetto.dev](https://ui.perfetto.dev) or `perfetto` on device.
   - Config: `sched`, `freq`, `android.app.startups`, `android.startup.aso`, atrace categories `am`, `view`, `wm`, `dalvik`, `launch`.
   - Capture ≥ 5 s covering cold start → map-home interactive.
4. **StartupTracing focus**
   - Time to initial display (TTID) / first frame of `MainActivity`.
   - Time to full display (TTFD) once `reportFullyDrawn` / Compose `ReportDrawn*` is wired (follow-up if missing).
   - Main-thread work before first frame: Application `onCreate`, flag hydrate, pack/index loads.
5. **JankStats dogfood**
   - Enable feature flag `ff_jank_stats` (defaults **off**).
   - Filter Logcat: `TruckieJankStats`.
   - Correlate jank frames with Perfetto UI thread slices during drawer drag / map pan.
6. **Record**
   - Note build SHA, device model, compilation mode (None / Baseline Profile / Full AOT).
   - Compare against budgets table above; attach traces to the Butter PR or issue.

## Optional JankStats hook

- Flag: `ff_jank_stats` (`FlagKeys.JANK_STATS`) — **default off** (prod + debug).
- Hook: `JankStatsHook.maybeAttach` from `MainActivity` via `androidx.metrics:metrics-performance`.
- No Settings chrome in this PR — toggle via durable feature-flag store / instrumentation.

## G-NAF pack import

- **Background:** `AddressPackImportWorker` (WorkManager unique work + dataSync foreground notification). Not tied to a screen.
- **Nearest-first:** last-known location → capital-city distance; else registration state (when available); else ACT…WA catalog order.
- **Resumable:** SQLite `import_checkpoint` every 5 000 rows; kill/resume skips committed rows; `state_meta` only when a state finishes (then searchable).
- **Import perf (ATNA-173):** defer B-tree search indexes during bulk insert; rebuild after each completed state. Prefer bulk FTS rebuild at state end over per-row FTS inserts (#126 follow-up).
- **Progress:** Floating `DataPackDownloadPill` (packs + MB + import row heartbeats) owns the snapshot
  subscription; Settings keeps the detailed indicator + Retry. Not in the map drawer.
  Stall→Failed only when download/import heartbeats stop (generous import threshold).
- **FGS contract (ATNA-166):** expedited `CoroutineWorker` **must** override `getForegroundInfo()`; app manifest merges `SystemForegroundService` with `foregroundServiceType="dataSync"`. Missing either crashes cold start after #115. Play Console justification lives in [`docs/play-console.md`](play-console.md) (Foreground service types).

## Shared SQLite + FTS suggest

| Flag | Role | Default |
| --- | --- | --- |
| `ff_shared_address_sqlite` | One `AddressPackSqliteStore` from `TruckieApp` for import + autocomplete (no open-per-factory) | **on** |
| `ff_address_pack_fts` | FTS5 `addresses_fts` MATCH path for suggest; flag off → legacy `LIKE '%token%'` | **on** |

- G-NAF first only — no multi-dataset merges at query time.
- Finished states stay searchable while other states import (WAL + checkpoints).
- **Bulk FTS flush:** address `INSERT`s never touch FTS per row. Pending FTS rows flush in bulk at each SQLite checkpoint and on state finish (resume catch-up reconciles if a crash skipped a flush). Avoids multi-minute stalls on QLD-scale packs.
- **Checkpoint progress:** `rowsCommitted` surfaces on the CabView indicator / FGS text (`QLD · 15k · 0/8`) so post-download import is not a silent hang.
- Unit latency harness: `AddressPackFtsSuggestTest` asserts P50 ≤ `ButterToolingCatalog.ADDRESS_SUGGEST_P50_MS` (150 ms) on a multi-state synthetic index.
- Import-time before/after: `AddressPackFtsImportBenchmarkTest` (per-row FTS vs bulk flush).
- Gherkin: [`features/butter_address_pack_fts.feature`](../features/butter_address_pack_fts.feature).

## Cold-start deferrals (`startup_defer`)

Catalog: `StartupDeferCatalog` · Gherkin: `features/startup_defer.feature`

| Before | After |
| --- | --- |
| 2× `setEnabled` DataStore `runBlocking` edits every launch (disclaimer + Licenses) | `seedIfAbsent` only — **0** force edits; persisted user-off respected |
| `RoomActiveTour` ctor `runBlocking` hydrate on Application main | Hydrate on **first** tour read/write |
| `AddressAutocompleteFactory.create` opens SQLite + parses pack during map-home compose | Deferred until address-field **focus** / first suggest; pack **import** still starts at cold start |
| MapHome `remember{}` called `sharedAddressPackSqlite()` (open + FTS upgrade on main) | Do **not** open shared store during composition; factory resolves on focus/IO. FTS empty-table backfill deferred to import IO / first suggest. Progress listener delivery conflated on Main Handler. Gherkin: `features/maphome_sqlite_anr.feature` |

## Measurement follow-ups

- Enabling hard Macrobenchmark budget fails in CI (needs device farm + recorded baseline).

## Release hygiene (R8 + Compose metrics)

### R8 minify (release)

- **Before:** `release { isMinifyEnabled = false }` (main / pre-Butter PR6).
- **After:** `isMinifyEnabled = true` and `isShrinkResources = true` with lean
  `app/proguard-rules.pro` (MapLibre / Room / WorkManager rely primarily on
  library consumer rules; app file is a safety net only).
- Catalog: `ReleaseHygieneCatalog` + `ReleaseHygieneCatalogTest`.
- Verify locally: `./gradlew :app:assembleRelease` (unsigned APK under
  `app/build/outputs/apk/release/`).

Same-commit unsigned APK measurement (dogfood machine):

| | Minify off | Minify + shrink on | Delta |
| --- | ---: | ---: | ---: |
| APK | 68.61 MiB | 51.76 MiB | −16.85 MiB (−24.6%) |
| DEX (uncompressed in APK) | 59.17 MiB (4 dex) | 3.97 MiB (1 dex) | −55.20 MiB |

Native MapLibre `.so`s still dominate APK size; R8’s win is mostly DEX/Java.

### Compose compiler stability / metrics (CI artifact)

Reports are written under the `:app` build directory:

| Artifact tree | Path |
| --- | --- |
| **CI upload glob** | `app/build/reports/compose/` |
| Module-relative | `build/reports/compose/` (`ReleaseHygieneCatalog.composeReportsRelativePath`) |

Enable/disable:

```bash
# Default: metrics ON for :app compiles
./gradlew :app:compileReleaseKotlin

# Opt out when iterating locally
./gradlew :app:compileReleaseKotlin -Ptruckie.composeMetrics=false
```

Typical files (names vary by AGP/Kotlin):

- `*-module.json` — stable / unstable class counts, skippable composables
- `*-composables.txt` / `*-classes.txt` — per-composable stability reports

Baseline snapshot from `:app` release compile (`app-module.json`):

| Metric | Value |
| --- | ---: |
| skippable / total composables | 89 / 134 |
| knownStable / knownUnstable / unknownStable args | 2248 / 30 / 77 |
| effectivelyStable / inferredUnstable classes | 32 / 14 |

CI should archive `app/build/reports/compose/` after a release (or debug) Kotlin
compile so Butter follow-ups can chase unstable params without re-running locally.

### Notes

- Macrobenchmark / Baseline Profile modules: #118.
- JankStats dogfood hook: `ff_jank_stats` (default off).

## Related PRs

| Area | Notes |
| --- | --- |
| Pack import lag / priority / WAL | #113 |
| Autocomplete IO | #114 |
| WorkManager + resumable checkpoints | #115 |
| View / cancel routes | #116 |
| Startup deferrals | #117 |
| ATNA-166 FGS crash fix | #120 |
| Macrobenchmark + Baseline Profiles | #118 |
| Map-home recompose / overlays | #119 |
| **R8 minify + Compose metrics** | #121 |
| Shared SQLite + bulk FTS | #126 |
| Pack download badge / import heartbeats | #124 / #128 |
| Import throttle | #129 |
| **Map-home SQLite/FTS ANR fix** | This PR (`0.8.75-fix-maphome-sqlite-anr`) |

## Import throttle (interaction + battery)

| Flag | Role | Default |
| --- | --- | --- |
| `ff_address_pack_import_throttle` | Pause/slow WorkManager G-NAF import at yield points | **on** |

| Condition | Behaviour |
| --- | --- |
| Charging | Full speed (no delay) |
| User interacted within last **1.5 s** (map pan, drawer drag, address typing) | Pause (poll every 200 ms) |
| Battery saver ON and not charging | Pause |
| Battery ≤ **15%** and not charging | Slow backoff (250 ms between yield points) |
| Flag off | Background thread priority only (pre-throttle) |

Yields happen **between packs** and **after SQLite checkpoints** only — `insertBatch` / bulk FTS flush / deferred B-tree indexes from #128/#126 are unchanged. ATNA-166 `getForegroundInfo` + dataSync FGS stay required.

Gherkin: [`features/butter_import_throttle.feature`](../features/butter_import_throttle.feature).

## Decisions still needed

- Metered-network import pause (not shipped).
- Vehicle jurisdiction field for rego-state fallback.
