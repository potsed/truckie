# Feature flags

Facade: `:core-flags` (`FeatureFlags` / `LocalFeatureFlags`).

**Durable prefs (ATNA-93):** flag overrides (including Demo mode and heading-up)
persist through one Preferences DataStore path —
`FeatureFlagStore` / `DataStoreFeatureFlagStore` (`truckie_feature_flags`) —
bound via `FeatureFlagPersistence.bind`. `LocalFeatureFlags.setEnabled` is the
only write-through; `seedIfAbsent` fills debug / structural defaults in memory
without writing the store and never overwrites a persisted override (including
persisted `false`). Production defaults stay **off** until seeded or toggled.
See `features/feature_flag_persist.feature`.

Production defaults are **off** until explicitly enabled for dogfood or release.

Presentation stack: **Jetpack Compose Material3** (see `features/compose_ui.feature`). Not a product toggle —
XML screen layouts were removed; do not add new AppCompat/XML screens.

| Flag key | Gates | Default |
| --- | --- | --- |
| `ff_vehicle_profiles` | Vehicle profile list/edit (Room by rego), Home active summary | off (on in debug) |
| `ff_multi_stop` | Trip stops list (reorder / add / delete), Home Plan trip entry | off (on in debug) |
| `ff_stop_crud` | Stop CRUD (ATNA-130): add / list / view / edit / delete on map-home sheet + Plan Trip; verified G-NAF autocomplete; demo structural writes blocked | **on** (defaults on; on in debug) |
| `ff_stop_cargo` | Cargo H/W/L/mass pick-up/drop-off on stops; on-board clearance | off (on in debug) |
| `ff_bridge_safe_routing` | Height/weight-aware truck routing model routing (future). Legacy `SafeRouteSelector` deleted (ATNA-92) — production clearance/mass path is MultiStopTourComposer + PathRouter | off |
| `ff_route_optimize` | Optimize for this vehicle — Fastest / Cheapest among safe PathRouter tours (multi-stop stop-order; Trip stops UI) | off (on in debug) |
| `ff_geographic_tour_order` | Geographic tour stop order (ATNA-120): Optimise anchors start+end and permutes only intermediate stops via PathRouter (Valhalla) legs — closer-first / shortest feasible under bridge/weight/toll; avoids city zig-zag. Demo seed is geographic (read-only cannot persist Optimise reorder) | **on** (defaults on; on in debug) |
| `ff_valhalla_live` | Live Valhalla PathRouter (ATNA-113 / ATNA-9 / ATNA-123): road-network polylines with **truck costing**. **Interim dogfood (default):** FOSSGIS public Valhalla (AU, no key). **Optional:** Simple Routing via `VALHALLA_API_KEY` (NA/EU free tier — not AU). **Self-host:** `VALHALLA_BASE_URL` → OCI Free Tier / compose ([`infra/oci-valhalla/`](../infra/oci-valhalla/), [`oci-valhalla-runbook.md`](./oci-valhalla-runbook.md)); clear API key. See `docs/valhalla-live.md` | off (on in debug) |
| `ff_valhalla_optimized` | Valhalla native Optimise (ATNA-124): one `/optimized_route` (truck costing; start/end fixed; intermediates reordered on the road network; polyline6) instead of geographicTourOrder + N× `/route`. Requires live Valhalla; falls back to PathRouter tour when unavailable. See `docs/valhalla-live.md`, `features/valhalla_optimized_route.feature` | off (on in debug) |
| `ff_path_block_detour` | Alternate around geographic path blocks via PathRouter (ATNA-102): live Valhalla truck costing / exclude polygons; never erase the tour polyline; stub only for tests / missing credentials | **on** (defaults on) |
| `ff_tolls` | Toll preferences Settings (ATNA-7): Avoid all / Allow some / Allow all; Valhalla truck `use_tolls` (+ booth penalty / cash-only) on Navigate + Optimise when live. Allow some also lists pack tolls with the selected vehicle price and extra km around the toll when `ff_au_toll_roads_pack` is on. Flag kept for later configs. See `features/allow_some_toll_list.feature` | **on** (defaults on; on in debug) |
| `ff_au_toll_roads_pack` | One national AU toll-roads JSON pack (ATNA-131): local-first roads + OSM positions and corridor centrelines + public Linkt/operator fees & admin extras (video matching); Allow-some list prices and distances. See `docs/au-toll-roads-pack.md` | **on** (defaults on; on in debug) |
| `ff_individual_toll_selection` | Checkboxes to allow or disallow individual toll roads under Allow some; persists choices and excludes disallowed roads from Valhalla routing. Requires `ff_tolls` and `ff_au_toll_roads_pack`. See `docs/individual-toll-selection.md` | **on** (defaults on; on in debug) |
| `ff_vehicle_electronic_toll_tag` | Vehicle e-TAG serial field (ATNA-132): optional `electronicTollTagSerial` on vehicle profile; empty = video-matching rates; non-empty = tagged rates. Room v4. Vehicles edit field gated by this flag. See `features/vehicle_electronic_toll_tag.feature` | **on** (defaults on; on in debug) |
| `ff_offline_maps` | Offline MapLibre pack manager (ATNA-95): OfflineManager + pack download UX + offline-capable style. **Off in production and debug** until that path ships — see `features/offline_maps.feature`, `OfflineMapsCatalog` | **off** (including debug) |
| `ff_android_auto` | Android Auto surfaces (ATNA-10 / ATNA-95): API 23+ gate via `AndroidAutoGate`; scaffold MessageTemplate today; **NavigationTemplate** + clear next destination required before production enable — see `features/android_auto.feature`, `AndroidAutoCatalog`, `docs/play-console.md` | **off** (including debug) |
| `ff_nhvr_overlay` | NHVR / state restriction overlays (ATNA-11 / ATNA-43 / ATNA-95): National Network Map authority; cite sources; never invent geometries; roadside signs/permits override; not a substitute for bridge packs — see `features/nhvr_overlay.feature`, `NhvrOverlayCatalog` | **off** (including debug) |
| `ff_nav_chrome` | Material3 TopAppBar + bottom NavigationBar (Home, Plan trip, Vehicles, Settings) | off (on in debug) |
| `ff_map_home` | MapLibre map-first home + route/stop drag sheet (peek/half/full); nested-scroll fling settles via AnchoredDraggable flingBehavior | off (on in debug) |
| `ff_address_autocomplete` | Verified address autocomplete (Nominatim AU default) for map-home stops | off (on in debug) |
| `ff_gnaf_address_geocode` | G-NAF premise geocode (ATNA-108): unit/housenumber points from local G-NAF pack when OSM/Nominatim lacks them; never invents coords | off (on in debug) |
| `ff_map_location_puck` | Blue my-location puck on MapLibre (same Fused fix as camera; subtle LocationComponent pulse; follow mode + Recenter when panned) | off (on in debug) |
| `ff_route_start_end` | Create route requires verified start + end (same place = round trip) on the map-home sheet | off (on in debug) |
| `ff_navigate` | Navigate: PathRouter path always in-app on MapLibre; Settings may pick installed app for post-route handoff only | off (on in debug) |
| `ff_navigate_multi_stop` | Navigate multi-stop tour (ATNA-87): same ordered PathRouter / MultiStopTourComposer geometry as Optimise + map polyline via ActiveTourPath; start→end-only Navigate deleted | **on** (defaults on) |
| `ff_navigate_reuse_computed_route` | Navigate reuses already-computed constrained route (ATNA-135): prefer MapRoutePolylineSession Optimise / home-preview geometry via ActiveTourPath instead of full PathRouter recalculation / identical-point redraw. No new navigation stack. See `features/navigate_reuse_computed_route.feature` | **on** (defaults on; on in debug) |
| `ff_google_maps_route_handoff` | Google Maps multi-stop post-route handoff (ATNA-134 / ATNA-148): Settings-selected Google Maps opens Directions with **start + ordered intermediate stops + end** (`dir_action=navigate`) **immediately** from the verified stop sequence — does not wait on PathRouter / Valhalla; in-app constrained tour still draws on MapLibre in parallel. Never replaces in-app routing. See `features/google_maps_route_handoff.feature` | **on** (defaults on; on in debug) |
| `ff_navigate_location_pointer` | Navigate location course pointer (ATNA-147): while Navigate is active, MapLibre LocationComponent `RenderMode.GPS` + `gpsDrawable` course/heading indicator — not a large blue puck matching the home small puck. Home keeps small blue `NORMAL` puck. Native location/bearing only; no Annotation revival. See `features/navigate_location_pointer.feature` | **on** (defaults on; on in debug) |
| `ff_route_path_from_location` | Route path approach (ATNA-99): ActiveTourPath prepends PathRouter leg from fused current location → route start → ordered stops → end; without a fix falls back to start→stops→end | **on** (defaults on) |
| `ff_async_routing_io` | Async Valhalla + Nominatim I/O (ATNA-88 / P1-3): live PathRouter + Nominatim are suspend and hop off Compose main; sync-on-main live HTTP deleted. Does **not** enable `ff_valhalla_live` | **on** (defaults on) |
| `ff_room_route_persist` | Room-persist active route + stops (ATNA-89 / P1-4): Real AppDataSource ActiveTour read/write through Room; demo stays isolated read-only in-memory; `exportSchema` + Migration 1→2; no main-thread Room allow | **on** (defaults on) |
| `ff_active_tour` | Single ActiveTourSession SoT (ATNA-86): map-home Route + Plan Trip / Optimise + demo; TripStop is a projection | **on** (defaults on) |
| `ff_bridge_markers` | Low-bridge markers on MapLibre home (Australia-first sample JSON asset; GeoJSON symbol layer + optional clearance label) | off (on in debug) |
| `ff_stop_markers` | Route stop markers on MapLibre home (ATNA-81 / ATNA-117 / ATNA-121): numbered pickup/drop-off style-image sprites + one symbol layer from active AppDataSource route; shares bridge GeoJSON / style lifecycle bind path | off (on in debug) |
| `ff_map_route_polyline` | Active route polyline on MapLibre home (ATNA-82 / ATNA-117): PathRouter / MultiStopTourComposer constrained geometry via shared style line layer with Navigate; Fastest + Cost Effective checkboxes both on by default (AND); stub geometry only when stub PathRouter is active | off (on in debug) |
| `ff_map_overlay_z_order` | Map overlay z-order (ATNA-122 + puck topmost): LocationComponent blue puck above stop symbols, route line next, bridges / other overlays below via MapLibre native `Style.addLayerAbove` / `addLayerBelow` (not Annotation zIndex). See `features/map_overlay_z_order.feature` | **on** (defaults on; on in debug) |
| `ff_map_controls_under_drawer` | Map-home Recenter + Navigation (orientation lock) attach to the map layer under the route drag sheet (ATNA-170). Compose Box draw order places those controls before the sheet Surface so the drawer paints over them. Sizes / spacing / styling unchanged. See `features/map_controls_under_drawer.feature` | **on** (defaults on; on in debug) |
| `ff_map_flat_2d` | Flat 2D map presentation (ATNA-133): TextureView MapView (no SurfaceView stack), camera pitch 0, hide OpenFreeMap Liberty `building-3d`, disable NavHost crossfade so Settings → Home remount and Navigate never flash a dual/3D map. No globe. See `features/map_flat_2d.feature` | **on** (defaults on; on in debug) |
| `ff_next_destination_display` | While navigating, show upcoming stop / end address (ATNA-83): compact optional phone chip; **must** show clearly on Android Auto when ATNA-10 lands. Human-driver first-class destination (not turn-only). No route overlay changes | off (on in debug) |
| `ff_verified_cbd_clearances` | Verified CBD sample clearances (ATNA-42): labels only for published road heights; unknown / not_applicable omit invented mocks | off (on in debug) |
| `ff_queensland_rail_clearances` | Queensland Rail SEQ road-under-rail clearances (ATNA-44): show published QR railbridges pack entries; off keeps BCC CBD samples only | off (on in debug) |
| `ff_w5_8_low_only` | W5-8 only for low / restricted clearances (ATNA-45): AU W5-8 diamond only when verified ≤ 4.6 m or QR published underbridge | off (on in debug) |
| `ff_tmr_structure_clearances` | TMR Structure Clearances in Queensland (ATNA-46): show published TMR spatial pack entries; off hides TMR rows only | off (on in debug) |
| `ff_bcc_road_height_restrictions` | BCC Road Height Restrictions GIS (ATNA-46): show Brisbane Open Data under-4.6 m local pack entries; off keeps curated CBD samples | off (on in debug) |
| `ff_vehicle_height_bridge_filter` | Home-map W5-8 conflicts only (ATNA-47): show low bridges where clearance &lt; vehicle height + system buffer; no usable height → show all low | off (on in debug) |
| `ff_bridge_passage` | Bridge over vs under (ATNA-48 / ATNA-73 / ATNA-94): model under/over/both/unknown from pack wire `passage` (no CBD id-name heuristics); shared `BridgePassagePolicy` blocks under-paths only (OK to drive over deck); intentional stop proximity to a low structure is allowed (delivery — demo Wynnum/Colina); mid-path conflicts retry via `ff_path_block_detour` / PathRouter (never blank polyline); home-map uses `BridgeVisibilityPipeline` | off (on in debug) |
| `ff_demo_mode` | Demo mode (ATNA-56 / ATNA-75) — Settings toggle selects the demo `AppDataSource` (same Vehicle/Route/TripStop schema; read-only sample SEQ run). Real data stays in the real store. Floating **DEMO MODE** pill is the only in-app demo label; dataset copy is neutral. Jump FAB + residual helpers removed (ATNA-67 / ATNA-92) | **off** (including debug — Settings opt-in only) |
| `ff_map_heading_up` | Orient map to driving direction — map-chrome lock control (like Recenter); while following, MapLibre `TRACKING_GPS` course-up (off = north-up `TRACKING`) | off (on in debug) |
| `ff_map_street_labels` | Prefer street/road name labels over POI clutter on OpenFreeMap Liberty (ATNA-78): runtime visibility + minzoom tweaks; same OSS style URL | off (on in debug) |
| `ff_au_low_bridges_pack` | Consume public AU low-bridges JSON pack (ATNA-50 / ATNA-198) local-first from GitHub Release `v0.3.0` when newer; bundled sample only if download fails | **on** (defaults on; on in debug) |
| `ff_owned_address_pack` | Owned AU address pack SoT (ATNA-109 / ATNA-111 / ATNA-115 / ATNA-146): **G-NAF-only** local-first JSON (AU national bootstrap sample → **full** per-state `.json.gz` Release assets ACT–WA); one pack/search path. Nominatim = typeahead until G-NAF resolves. See `docs/owned-address-pack.md` | **on** (defaults on; on in debug) |
| `ff_settings_pages` | Multi-page Settings: Trip Settings, Packs, Advanced and Legal open their own pages. Off shows the same controls on one page. See `docs/settings-layout.md` | **on** (defaults on) |
| `ff_settings_disclaimer` | Settings safety disclaimer (ATNA-96): not a permit; roadside signs override packs; verify with NHVR / road authorities; on-board weight is guidance only (not a hard lock). Play / select-user | **on** (defaults on) |
| `ff_licenses_page` | Settings → Licenses (ATNA-116 / ATNA-197): curated attribution-only inventory from `assets/licenses/third_party.json` (name, copyright, licence, link); OSM/OFM also on map | **on** (defaults on) |
| `ff_pack_download_terms` | After a pack download: one short acknowledgment, shown once, pointing to one Legal obligations list of every pack source's terms. Later pack or tile downloads do not show another popup. Licenses stay attribution-only. See `docs/pack-download-terms.md`, `features/pack_download_terms.feature` | **on** (defaults on) |
| `ff_cabview_redesign` | CabView Stitch redesign (ATNA-149): navy/amber cab-mount UI, Plus Jakarta Sans + Inter, Map home / Navigate / Settings restyle, dismissible legal bridge notice, commentary-free chrome. Flag off restores previous Material look. See `docs/cabview-redesign.md` | **off** (on in debug; seed in prod once approved) |
| `ff_view_cancel_routes` | View and cancel routes (ATNA-161): app-menu Routes entry + list (name, date, start–end, stops count, vehicle); open sets active; cancel/delete with confirm (including active). Room keeps saved-routes library. See `docs/view-cancel-routes.md`, `features/view_cancel_routes.feature` | **on** (defaults on; on in debug) |
| `ff_jank_stats` | Optional JankStats window listener (Project Butter): Logcat frame jank for dogfood / Perfetto. See `docs/project-butter.md` | **off** (including debug) |
| `ff_shared_address_sqlite` | Project Butter: one shared on-device `AddressPackSqliteStore` for WorkManager G-NAF import + autocomplete UI (no open-per-factory churn). See `docs/project-butter.md`, `features/butter_address_pack_fts.feature` | **on** (defaults on) |
| `ff_address_pack_fts` | Project Butter: FTS5 index for G-NAF address suggest (replaces `LIKE '%token%'` full scans). Flag off keeps legacy LIKE. See `docs/project-butter.md`, `features/butter_address_pack_fts.feature` | **on** (defaults on) |
| `ff_address_pack_import_throttle` | Project Butter: pause/slow G-NAF pack import while the driver interacts (map pan, drawer drag, address typing) or on battery saver / ≤15% battery unless charging. Yields only between packs / at SQLite checkpoints — never inside `insertBatch`. Flag off keeps background priority only. See `docs/project-butter.md`, `features/butter_import_throttle.feature` | **on** (defaults on) |
| `ff_nearest_address_pack_only` | Download covering / nearby G-NAF state packs only (ATNA-176): cold start selects packs covering last-known location (Brisbane default) plus neighbours within **250 km** (typical day travel 250–500 km). Other states via Settings / missing-pack prompt. Flag off → all eight AU packs. See `features/nearest_address_pack_only.feature` | **on** (defaults on) |
| `ff_pack_atomic_install` | Atomic stage+replace + header/schema verify before promoting on-disk address, bridge, and toll packs (ATNA-187): write `.tmp`, verify (SQLite header / JSON parse / schema+version), rename; keep previous pack on failure. See `features/pack_atomic_install.feature` | **on** (defaults on) |
| `ff_pack_ready_complete` | Pack ready-only-when-complete (ATNA-187): Installed/Done need every planned state’s SQLite `state_meta`; unreadable manifest ≠ missing; small-slice import failure → Failed. See `features/pack_ready_complete.feature`, `docs/pack-ready-complete.md` | **on** (defaults on) |
| `ff_pack_free_space` | Free-space gate before large pack downloads (ATNA-187): usable bytes ≥ **1.3×** expected size. See `features/pack_free_space.feature`, `docs/pack-free-space.md` | **on** (defaults on) |
| `ff_pack_update_schedule` | Global scheduled pack update checks (ATNA-187): one Daily/Weekly/Monthly WorkManager job (default **Monthly**, no Off) + unmetered-only default on for bridge/toll/address. See `features/pack_update_schedule.feature`, `docs/pack-update-schedule.md` | **on** (defaults on) |
| `ff_tiled_address_packs` | Tiled G-NAF packs (ATNA-196): first install downloads ~50 km tiles in a **250 km** radius; route / pan / missing-tile prompt fetch more. Download then upsert into the same SQLite index. Imported tiles are searchable G-NAF coverage even when `state_meta` is empty. Catalog miss or flag off keeps whole-state packs. See `docs/tiled-address-packs.md` | **on** (defaults on) |
| `ff_bounded_viewport_address_tiles` | Wide map viewport tile cap: zooming out or panning a view wider than **250 km** does not enqueue G-NAF tiles. Nearby pan, route create, travel, and a missing verified address still request tiles. First-run stays the 250 km disk. See `features/bounded_viewport_address_tiles.feature`, `docs/tiled-address-packs.md` | **on** (defaults on) |
| `ff_address_pack_download_notice` | G-NAF source, personal use, and required G-NAF EULA / CC BY 4.0 terms stay on the one Legal obligations list. Address pack and tile downloads do not show a separate notice card. See `features/address_pack_download_notice.feature` | **on** (defaults on) |
| `ff_idle_power_save` | Idle map power save: balanced fused location on idle home, high accuracy only while Navigate or driving, no infinite home-puck pulse, freeze route approach against ~1 m GPS jitter, stop fused updates on pause/stop. See `features/idle_power_save.feature` | **on** (defaults on) |
| `ff_cancel_pack_downloads` | Cancel an in-progress pack download: one Cancel control for address tiles, address state packs, bridges, tolls, and the Downloading Data Packs pill. Finished packs stay installed. See `features/cancel_pack_downloads.feature` | **on** (defaults on) |
| `ff_vehicle_definition_fields` | Vehicle definition fields: kerb weight, optional tare, GVM, optional GCM, optional sundries allowance, and optional fluid capacities in the collapsed advanced section. The legal baseline is kerb weight with full fuel and fluids, plus sundries. Calculated ready-to-work weight, legal cargo, and licence class. Removes the Mass (t) input. Saved `massT` and tare values stay. Existing vehicles are not given an invented kerb weight. Flag off restores the previous form. See `docs/vehicle-definition-fields.md`, `features/vehicle_definition_fields.feature` | **on** (defaults on) |
| `ff_manufacturer_fluid_data` | Fill empty fluid fields in the vehicle definition form from bundled manufacturer data with source links. Requires `ff_vehicle_definition_fields`. Preserves driver edits. Flag off keeps manual entry. See `docs/vehicle-definition-fields.md`, `features/manufacturer_fluid_data.feature` | **on** (defaults on) |
| `ff_hide_address_suggestions_after_selection` | Hide address suggestions in every address lookup field after selecting an address. Retain the selected address and resume suggestions when the driver edits the field. Flag off restores the previous behaviour. See `docs/verified-address-autocomplete.md`, `features/hide_address_suggestions_after_selection.feature` | **on** (defaults on) |
| `ff_generic_vehicle_information` | Generic vehicle information across manufacturers. Model includes variant and model-year details; fluid lookup recognizes these details. Flag off keeps previous fluid matching and preserves migrated data. See `docs/vehicle-definition-fields.md`, `features/generic_vehicle_information.feature` | **on** (defaults on) |
| `ff_stop_first_pullup` | Home pull-up for adding daily pickup, drop-off and other stops. Choosing Other lists Refuel, Break, and Vehicle Maintenance. Adding a stop does not create a route. A route is created only when the driver chooses Create route. Flag off restores the previous pull-up. See `docs/stop-first-pullup.md`, `features/stop_first_pullup.feature` | **on** (defaults on) |
| `ff_daily_start_end` | Default start and end chosen in Settings, added as stops on the day's trip. Same place is a round trip, or start and end can differ. The trip pull-up does not offer Start, End or Round trip. Requires `ff_stop_first_pullup`. Flag off restores daily stops without start or end. See `docs/daily-start-end.md`, `features/daily_start_end.feature` | **on** (defaults on) |

