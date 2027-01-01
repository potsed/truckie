# Map-first home (Phase A)

Feature flags:

| Flag | Role | Default |
| --- | --- | --- |
| `ff_map_home` | Map + sheet | off (on in debug) |
| `ff_map_location_puck` | Blue my-location + follow/recenter (one animateCamera to default closer zoom, then bare follow enter) | off (on in debug) |
| `ff_idle_power_save` | Idle home balanced location, no infinite puck pulse, freeze route approach jitter, stop fused updates on pause/stop | **on** (defaults on) |
| `ff_map_heading_up` | Map-chrome orientation lock (like Recenter): course-up while following; off = north-up | off (on in debug) |
| `ff_stop_first_pullup` | Add daily pickup, drop-off and other stops without creating a route — [stop-first-pullup.md](./stop-first-pullup.md) | **on** (defaults on) |
| `ff_daily_start_end` | Default start and end from Settings, added as stops on the day's trip — [daily-start-end.md](./daily-start-end.md) | **on** (defaults on) |
| `ff_address_autocomplete` | Verified stops | off (on in debug) |
| `ff_route_start_end` | Create route requires verified **start** + **end** (same place = round trip) | off (on in debug) |
| `ff_navigate` | Navigate: in-app PathRouter path on MapLibre; optional post-route external handoff | off (on in debug) |
| `ff_navigate_location_pointer` | Navigate course/heading pointer (ATNA-147): MapLibre `RenderMode.GPS` + `gpsDrawable` while navigating; home keeps small blue puck | **on** (defaults on) |
| `ff_bridge_markers` | AU bridge markers on MapLibre home (downloadable pack + sample bootstrap) | off (on in debug) |
| `ff_map_controls_under_drawer` | Recenter + Navigation (orientation lock) attach to the map layer under the route drag sheet (ATNA-170) | **on** (defaults on) |

Gherkin: [`features/map_first_home.feature`](../features/map_first_home.feature), [`features/map_center_lock_follow.feature`](../features/map_center_lock_follow.feature), [`features/map_blue_dot_single_path.feature`](../features/map_blue_dot_single_path.feature), [`features/map_heading_up.feature`](../features/map_heading_up.feature), [`features/map_controls_under_drawer.feature`](../features/map_controls_under_drawer.feature), [`features/create_route_start_end.feature`](../features/create_route_start_end.feature), [`features/default_route_name.feature`](../features/default_route_name.feature), [`features/bridge_markers.feature`](../features/bridge_markers.feature), [`features/idle_power_save.feature`](../features/idle_power_save.feature).

## Screens

With `ff_stop_first_pullup` on, the home pull-up shows **Pickup**, **Drop-off**, **Other**, the address search and the day's stops. With `ff_daily_start_end` on, a default start and end from Settings are added to that trip as stops. See [stop-first-pullup.md](./stop-first-pullup.md) and [daily-start-end.md](./daily-start-end.md). Creating a named route stays on **Routes**.

