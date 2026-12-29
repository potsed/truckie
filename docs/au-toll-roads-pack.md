# Australia toll-roads pack (ATNA-131)

**One national** local-first JSON pack of Australia toll roads for Truckie map
identity, Allow-some readiness, and richer toll costing.

Do **not** ship separate SEQ / Toowoomba / state packs — grow coverage inside
this single pack (`pack: au-toll-roads`).

**Flag:** `ff_au_toll_roads_pack` — **defaults ON** (prod + debug). Kept for later
app configurations.

**Bootstrap asset:** `app/src/main/assets/tolls/au_toll_roads.json`  
**Meta:** `app/src/main/assets/tolls/au_toll_roads_meta.json`  
**Gherkin:** `features/au_toll_roads_pack.feature`

## Why

Valhalla `use_tolls` (ATNA-7 / #93) covers Avoid all / Allow some MVP / Allow all.
Allow some Settings lists pack toll points with the selected vehicle's published
price and the kilometre distance around that toll
(`features/allow_some_toll_list.feature`). Distance around the toll is **not**
the length of the toll road. It is the extra kilometres of leaving the toll
and rejoining after the toll point, minus travelling the toll between those
same two points. The two points come from official pack geometry: the first
and last vertices of exactly one open centreline `path`, otherwise the first
and last of two or more linked pack positions. Both lengths are in-app
Valhalla routes for the selected vehicle (allow tolls, then avoid tolls).
Valhalla may travel those two points in either order so the on-toll route
follows the pack centreline. If Avoid all stays on the toll, the around
route excludes that pack corridor so Valhalla can leave and rejoin.
A single gantry, centroid, closed outline, approximate map point, stub route,
blocked route, a corridor Valhalla cannot leave, or an avoid-toll route that
is not longer than the on-toll route shows **Unavailable**. Missing class
amounts also show **Unavailable**. With `ff_individual_toll_selection`, the driver can allow or disallow each road
under Allow some; see `docs/individual-toll-selection.md`. This pack supplies:

- Road identity + map positions (OSM gantries / corridors)
- Published toll amounts by vehicle class (+ peak/off-peak where Linkt publishes)
- Operator admin/extras (video matching, invoice, demand notice, …) with provenance
- Hooks for optional **vehicle electronic toll tag serial** (non-empty = tagged rates; empty = video matching)

## Coverage (v0.1.1 seed)

All **Queensland** toll roads in one pack (TMR + Wikipedia inventory):

- Gateway Motorway, Logan Motorway, CLEM7, Go Between Bridge, Legacy Way,
  AirportlinkM7, **Toowoomba Bypass**

NSW / VIC roads expand later **in this same pack** (not new pack ids).

## Schema (JSON envelope)

Top-level:

| Field | Meaning |
| --- | --- |
| `manifest` | region=`AU`, pack=`au-toll-roads`, version, schemaVersion, currency, disclaimer, sources[] |
| `operators[]` | id, name, payment, adminFees[] |
| `roads[]` | id, name, state, operatorId, positions[], tollPoints[] |

Every fee / admin fee carries `source{name,url,retrievedAt}` (required). Prefer
`null` / omit over inventing. Amounts are AUD; `includesGst` when known.

### Fee types

- `toll` — road/toll-point charge (`vehicleClass`, `period`: `all_day` \| `peak` \| `off_peak`)
- Operator `adminFees[].type`: `video_matching`, `toll_invoice_user_admin`,
  `demand_notice_admin`, `retail_service`, `manual_top_up`,
  `requested_paper_statement`, `direct_debit_return`, `tag_non_return`,
  `overdue_interest` (ratePercent)

Video matching `appliesWhen`: `electronic_tag_not_detected`. AirportlinkM7 uses
`unit: per_trip` via operator fee `exceptions`.

### Vehicle electronic toll tag serial (ATNA-132)

Domain: `Vehicle.electronicTollTagSerial` only (nullable; blank → null). **No
separate boolean** — presence of a non-blank serial = has tag (tagged rates);
empty / absent = no tag (video-matching rates). Room v4 migrates away from the
v3 `hasElectronicTollTag` boolean. Vehicles edit collects the serial behind
`ff_vehicle_electronic_toll_tag` (defaults ON). See
`features/vehicle_electronic_toll_tag.feature`.

## Local-first lifecycle

Same pattern as bridges / owned address packs:

- `loadActive()` — on-device only (bundled sample → disk cache); **never** networks
- `refresh(remote)` — HTTPS download **only** when remote version is newer
- Flag off → `NoOp` downloader (no remote refresh)

Upgrade path: publish a Release asset and point
`AuTollRoadsPack.DOWNLOAD_URL` at it (bootstrap remains `-sample` until then).

The client currently requests
`https://github.com/potsed/truckie/releases/download/toll-pack-v0.1.0/au-toll-roads-0.1.0.json`.
That Release asset is **not** published. The repo ships only the bootstrap
sample `app/src/main/assets/tolls/au_toll_roads.json` (`version: 0.1.1-sample`).
There is no `au-toll-roads-0.1.0.json` in the tree. Do not change the 404 URL
until a Release is approved.

## Sources (cite in pack rows)

**Toll amounts and admin/extras are public on operator websites** (Linkt for
Queensland). The pack mirrors those published schedules with
`source{name,url,retrievedAt}` on every fee — confirm live operator pages before
invoice-grade use (CPI updates annually).

- [Linkt Brisbane](https://www.linkt.com.au/brisbane) — **fee / pricing SoT** (tolls + video matching and other extras)
- [Linkt — Toll invoice and demand notice fees](https://www.linkt.com.au/legal/fees/toll-invoice-and-demand-notice-fees/brisbane) — invoice / demand notice admin amounts
- [TMR — Toll roads](https://www.tmr.qld.gov.au/business-industry/transport-sectors/toll-roads) — inventory / operators / free-flow policy
- [Wikipedia — Toll roads in Australia](https://en.wikipedia.org/wiki/Toll_roads_in_Australia) — national inventory + state price tables (QLD as of 1 July 2025 citing Linkt; useful cross-check / national expansion). Electronic-only free-flow context.
- [OpenStreetMap](https://www.openstreetmap.org/copyright) (ODbL) — gantry / corridor positions via Nominatim. Corridor `path` vertices are OSM carriageway centrelines retrieved 2026-12-24; they are not operator published lengths.

NHVR National Network Map is authoritative for networks/routing layers later —
not a downloadable national toll-fee CSV today.

## Disclaimer

Guidance only. Confirm live Linkt amounts before invoice-grade use. Roadside /
operator systems override this pack. Not a permit / not legal advice.

## Related

- Toll preferences Settings / Valhalla: `features/toll_preferences.feature`, `docs/feature-flags.md`
- Allow some toll list: `features/allow_some_toll_list.feature`
- Bridge pack pattern: `features/au_low_bridges_pack.feature`