## Architecture (not a separate ship toggle)

Map-home / RootNav / MapLibre orchestration (ATNA-90 / P1-5) is a structural split
gated by existing `ff_map_home` (and related map flags). Domain lives in
`MapHomeController`; `MapLibreHost` is a thin command executor with
`MapLibreBindSnapshot`; route sheet + RootNav destinations are modular files.
See `features/map_home_orchestration.feature`. Live routing is Valhalla only
(`docs/valhalla-live.md`; self-host notes in `docs/valhalla-self-host-notes.md`).

## Deferred Phase G / overlay flags (ATNA-95)

These keys exist so dogfood and select-user work can contract behaviour **before**
enablement. Catalogs encode the contracts; Gherkin lives under `features/`.
**Do not** auto-enable them in `TruckieApp` debug dogfood.

| Flag | Catalog | Gherkin | Notes |
| --- | --- | --- | --- |
| `ff_offline_maps` | `OfflineMapsCatalog` | `features/offline_maps.feature` | Product pack surface = flag **and** engine OfflineManager available. Native engine reports unavailable until OfflineManager lands; JVM stub may register packs for tests. |
| `ff_android_auto` | `AndroidAutoCatalog` / `AndroidAutoGate` | `features/android_auto.feature` | Flag + API ≥ 23. Keep phone screen-on while navigating; phone may blank when Auto connected. Next destination must show clearly on Auto (ATNA-83 → ATNA-10). |
| `ff_nhvr_overlay` | `NhvrOverlayCatalog` | `features/nhvr_overlay.feature` | Overlay guidance only (not a permit). Distinct from `ff_bridge_markers` / AU low-bridges packs. |

