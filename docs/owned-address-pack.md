# Owned G-NAF address pack (ATNA-109 / ATNA-111 / ATNA-115 / ATNA-146)

Truckie’s stop-geocode **source of truth** is a versioned **G-NAF-only** JSON pack.
Nominatim is typeahead UI at most until a pack hit resolves — never Navigate SoT
when the owned pack covers the address.

| Flag | Role |
| --- | --- |
| `ff_owned_address_pack` | Owned pack SoT + local-first download/refresh (**defaults on**) |
| `ff_nearest_address_pack_only` | Cold start downloads covering / nearby state packs only (250 km border buffer; Settings + missing-pack prompt for the rest). **Defaults on.** Used when tiled packs are off or the tile catalog is unavailable. |
| `ff_tiled_address_packs` | First install downloads ~50 km G-NAF tiles in a 250 km radius; later route / pan / travel fetch missing tiles. **Defaults on.** See [`tiled-address-packs.md`](tiled-address-packs.md). |
| `ff_bounded_viewport_address_tiles` | Zooming out or panning a view wider than 250 km does not request address tiles. Nearby pan, route, travel, and missing-address tiles stay on demand. **Defaults on.** See [`tiled-address-packs.md`](tiled-address-packs.md). |
| `ff_address_pack_download_notice` | G-NAF source, personal use, and required G-NAF terms stay on the one Legal obligations list. Address pack and tile downloads do not show a separate notice card. **Defaults on.** |
| `ff_pack_atomic_install` | Atomic `.tmp` → verify → rename for on-disk packs; keep previous on failure (**defaults on**). See [`pack-atomic-install.md`](pack-atomic-install.md). |
| `ff_gnaf_address_geocode` | Interim #69 QLD sample path (superseded when owned pack is on) |
| `ff_address_autocomplete` | Verified suggestions required for stops |

Plan: [`docs/au-address-datasource.md`](au-address-datasource.md).
Gherkin: [`features/owned_au_address_pack.feature`](../features/owned_au_address_pack.feature).

## Scope (ATNA-146 full packs)

| Pack | Contents | Size strategy |
| --- | --- | --- |
| **Bootstrap (APK)** | AU **national dogfood sample** (`0.2.0-national-sample`) — Kallangur/4503 QLD cluster (incl. `GAQLD163067541`) plus a few real G-NAF premises per ACT/NSW/NT/SA/TAS/VIC/WA | Tiny (~116 premises) |
| **Remote state slices (FULL)** | Complete G-NAF per state via ETL → GitHub Release `address-pack-v1.0.0` as `{state}-gnaf-1.0.0.json.gz` | Download + merge into AU cache; **not** APK-bundled |
| **Optional whole-AU** | `au-gnaf-1.0.0.json.gz` | Never full dump in APK / git |

`OwnedAddressPack.COVERAGE = FULL`, `REMOTE_VERSION = 1.0.0` (non-sample). Catalog URLs end in **`.json.gz`**.

Product scope is **Australia-wide** (every state/territory pack). The APK bootstrap sample still includes a Kallangur QLD cluster for offline smoke only.

## Pack schema

Envelope:

```json
{
  "manifest": {
    "region": "QLD",
    "version": "1.0.0",
    "generatedAt": "2026-12-04",
    "schemaVersion": 1,
    "recordCount": 3593588,
    "source": {
      "name": "Geoscape G-NAF",
      "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
      "licence": "CC-BY 4.0 (G-NAF EULA — no bulk mail sending)",
      "attribution": "Incorporates or developed using G-NAF © Geoscape Australia licensed by the Commonwealth of Australia under the Open Geo-coded National Address File (G-NAF) End User Licence Agreement.",
      "retrievedAt": "2026-12-04"
    }
  },
  "addresses": []
}
```

State-slice packs use `manifest.region` = `NSW` (etc.). Refresh merges that state’s
rows into the on-device AU cache ([`AddressPackMerge`](../app/src/main/kotlin/com/truckie1/app/trips/AddressPackMerge.kt)) —
same G-NAF dataset only; **no** OpenAddresses/OSM/cadastral blends at query time.
Per-state snapshots are also kept under `filesDir/address_packs/states/{state}.json`.

Row: `id` = G-NAF `ADDRESS_DETAIL_PID`, `lat`/`lon`, `formatted`, `number`, `street`,
`locality`, `state`, `postcode`, `precision` (`unit`|`house`|`building`),
`source{name,url,retrievedAt}`, optional `unit` / `gnafPid`. Prefer null over inventing.

Bootstrap asset: `app/src/main/assets/addresses/au_sample_addresses.json`.

