# Live Valhalla (select-user)

Truckie routes **in-app** via [PathRouter](../core-routing/src/main/kotlin/com/truckie1/routing/PathRouter.kt).
Road-following Navigate / Optimise / Create-route polylines use **Valhalla truck costing**
([LiveValhallaPathRouter](../core-routing/src/main/kotlin/com/truckie1/routing/LiveValhallaPathRouter.kt)).

## Interim vs long-term host

| Phase | Host | Credentials |
| --- | --- | --- |
| **Interim dogfood (default)** | FOSSGIS public Valhalla — `https://valhalla1.openstreetmap.de` (planet tiles **include AU**) | none |
| **Optional key interim** | [Simple Routing](https://www.simplerouting.io/hosted-valhalla/) | `VALHALLA_API_KEY` (Bearer). Free tier is **NA/EU** — not AU |
| **Long-term / offline** | Self-hosted Valhalla — [`infra/oci-valhalla/`](../infra/oci-valhalla/) (OCI Free Tier) or local compose; on-device tiles later | `VALHALLA_BASE_URL` only; clear API key |

Same Valhalla HTTP `/route` (and Optimise `/optimized_route`) body either way —
swap base URL, drop Bearer when self-hosting.

> **AU coverage:** FOSSGIS public interim works for Brisbane dogfood today (community
> host — no SLA). Simple Routing free tier returns *no suitable edges* for AU.
> Permanent select-user: deploy **QLD/SEQ** tiles via `VALHALLA_BASE_URL`
> ([`oci-valhalla-runbook.md`](./oci-valhalla-runbook.md)).

## Intended select-user path

| Piece | Requirement |
| --- | --- |
| Flag | `ff_valhalla_live` **on** (debug dogfood enables it) |
| Optimise | `ff_valhalla_optimized` **on** in debug — native `/optimized_route` |
| Async I/O | `ff_async_routing_io` **on** (defaults on) |
| Default interim | No secrets → FOSSGIS `https://valhalla1.openstreetmap.de` |
| Optional key | Non-blank `VALHALLA_API_KEY` → Simple Routing base (NA/EU) |
| Long-term | Non-blank `VALHALLA_BASE_URL` serving `/route` (+ `/optimized_route`); clear API key |
| Costing | `costing: truck` + height/width/length/weight from vehicle Custom Model; toll mode via `use_tolls` / `toll_booth_penalty` / `exclude_cash_only_tolls` when `ff_tolls` (ATNA-7) |

Factory: `ValhallaPathRouterFactory.create(liveEnabled, baseUrl, apiKey)`.
App wiring: `TruckieApp.pathRouter()` uses Valhalla live or stub only.
`TruckieApp.routeOptimizer` prefers `/optimized_route` when
`ff_valhalla_optimized` + live Valhalla (ATNA-124).

## Optimise: native `/optimized_route` (ATNA-124)

When `ff_valhalla_optimized` is on and live Valhalla is active, Optimise issues
**one** `POST {base}/optimized_route` with:

- `locations` = start + intermediate stops + end (start/end fixed; middles reorder)
- `costing: truck` + vehicle dims in `costing_options.truck` (height = effective
  clearance including system buffer)
- `exclude_polygons` for pack **under-passage** bridges the active vehicle cannot
  clear (height + buffer) when `ff_bridge_passage` is on — **budgeted** via
  [ValhallaExcludePolygons] (corridor + circumference ≤ 10 km total; FOSSGIS
  error 167 otherwise). Over-deck and stop-access bridges are never excluded.
- shape = polyline **precision 6** (same decoder as `/route`)

Response `trip.locations[].original_index` maps back to input stop order.
Requires **≥ 4** locations (Valhalla API). Soft dogfood cap: **25** locations
(`OptimizedTourRouter.PRACTICAL_MAX_LOCATIONS`).

**Live path (ATNA-127):** when `ff_valhalla_optimized` + live OptimizedTourRouter
are set, Optimise uses **only** `/optimized_route` — no client geographic /
N× `/route` dual. Valhalla visit order is persisted (demo pins renumber). If the
returned shape still under-passes an uncleared bridge, order is kept and
geometry is recomposed with PathRouter + PathBlockDetour. If `/optimized_route`
is blocked (after one no-exclude retry), Optimise returns Blocked.

**Degraded path:** PathRouter geographic tour (`ff_geographic_tour_order` +
per-leg `/route`) only when the live optimized client is absent (stub / flag off).

Gherkin: `features/valhalla_optimized_route.feature` (ATNA-124 / ATNA-125 / ATNA-127).

**Residual risks (FOSSGIS public interim):** community fair-use / rate limits;
optimized matrix cost grows with location count; prefer OCI self-host for
permanent select-user.

## Configure FOSSGIS interim (default dogfood)

Nothing required beyond `ff_valhalla_live` on (debug seeds it). Rebuild/install
debug APK — Create / Optimise / Navigate share one PathRouter against FOSSGIS.
Debug also seeds `ff_valhalla_optimized` so Optimise uses `/optimized_route`.

## Configure hosted Simple Routing (optional)

Any one of (priority: Gradle property → env → `secrets.properties`):

1. `secrets.properties` (gitignored; copy from `secrets.properties.example`):
   ```
   VALHALLA_API_KEY=your_simplerouting_key_here
   ```
2. Env: `TRUCKIE_VALHALLA_API_KEY=…`
3. Gradle: `-Ptruckie.valhalla.apiKey=…`

```bash
./gradlew :app:assembleDebug \
  -Ptruckie.valhalla.apiKey="$TRUCKIE_VALHALLA_API_KEY"
```

**Do not use Simple Routing free tier for AU dogfood** — use FOSSGIS default or OCI.

## Swap to self-hosted / OCI Free Tier (ATNA-9)

1. Deploy [`infra/oci-valhalla/`](../infra/oci-valhalla/) (Terraform + `import-qld-seq.sh`)
   or local compose — see [`oci-valhalla-runbook.md`](./oci-valhalla-runbook.md).
   SEQ (QLD-first) tiles are the Free Tier default; full AU is a next step.
2. Set base URL (any one; priority Gradle → env → `secrets.properties` → `local.properties`):
   - `truckie.valhalla.baseUrl=https://<host>`
   - `TRUCKIE_VALHALLA_BASE_URL=https://<host>`
   - `VALHALLA_BASE_URL=…` in `secrets.properties` or `local.properties`
3. **Clear** `VALHALLA_API_KEY` / `TRUCKIE_VALHALLA_API_KEY`.
4. Rebuild with `ff_valhalla_live` on — same `LiveValhallaPathRouter`.

See `ValhallaLiveCatalog.selfHostedSwapSteps()` and `OciValhallaHostCatalog`.

## Degraded stub

When `ff_valhalla_live` or `ff_async_routing_io` is **off**, Navigate / map
polyline use **stub** PathRouter (straight / colinear interpolate — **not** road
network). Settings, Optimise summary, and the home route sheet label this as
**degraded stub** (`ValhallaLiveCatalog.routingGeometryStatus` /
`homeSheetDegradedNotice`).

## Related

- `features/route_follow_roads.feature`
- `features/valhalla_optimized_route.feature`
- `features/oci_valhalla_host.feature`
- `docs/feature-flags.md` (`ff_valhalla_live`, `ff_valhalla_optimized`)
- `docs/oci-valhalla-runbook.md` (create/apply/destroy + dogfood curl)
- `docs/valhalla-self-host-notes.md`
- `infra/oci-valhalla/`
- `secrets.properties.example`