## Rules

1. UI and navigation entry points must check the flag before exposing capability.
2. Unit tests assert gated behavior when flags flip.
3. Android Auto additionally requires `Build.VERSION.SDK_INT >= 23` (`AndroidAutoGate` /
   `AndroidAutoCatalog`). Keep `ff_android_auto` off until NavigationTemplate + Auto
   next-destination land (ATNA-10).
4. Cargo fields and on-board clearance require both `ff_multi_stop` and `ff_stop_cargo`.
5. Route optimize (`ff_route_optimize`) hard-filters by effective clearance (height + buffer) and
   on-board operating mass vs GVM / route max weight. Multi-stop tours compose PathRouter legs
   (`MultiStopTourComposer`); under-passage low bridges hard-block when `ff_bridge_passage` is on
   (over deck OK). With `ff_geographic_tour_order` (defaults on, ATNA-120), Optimise anchors
   route start and end and permutes only intermediate stops — geographic tour / closer-first
   under constraints (not raw zig-zag). **Navigate and Optimise share one app-owned `PathRouter`** from
   `ValhallaPathRouterFactory` (`TruckieApp.pathRouter()`). With `ff_navigate_multi_stop`
   (defaults on, ATNA-87), Navigate uses `ActiveTourPath` + ordered composer legs — the same
   geometry as Optimise + map polyline; start→end-only Navigate is deleted. With
   `ff_route_path_from_location` (defaults on, ATNA-99), that geometry prepends a PathRouter
   approach from the fused current location to route start (then stops → end); without a fix
   it falls back to start→stops→end.    Pack bridges map into the composer when
   `ff_bridge_passage` is on. With `ff_path_block_detour` (defaults on, ATNA-102),
   geographic blocks retry via the same PathRouter (live Valhalla truck costing /
   exclude polygons preferred) — never erase the tour line. Live HTTP when
   `ff_async_routing_io` (defaults on) **and** `ff_valhalla_live` (FOSSGIS
   public interim by default, or `VALHALLA_BASE_URL` / API key);
   otherwise stub (degraded / tests). Live PathRouter / Nominatim are suspend and
   never called from Compose `remember` (ATNA-88). See `docs/valhalla-live.md`. With `ff_room_route_persist`
   (defaults on, ATNA-89), Real ActiveTour persists routes/stops via Room (`RoomActiveTour`);
   demo stays read-only in-memory; Migration 1→2 + `exportSchema`; production Room builder
   does not `allowMainThreadQueries`. With `ff_tolls` (defaults on, ATNA-7), Settings
   toll mode (Avoid all / Allow some / Allow all) drives Valhalla truck
   `use_tolls` via `TollPreferencePolicy`; flag-off stays allow-all passthrough.
   Allow some lists pack tolls (name, selected-vehicle price, extra km around
   the toll from in-app Valhalla) when `ff_au_toll_roads_pack` is also on —
   see `features/allow_some_toll_list.feature`.
   **Fastest** and **Cost Effective** are checkboxes (not radio), both on by
   default — AND selection via `TourOptimizeGoals` / `TourPathSelector`
   (prefer fast and cost-effective together).