## Run the ETL (full packs)

Source: Geoscape **G-NAF November 2026** Standard PSV zip (GDA2020) from
[data.gov.au](https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc)
(~1.7 GiB download). Layout is **per-state** files such as `QLD_ADDRESS_DETAIL_psv.psv`.

```bash
# Self-test (CI / local) — fixtures + stream/gzip naming
python3 tools/gnaf-etl/gnaf_to_owned_pack.py --self-test

# Full per-state Release assets (stream-write; does not OOM on NSW/VIC)
python3 tools/gnaf-etl/gnaf_to_owned_pack.py \
  --gnaf-dir "/path/to/G-NAF/G-NAF NOVEMBER 2026/Standard" \
  --all-states \
  --version 1.0.0 \
  --compact --gzip \
  --out-dir tools/gnaf-etl/out/full-states
```

**Hard rule:** G-NAF only — do not merge OpenAddresses / OSM / cadastral as second datasets.
OpenAddresses-style JSON is accepted only as a **G-NAF redistribution** (same `ADDRESS_DETAIL_PID`).

### Full-pack sizes (Nov 2026 GDA2020 → compact `.json.gz`)

Measured from ETL `--all-states --compact --gzip` (ATNA-146):

| State | Rows | `.json.gz` |
| --- | ---: | ---: |
| ACT | 284,601 | 10.7 MiB |
| NSW | 5,242,331 | 241.5 MiB |
| NT | 120,476 | 5.0 MiB |
| QLD | 3,593,588 | 163.0 MiB |
| SA | 1,292,693 | 61.2 MiB |
| TAS | 377,422 | 16.3 MiB |
| VIC | 4,432,279 | 206.5 MiB |
| WA | 1,686,741 | 69.2 MiB |
| **Total** | **17,030,131** | **773.4 MiB** |

Do **not** commit full packs to git. Publish on Release tag `address-pack-v1.0.0`.
Large state packs import into on-device SQLite (`AddressPackSqliteStore`) instead of
merging millions of rows into one in-memory AU list.

## Publish / download path (bridges pattern)