| Surface | What ships |
| --- | --- |
| **Map home** | Full-bleed MapLibre map — **OpenFreeMap Liberty** street basemap; camera = **current location** via Fused Location; Brisbane AU fallback; stop markers via numbered style-image sprites + one GeoJSON symbol layer (ATNA-121); amber **bridge markers** (`ff_bridge_markers`) from versioned pack cache (sample asset seeds empty cache) via shared `MapStyleOverlayBind` (optional clearance label); route polyline via style line layer; overlay **z-order** (`ff_map_overlay_z_order`, ATNA-122) — LocationComponent blue puck topmost, then stops, route, bridges below via MapLibre native `addLayerAbove`; **Demo mode** (`ff_demo_mode`, ATNA-75) swaps to a read-only sample SEQ dataset via `AppDataSource` (same schema; DEMO MODE pill only — Jump FAB removed ATNA-67); pull-up sheet sized to **visible height** with scrollable stops + nav/IME insets; blue **my-location puck** + follow/Recenter when flagged; **orientation lock** (`ff_map_heading_up`) — Recenter and lock share one primary-circle FAB treatment (`MapChromeIconControls`; glyph only differs); **map controls under drawer** (`ff_map_controls_under_drawer`, ATNA-170) — Recenter + Navigation compose as map-layer chrome so the sheet paints over them |
| **Route drag sheet** | Peek / half / full — Material3 elevated surface, large top radius, drag handle; nested-scroll fling settles via AnchoredDraggable `flingBehavior` ([`features/route_sheet_snap_settle.feature`](../features/route_sheet_snap_settle.feature)) |
| **Create route** | Headline; name defaults to `d MMM yyyy - Route [L]` (A/B/C… by count on chosen date; follows date until typed; never overwrites a typed name — [`features/default_route_name.feature`](../features/default_route_name.feature)); **Start** + **End** verified autocomplete when `ff_route_start_end` is on; round-trip checkbox (same place OK); Today / Tomorrow / Pick a date (Material3 date picker; chosen day, never today+7 — [`features/route_date_picker.feature`](../features/route_date_picker.feature)) |
| **Navigate** | When `ff_navigate` is on and the active route has start+end: **Navigate** uses a PathRouter path **in-app** (stub until live Valhalla) on the **same** MapLibre map. With `ff_navigate_reuse_computed_route` (ATNA-135, on by default), reuses the home/Optimise constrained geometry instead of recalculating/redrawing from scratch. With `ff_navigate_location_pointer` (ATNA-147, on by default), location uses a MapLibre GPS course/heading **pointer** (not a large blue puck matching home). Optional Settings handoff app launches from the verified stop sequence **immediately** on Navigate (ATNA-148) while the constrained path draws in parallel — never replaces PathRouter. With `ff_google_maps_route_handoff` (ATNA-134, on by default) and Google Maps selected, handoff sends **start + ordered intermediate stops + end** via Maps Directions |
| **Add/find stops** | Search + pickup/load \| drop-off/unload chips; verified autocomplete when flagged |
| **Stop list + sheet heading** | Numbered timeline; drawer heading is **route name only** (endpoints stay in the sheet body); CabView vehicle limit pill stays beside the heading |
| **Routes (menu)** | When `ff_view_cancel_routes` is on: overflow **Routes** lists saved/planned routes (name, date, start–end, stops, vehicle); open sets active; cancel/delete with confirm — [view-cancel-routes.md](./view-cancel-routes.md) |

Hosted in **MainActivity** Compose **NavHost** only. Map home suppresses global TopAppBar + bottom NavigationBar.

## Domain

`Route` → verified `start` + `end` (same place = round trip) → `RouteStop[]` with `StopKind.PICKUP_LOAD` \| `DROP_OFF_UNLOAD` (`:core-trips` `RouteSession`).

## Truck routing preferences (Navigate / PathRouter)

Aligned with architecture-plan §3 Navigate + Phase A/D. Custom Model / path request
shape is recorded by the stub; **live** Valhalla + bridge/weight packs = Phase D.

- **Route calculation always in-app** on this MapLibre map (never replace with an external nav app)
- Hard constraints: low bridges (`max_height`), weight limits (`max_weight`), toll preference
- Soft residential: prefer non-residential **through-routes**; when a residential delivery
  needs residential roads, keep exposure to **only what is required** to reach the stop
  (minimise penetration — never hard-block delivery access)
- Among safe tours: most **cost-effective and efficient** — Fastest / Cheapest (`optimize`)
- Settings installed-nav app = **post-route handoff only** (stop sequence from the active route; launched eagerly on Navigate while the constrained path draws — ATNA-148)

## Settings

Preference key: `navigation_app_package` (SharedPreferences `truckie_settings`).

| Value | Meaning |
| --- | --- |
| `com.truckie1.in_app` (default) | Stay on Truckie MapLibre after PathRouter calculates |
| `<installed package>` | Optional **post-route** handoff to that app. Google Maps (preferred when installed) gets **start + ordered stops + end** when `ff_google_maps_route_handoff` is on (eager launch — does not wait for PathRouter Ready); other apps stay destination-only |

## Related

Verified addresses: [verified-address-autocomplete.md](./verified-address-autocomplete.md). Feature flags: [feature-flags.md](./feature-flags.md).

## Out of scope (later phases)

Full bridge/weight packs depth (Phase D), toll UX (Phase E), load optimisation, vehicle depth (Phase C), Android Auto. Live PathRouter is Valhalla (`docs/valhalla-live.md`).