6. Nav chrome (`ff_nav_chrome`) hosts Material3 `CenterAlignedTopAppBar` + bottom
   `NavigationBar` **once** on `MainActivity` around a Compose NavHost (global fixed
   chrome; content scrolls in between). Plan trip / Vehicles tabs still require
   `ff_multi_stop` / `ff_vehicle_profiles`. ATNA-74: NavHost-only — legacy redirect
   Activities deleted; `MainActivity` always hosts the shell.
7. Map home (`ff_map_home`) replaces list-first Home with MapLibre + route drag sheet
   inside the same NavHost. When off, list-first Home remains a NavHost destination
   only (no parallel Activity host).
8. Address autocomplete (`ff_address_autocomplete`) requires a verified suggestion
   (formatted label + lat/lng) when adding stops on the map-home sheet. Default
   provider is Nominatim with Australia `countrycodes=au` bias. Free-text-only
   unverified addresses are rejected while the flag is on. With `ff_stop_crud`
   (ATNA-130), Plan Trip Add / Edit stop also use the same verified G-NAF path;
   map-home list gains view/delete; View + Edit destinations open from the list.
   Demo structural CRUD stays blocked (`ReadOnlyActiveTour`).
9. Location puck (`ff_map_location_puck`) shows a blue MapLibre LocationComponent with a subtle pulse
   indicator at the driver's Fused Location fix and centres the camera on that same
   fix. Hidden when permission is denied or a fix is unavailable. With
   `ff_idle_power_save` (defaults on), idle home uses balanced fused updates, the
   infinite home pulse stays off, and high accuracy runs only while Navigate is
   active or GPS speed shows driving. Pause/stop unregisters the fused callback.
   Approach location for the drawn route ignores ~1 m GPS jitter. With `ff_map_home` +
   `ff_map_location_puck`, **follow mode** keeps the puck centred (camera tracks) until
   the driver pans away; a **Recenter** control then restores follow and resets zoom to
   the default closer zoom (`MapCameraDefaults.ZOOM`) via **one** `animateCamera`, then
   enters follow via a **bare** LocationComponent camera-mode set after syncing last
   location (no second zoom; avoids the 0ms timed `setCameraMode` overload that stuck
   tracking — ATNA-61 / ATNA-66). Steady follow leaves the camera to LocationComponent —
   no GPS `moveCamera`. ATNA-69: one [MapFollowReconcile] path owns puck push, follow
   enter/exit, heading sync, and Recenter (no competing SideEffect/GPS/AndroidView
   TRACKING enter paths).