1. Run ETL `--all-states --compact --gzip` → `{state}-gnaf-1.0.0.json.gz` for ACT…WA
2. Create GitHub Release tag `address-pack-v1.0.0` on [potsed/truckie](https://github.com/potsed/truckie)
3. Attach each `{state}-gnaf-1.0.0.json.gz` (optional: `au-gnaf-1.0.0.json.gz`)
4. Client catalog: `OwnedAddressPack.statePackSpecs()` URLs match those assets

Client (`ff_owned_address_pack` on by default):

- `loadActive` — on-device only (bundled sample → `filesDir/address_packs/`)
- After app load (`MainActivity.onResume`) — enqueues `AddressPackImportWorker` (WorkManager +
  foreground notification). `Application.onCreate` prepares stores only. Enqueue
  failure marks Failed. With `ff_nearest_address_pack_only` (default on), only
  packs covering last-known location (Brisbane default) plus neighbours within
  **250 km** are requested; other states via Settings / missing-pack prompt.
  Flag off keeps all eight AU packs. Import order among the selected set is still
  nearest-first; chunked SQLite checkpoints resume after kill; finished states
  are searchable immediately. Gherkin: `features/nearest_address_pack_only.feature`.
- CabView progress — floating `DataPackDownloadPill` (“Downloading Data Packs” +
  `N of N Packs` / `N% of N MB` when known; unknown totals omitted) while Running;
  Failed shows “Data pack download failed” and tap retries. Detailed
  `AddressPackImportIndicator` stays in **Settings** (per-state `QLD · 3/8` /
  percent bar; Done `8/8`; Failed + **Retry**). **Not** in the map drawer.
  While a download is Running, one **Cancel** control stops the in-progress
  transfer and leaves finished packs installed (`ff_cancel_pack_downloads`).
  See `features/pack_download_badge.feature`, `features/cancel_pack_downloads.feature`.
- **Progress semantics (ATNA-173):** `N of N Packs` increments only after each state’s
  full refresh (HTTPS download + gunzip + SQLite import). MB% uses **real streamed
  bytes** against **catalog** `expectedCompressedBytes` totals (Release sizes in this
  doc) — not Content-Length. Daniel’s phone showed `0 of 8 Packs · 21% of 773 MB`
  for ~6 min then `1 of 8 · 52%` — that plateau was QLD import (163 MiB ≈ 21%), not a
  hard hang. SQLite checkpoints every **5,000** rows now publish **import row
  heartbeats** on the badge (`QLD 0.6M/3.6M`). Search indexes are **deferred** during
  bulk insert and rebuilt when the state completes. Download connect/read timeouts
  remain; import stall→**Failed**+Settings **Retry** only if heartbeats stop for a
  **generous** window (≫6 min). No silent WorkManager retry loop. See
  `features/pack_download_stuck.feature`.
- Project Butter — WorkManager import at `THREAD_PRIORITY_BACKGROUND`; SQLite **WAL** so suggest
  readers are not blocked; progress listeners post to the **main** looper; badge leaf
  owns the snapshot subscription (not map-home). See also [project-butter.md](project-butter.md).
- Project Butter — **shared** `AddressPackSqliteStore` (`ff_shared_address_sqlite`) from `TruckieApp`
  for import + UI; **FTS** suggest (`ff_address_pack_fts`) keeps typeahead inside the 150 ms P50 budget
  with several states imported. FTS rows flush in **bulk at checkpoints / state finish** (not per-row
  during insert) so QLD-scale imports do not stall; CabView / FGS show `rowsCommitted` mid-state
  (`QLD · 15k · 0/8`). Gherkin: `features/butter_address_pack_fts.feature`.
- Project Butter — **import throttle** (`ff_address_pack_import_throttle`): pause while interacting
  (1.5 s quiet window) or on battery saver; slow at ≤15% battery unless charging. Yields only between
  packs / checkpoints — never inside bulk insert. Gherkin: `features/butter_import_throttle.feature`.
- `UrlAddressPackDownloader` **streams** each `.json.gz` to disk (HTTP connect/read
  timeouts + stall watchdog), gunzips, imports into SQLite (no multi‑hundred‑MiB `ByteArray` peak)
- Autocomplete: `OwnedAddressAutocomplete` — SQLite G-NAF hits are SoT; Nominatim typeahead on miss; bootstrap street-only must not lock typeahead
- One search path: `AddressPackSqliteStore` (full AU) + bootstrap `AddressPackIndex` until import finishes

## Delivery / size

| Item | Strategy |
| --- | --- |
| APK | Tiny AU bootstrap sample only (~116 premises) |
| First-run / cold start | Download **all** `{state}-gnaf-1.0.0.json.gz` (ACT–WA, ~773 MiB total) over HTTPS |
| On device | Per-state gzip cache + **SQLite** search index — not one in-memory national list |
| Licence | Creative Commons Attribution 4.0 International + G-NAF EULA. Adapted attribution: Incorporates or developed using G-NAF © Geoscape Australia licensed by the Commonwealth of Australia under the Open Geo-coded National Address File (G-NAF) End User Licence Agreement. |

## Dogfood

1. Debug or release build (`ff_owned_address_pack` defaults **on**)
2. Cold start with network — allow **all AU** state packs to download (large; Wi‑Fi preferred)
3. Bootstrap still works offline until refresh succeeds (premise queries like Kallangur U21)
4. After refresh, type a premise in **any** AU state and expect a `GA*` placeId + G-NAF coords
5. Smokes: `U21 1-31 Elsie Street Kallangur` → `GAQLD163067541`; `10 Queen St Brisbane` → Queen Street house from full QLD pack

Bootstrap-only smoke (before Release assets resolve):

| State | Type | placeId |
| --- | --- | --- |
| ACT | `19 Westall Place Dunlop` | `GAACT714848679` |
| NSW | `U220 1 Caroline Street Westmead` | `GANSW720423612` |
| NT | `U13 16 Marina Boulevard Larrakeyah` | `GANT_702938987` |
| SA | `3 Oak Avenue Tonsley` | `GASA_719399082` |
| TAS | `82 Best Street Devonport` | `GATAS702203946` |
| VIC | `2 Morecroft Rise Eagle Point` | `GAVIC720983630` |
| WA | `LOT 112 Homestead Loop Jurien Bay` | `GAWA_162789977` |

## Licence

Geoscape G-NAF / G-NAF Core: **CC BY 4.0** + G-NAF EULA (**no bulk mail sending**).
Required adapted-material attribution:
Incorporates or developed using G-NAF © Geoscape Australia licensed by the Commonwealth of Australia under the Open Geo-coded National Address File (G-NAF) End User Licence Agreement.
See [`docs/licenses.md`](licenses.md).

When an address pack downloads, Truckie shows the source (Geoscape G-NAF), that
the data is for personal use, and the required G-NAF terms: official Adapted
Material attribution, Open G-NAF EULA / CC BY 4.0, dataset URI, as-is disclaimer,
mail-use restriction, and Australian Privacy Principles. Attribution stays limited
to the official G-NAF wording.
