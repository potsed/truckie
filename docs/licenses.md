# Licenses

Truckie itself is **Apache License 2.0**. See `/LICENSE` and `/NOTICE`.

## Source of truth

| Layer | Path | Role |
| --- | --- | --- |
| **Runtime / UI SoT** | `app/src/main/assets/licenses/third_party.json` | Curated inventory the in-app **Licenses** page renders |
| **Human mirror** | this file (`docs/licenses.md`) | Docs + PR review; keep in sync when adding deps |

**Rule:** update the JSON first (or in the same PR), then refresh this table. Prefer **accurate curated entries** over a huge dump of every transitive Maven artifact.

**Attribution-only (ATNA-197):** each entry lists **name**, **required copyright/attribution text**, **licence name**, and **licence/source link**. Do **not** add purpose, “why we use this”, or ops commentary in the inventory or UI.

In-app: **Settings → Licenses** (`ff_licenses_page`, defaults **on**). Gherkin: `features/licenses_page.feature`.

## Third-party (curated)

| Component | License | Attribution / copyright |
| --- | --- | --- |
| Truckie | Apache-2.0 | Copyright 2026 Daniel E. Smith and contributors |
| MapLibre Native Android (`org.maplibre.gl:android-sdk` **13.7.1**) | BSD-2-Clause | Copyright (c) 2021 MapLibre contributors; Copyright (c) 2014-2020 Mapbox |
| OpenFreeMap / OpenMapTiles / OpenStreetMap | ODbL / OpenMapTiles CC-BY 4.0 / OpenFreeMap MIT | OpenFreeMap © OpenMapTiles Data from OpenStreetMap; © OpenStreetMap contributors |
| Valhalla | MIT | Copyright (c) 2018 Valhalla contributors; Copyright (c) 2015-2017 Mapillary AB, Mapzen |
| Geoscape **G-NAF** / G-NAF Core | CC-BY 4.0 + G-NAF EULA | Incorporates or developed using G-NAF © Geoscape Australia licensed by the Commonwealth of Australia under the Open Geo-coded National Address File (G-NAF) End User Licence Agreement. |
| TMR Structure Clearances in Queensland | CC BY 3.0 Australia | © The State of Queensland (Department of Transport and Main Roads) |
| Brisbane City Council Road Height Restrictions | CC BY 4.0 | © Brisbane City Council |
| Queensland Rail SEQ low rail bridges | Unverified (website source) | © Queensland Rail |
| Transport for NSW State Roads Vertical Clearances | CC BY 4.0 | © Transport for NSW |
| AndroidX / Jetpack Compose / Material3 / Room / Navigation / DataStore | Apache-2.0 | Copyright The Android Open Source Project |
| Google Play Services Location | Play services ToS | Copyright Google LLC |
| Kotlin / kotlinx.coroutines | Apache-2.0 | Copyright JetBrains s.r.o. and Kotlin contributors |
| Nominatim (OSM) | ODbL | © OpenStreetMap contributors |
| AU road sign W5-8 | Public domain | Attribution not required |
| Plus Jakarta Sans / Inter (bundled fonts) | OFL-1.1 | Per bundled OFL copyright notices; full text in `assets/licenses/OFL-*.txt` |
| AndroidX ProfileInstaller / Metrics | Apache-2.0 | Copyright The Android Open Source Project |

Not listed (not used by the app binary / packs as of this inventory): ABS; ops-only Caddy / Valhalla Docker images.

## OSM / OpenFreeMap attribution

Drivers must be able to see OpenStreetMap attribution:

1. **Map** — MapLibre `UiSettings` attribution remains enabled (`LicensesCatalog.mapAttributionRemainsEnabled`).
2. **Licenses page** — OpenFreeMap / OpenMapTiles / OpenStreetMap entry with the required credit lines.