10. Route start/end (`ff_route_start_end`) requires verified autocomplete suggestions for
    Create route start and end. Same place (or round-trip checkbox) is a valid round trip.
11. Navigate (`ff_navigate`) always calculates a PathRouter path in-app (stub until live Valhalla).
    With `ff_navigate_reuse_computed_route` (ATNA-135, defaults on), Navigate prefers the
    already-computed MapRoutePolylineSession Optimise / home-preview geometry via
    ActiveTourPath — no full tour recalculation or identical-point polyline redraw.
    with truck preferences (bridges, weight, tolls, soft non-residential through-routes with
    minimised residential penetration, Fastest/Cheapest among safe). Draws on the same
    MapLibre map. Settings key `navigation_app_package` defaults to `com.truckie1.in_app`;
    an installed nav app is optional **post-route** handoff only (eager launch from
    the verified stop sequence — ATNA-148 — while PathRouter still draws in-app).
    With `ff_navigate_location_pointer` (ATNA-147, defaults on), active Navigate uses
    LocationComponent `RenderMode.GPS` + `gpsDrawable` course/heading pointer — not a
    large blue puck matching the home small puck. Home keeps the small blue `NORMAL`
    puck. Native location/bearing only; no Annotation revival.
12e. Navigate location pointer (`ff_navigate_location_pointer`, ATNA-147): see rule 11.
12. Bridge markers (`ff_bridge_markers`) draw Australia-first bridges on the map-first home
    via a MapLibre **GeoJSONSource** + style **symbol** layer through shared
    [MapStyleOverlayBind] (same path as stop markers / route — ATNA-117; Annotation
    SymbolManager deleted). Long-term source is a **downloadable updatable pack**
    (`BridgePackRepository`: versioned cache + refresh). The baked-in
    `assets/bridges/au_sample_bridges.json` only **seeds** an empty cache (**local-first**:
    `loadActive` never networks; refresh downloads only when the remote version is newer).
    Demo samples sit on real Brisbane CBD crossings. Optional short clearance labels appear
    when `clearanceHeightM` is present (text-font **Noto Sans Regular** for OpenFreeMap
    Liberty — default Open Sans stack 404s and hides icons). Requires map home to be the
    active surface; does not change create-route or vehicle UI.
12b. Stop markers (`ff_stop_markers`, ATNA-81 / ATNA-117 / ATNA-121) plot active-route
    pickup/drop-off stops on the same MapLibre home via the **same** [MapStyleOverlayBind] /
    [MapLibreStyleLifecycle] path as bridges (shared GeoJSON / style-layer path — not a
    parallel stack). Stops come from [AppDataSource] (demo or real). **Numbered style-image
    sprites** (`Style.addImage` + one icon-only symbol layer — no textField, no Annotation).
    Distinct pickup/drop-off colours. Satellite peek is out of scope.
12c. Overlay z-order (`ff_map_overlay_z_order`, ATNA-122 + puck topmost): after bind,
    MapLibre native `Style.addLayerAbove` / `addLayerBelow` stack **LocationComponent
    blue puck topmost**, then **stops**, **route line**, **bridges / other layers below**
    (not Annotation zIndex). `MapLibreHost.applyOverlays` reconciles after LocationComponent
    mid-bind (lifts `mapbox-location-*-layer` above Truckie stops).
12c2. Map controls under drawer (`ff_map_controls_under_drawer`, ATNA-170): Recenter and
    Navigation (orientation lock) compose as **map-layer** chrome **before** the route
    drag sheet so the drawer paints over them. [MapChromeIconControls] sizes / spacing /
    styling unchanged; `followState.showsRecenter` reads stay in the map-controls leaf
    (Project Butter).
12d. Flat 2D presentation (`ff_map_flat_2d`, ATNA-133): TextureView MapView, pitch 0,
    hide Liberty `building-3d`, NavHost crossfade off — one map on Settings remount /
    Navigate (no dual SurfaceView / 3D flash).
13. Verified CBD clearances (`ff_verified_cbd_clearances`, ATNA-42) replace mock demo heights
    with BCC/QR/TMR-sourced road clearances (or omit height as unknown / not_applicable).
    When on, map labels show only `clearanceStatus=verified` heights. Pack meta cites sources
    + retrieval date. Full AU OSM/NHVR ingest remains ATNA-11.
14. Queensland Rail clearances (`ff_queensland_rail_clearances`, ATNA-44) show the 106 published
    SEQ road-under-rail rows from the QR railbridges page (source URL + retrieval date in pack
    meta). Coordinates come from that page’s location maps. When off, QR rows are hidden and
    BCC CBD samples remain. Bootstrap `0.5.0-sample` re-seeds older `-sample` caches without
    refetching on every load.
15. W5-8 low-only (`ff_w5_8_low_only`, ATNA-45): when on, only qualifying low bridges
    get the AU W5-8 symbol — verified height ≤ 4.6 m (`LowBridgeW58.LOW_CLEARANCE_MAX_M`,
    matching QR’s Low clearance &lt;4.6 m band) or QR published underbridges. Unknown /
    not_applicable / high open spans do not get W5-8 or invented heights. TMR/BCC GIS
    rows above 4.6 m stay in the pack for routing but do not get W5-8.
16. TMR Structure Clearances (`ff_tmr_structure_clearances`, ATNA-46) show published TMR
    spatial clearances from data.qld Structure Clearances (StateRoadInformation layers
    21/22; source URL + retrieval date in pack meta). When off, TMR rows are hidden.
17. BCC road height restrictions (`ff_bcc_road_height_restrictions`, ATNA-46) show Brisbane
    Open Data GIS/CSV under-4.6 m local rows. Curated CBD `-sample` river crossings remain
    when the flag is off. Bootstrap `0.8.0-sample` re-seeds older `-sample` caches.
    Physical roadside signs override digital packs; the clearance buffer covers pack lag
    versus signs as well as vehicle variance. NHVR national / other states = ATNA-43.
18. Vehicle-height bridge filter (`ff_vehicle_height_bridge_filter`, ATNA-47): when on
    and an active vehicle has a usable height, home-map W5-8 symbols show only
    conflicts (`clearance < vehicleHeight + ClearanceBuffer`). Keeps W5-8 low-only
    rules; never invents heights. No active vehicle / no usable height → show all
    low-pack markers (`show_all_low`) so CBD samples remain visible without an active vehicle.
19. Bridge passage (`ff_bridge_passage`, ATNA-48 / ATNA-94): pack JSON wire
    `passage` is SoT for under/over/both/unknown (CBD Story/Victoria/Captain Cook
    ids are not inferred). Height conflicts block driving **under** a restricted
    structure — OK to drive **over** the deck; avoidance is under-road only (never overpass carriageway). Bootstrap `0.8.0-sample`. Never
    invents clearances.
20. Demo mode (`ff_demo_mode`, ATNA-56 / ATNA-75) is a Settings switch that selects
    the demo [AppDataSource] (same Vehicle / Route / TripStop schema as real).
    [DualModeAppDataSource] swaps stores from the flag — no backup/restore /
    `ensureSeededIfDemo` paths. Demo stores are **read-only**. Dataset labels are
    neutral (e.g. "Airport run", "Rigid 3.5"); the only in-app demo label is the
    floating **DEMO MODE** pill. Sample content: DHL Boronia Rd depot, **7 stops**
    (Daniel dogfood list — Stapylton / Yatala / Luscombe / Eight Mile Plains /
    Wynnum; 2 pickup / 5 delivery; Cat deliver-by-2pm + Brandl pickup-before-4pm;
    174 Tingal Rd Wynnum beside QR Colina St / Berrima St 1.9 m underbridge),
    **3.5 m** vehicle. Jump FAB + residual helpers removed (ATNA-67 / ATNA-92).
    Defaults **off** in production **and** debug — Settings opt-in only
    (`DemoModeCatalog.ENABLED_BY_DEFAULT_IN_DEBUG = false`).
    **Persists** across process death via the shared [FeatureFlagStore] (ATNA-93) —
    same path as other flag overrides; no separate Demo prefs file.
21. Map heading-up (`ff_map_heading_up`) is a **map-chrome orientation lock** (same overlay
    pattern as Recenter — not a Settings switch). Requires `ff_map_home` +
    `ff_map_location_puck` follow. Locked → course-up (`TRACKING_GPS` + GPS puck);
    unlocked → north-up `TRACKING`. Free pan exits rotation; Recenter restores follow
    (and course-up when lock is on). While already following, orientation lock syncs
    modes via the same [MapFollowReconcile] path (does not exit follow or touch zoom).
    Lock state **persists** via [FeatureFlagStore] (ATNA-93); debug `seedIfAbsent`
    does not overwrite a persisted unlock.
22. Street labels (`ff_map_street_labels`, ATNA-78) keep the OpenFreeMap Liberty style
    URL and apply **runtime** layer visibility / minzoom tweaks after load: ensure
    `highway-name-major` / `highway-name-minor` are visible, lower minor-road name
    minzoom to 14, and hide `poi_transit` (bus stops) plus ranked POI label layers
    (`poi_r1` / `poi_r7` / `poi_r20`). No custom hosted style; OSS free-for-commercial.
23. Map route polyline (`ff_map_route_polyline`, ATNA-82 / ATNA-117) draws the constrained
    active route on MapLibre home via shared GeoJSON LineString + style line layer
    (`MapStyleOverlayBind` / `MapRoutePathStyle`) with Navigate. Geometry from PathRouter /
    MultiStopTourComposer only (optimised tour when cached; else AND tour select with
    Fastest + Cost Effective checkboxes both on). Same under-passage / weight / soft
    residential / over-deck OK / toll-when-flagged constraints as Optimize/Navigate.
    Stub geometry only when stub PathRouter is the active factory. No satellite peek.
24. Next destination display (`ff_next_destination_display`, ATNA-83) shows the upcoming
    stop address (or route end when no intermediate stops) while an in-app Navigate
    path is active. Truckie is for human drivers (not self-driving): destination is
    first-class alongside turn-by-turn. **Phone:** compact single-line optional chip
    (avoid clutter). **Android Auto (ATNA-10):** when Auto navigation lands, the next
    destination **must** show clearly on the car UI — document/contract in
    `NextDestinationDisplayCatalog` + `docs/play-console.md`. Does not touch
    style route overlays / MapRoutePathStyle.
