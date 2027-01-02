package com.truckie1.flags

/**
 * Feature-flag facade. Every user-facing capability must be gated.
 */
interface FeatureFlags {
    fun isEnabled(key: String): Boolean
}

object FlagKeys {
    /** Home pull-up for adding stops; routes are created and optimised automatically. */
    const val STOP_FIRST_PULLUP = "ff_stop_first_pullup"
    const val VEHICLE_PROFILES = "ff_vehicle_profiles"
    const val MULTI_STOP = "ff_multi_stop"

    /**
     * Stop CRUD UX (ATNA-130): add / list / view / edit / delete stops on the
     * active route (map-home sheet + Plan Trip). Verified G-NAF autocomplete
     * for addresses; demo stays read-only for structural writes. Defaults on.
     */
    const val STOP_CRUD = "ff_stop_crud"
    const val STOP_CARGO = "ff_stop_cargo"
    const val BRIDGE_SAFE_ROUTING = "ff_bridge_safe_routing"

    /** Fastest / Cheapest among height- and weight-safe tours. */
    const val ROUTE_OPTIMIZE = "ff_route_optimize"

    /**
     * Geographic tour stop order (ATNA-120): Optimise / PathRouter tours keep
     * start and end anchored and permute only intermediate stops — closer-first,
     * shortest feasible under bridge/weight/toll constraints (no city zig-zag
     * when a tighter tour exists). Requires [ROUTE_OPTIMIZE] for the Optimise UI.
     */
    const val GEOGRAPHIC_TOUR_ORDER = "ff_geographic_tour_order"

    @Deprecated("Use ROUTE_OPTIMIZE (ff_route_optimize)", ReplaceWith("ROUTE_OPTIMIZE"))
    const val OPTIMIZE_FOR_VEHICLE = ROUTE_OPTIMIZE

    /**
     * Toll preferences Settings (ATNA-7): Avoid all / Allow some / Allow all.
     * Defaults on (prod + debug). Valhalla truck `use_tolls` (+ booth penalty /
     * cash-only) when live. Flag stays for later configurations that hide it.
     */
    const val TOLLS = "ff_tolls"

    /**
     * AU toll-roads JSON pack (ATNA-131): one national local-first pack
     * (roads + positions + published Linkt/operator fees and admin extras
     * including video matching). Defaults on. Feeds Allow-some road selection /
     * richer costing. Do not split into per-region packs.
     */
    const val AU_TOLL_ROADS_PACK = "ff_au_toll_roads_pack"

    /** Individual toll road choices under Allow some. Defaults on (prod + debug). */
    const val INDIVIDUAL_TOLL_SELECTION = "ff_individual_toll_selection"

    /**
     * Vehicle electronic toll tag serial (ATNA-132): optional string on the
     * vehicle profile. Empty / blank → video-matching rates; non-empty →
     * tagged rates (omit video matching). Replaces boolean
     * hasElectronicTollTag. Defaults on (prod + debug). Vehicles edit field
     * is gated by this flag.
     */
    const val VEHICLE_ELECTRONIC_TOLL_TAG = "ff_vehicle_electronic_toll_tag"

    /**
     * Offline MapLibre pack manager (ATNA-95 contracts). Defaults off in
     * production **and** debug until OfflineManager + pack UX + offline style.
     * See features/offline_maps.feature.
     */
    const val OFFLINE_MAPS = "ff_offline_maps"

    /**
     * Android Auto surfaces (ATNA-10 / ATNA-95). Defaults off in production
     * **and** debug; requires API 23+. See features/android_auto.feature.
     */
    const val ANDROID_AUTO = "ff_android_auto"

    /**
     * NHVR / state restriction overlays (ATNA-11 / ATNA-43 / ATNA-95).
     * Defaults off in production **and** debug. See features/nhvr_overlay.feature.
     */
    const val NHVR_OVERLAY = "ff_nhvr_overlay"

    /** Material3 TopAppBar + bottom NavigationBar across primary screens. */
    const val NAV_CHROME = "ff_nav_chrome"

    /** MapLibre map-first home + route/stop drag sheet (Phase A). */
    const val MAP_HOME = "ff_map_home"

    /** Verified address autocomplete (Nominatim AU default) for route stops (Phase B). */
    const val ADDRESS_AUTOCOMPLETE = "ff_address_autocomplete"

    /**
     * G-NAF premise geocode (ATNA-108): when autocomplete is on, resolve typed
     * unit/housenumber to Geocoded National Address File points (local pack)
     * instead of Nominatim street centroids. Never invents coordinates.
     */
    const val GNAF_ADDRESS_GEOCODE = "ff_gnaf_address_geocode"

    /** Blue my-location puck on the MapLibre map (updates with Fused Location). */
    const val MAP_LOCATION_PUCK = "ff_map_location_puck"

    /** Create route requires verified start + end (same place = round trip). */
    const val ROUTE_START_END = "ff_route_start_end"

    /**
     * Home Navigate: PathRouter path drawn on the same MapLibre map
     * (stub until live Valhalla HTTP). Optional post-route external handoff
     * is Settings-gated; multi-stop Google Maps uses [GOOGLE_MAPS_ROUTE_HANDOFF].
     */
    const val NAVIGATE = "ff_navigate"

    /** Low-bridge markers on MapLibre home (Australia-first sample/fixture asset). */
    const val BRIDGE_MARKERS = "ff_bridge_markers"

    /**
     * Route stop markers on MapLibre home (ATNA-81 / ATNA-117): pickup vs
     * drop-off style-layer icons from the active AppDataSource route. Shares
     * the bridge GeoJSON / style lifecycle bind path.
     */
    const val STOP_MARKERS = "ff_stop_markers"

    /**
     * Active route polyline on MapLibre home (ATNA-82 / ATNA-117): PathRouter /
     * MultiStopTourComposer constrained geometry via shared style line layer
     * with Navigate. Stub geometry only when stub PathRouter is active.
     */
    const val MAP_ROUTE_POLYLINE = "ff_map_route_polyline"

    /**
     * Verified CBD sample clearances (ATNA-42): labels only for published road
     * heights; unknown / not_applicable omit invented mocks.
     */
    const val VERIFIED_CBD_CLEARANCES = "ff_verified_cbd_clearances"

    /**
     * Queensland Rail SEQ road-under-rail clearances (ATNA-44): show published
     * QR railbridges pack entries on the map; off keeps BCC CBD samples only.
     */
    const val QUEENSLAND_RAIL_CLEARANCES = "ff_queensland_rail_clearances"

    /**
     * W5-8 only for low / restricted clearances (ATNA-45): AU W5-8 diamond
     * only when verified low (≤ 4.6 m) or QR published underbridge.
     */
    const val W5_8_LOW_ONLY = "ff_w5_8_low_only"

    /**
     * TMR Structure Clearances in Queensland (ATNA-46): show published TMR
     * spatial clearance pack entries; off hides TMR rows only.
     */
    const val TMR_STRUCTURE_CLEARANCES = "ff_tmr_structure_clearances"

    /**
     * BCC Road Height Restrictions GIS (ATNA-46): show Brisbane Open Data
     * under-4.6 m local pack entries; off keeps curated CBD `-sample` rows.
     */
    const val BCC_ROAD_HEIGHT_RESTRICTIONS = "ff_bcc_road_height_restrictions"

    /**
     * Demo mode (ATNA-56 / ATNA-75) — Settings selects demo AppDataSource
     * (same schema, read-only sample). Jump FAB removed (ATNA-67).
     */
    const val DEMO_MODE = "ff_demo_mode"

    /**
     * Home-map W5-8 symbols filtered by active vehicle height + system buffer
     * (ATNA-47): show only structures the vehicle cannot clear. When no usable
     * vehicle height, falls back to all low-pack markers.
     */
    const val VEHICLE_HEIGHT_BRIDGE_FILTER = "ff_vehicle_height_bridge_filter"

    /**
     * Bridge passage over vs under (ATNA-48): model under/over/both/unknown.
     * Height conflicts block driving under a restricted structure — OK to drive
     * over the deck. Never invents clearances.
     */
    const val BRIDGE_PASSAGE = "ff_bridge_passage"

    /**
     * Consume the public AU low-bridges JSON pack (ATNA-50 / ATNA-198) as Truckie's
     * source pack — local-first refresh from GitHub Release assets when newer.
     * Shared full schema with potsed/au-low-bridges-dataset (no thinner parallel).
     * Defaults on.
     */
    const val AU_LOW_BRIDGES_PACK = "ff_au_low_bridges_pack"

    /**
     * While following, orient the map to the direction of travel (course-up /
     * heading-up via MapLibre TRACKING_GPS). Toggled from map chrome (like
     * Recenter), not Settings. Off = north-up TRACKING.
     */
    const val MAP_HEADING_UP = "ff_map_heading_up"

    /**
     * Prefer street / road name labels over POI clutter on OpenFreeMap Liberty
     * (ATNA-78). Runtime layer visibility + minzoom tweaks after style load;
     * keeps the same OSS style URL (no paid / rehosted tiles).
     */
    const val MAP_STREET_LABELS = "ff_map_street_labels"

    /**
     * Live Valhalla PathRouter (ATNA-113 / ATNA-123): FOSSGIS public interim
     * (AU, no key), optional Simple Routing API key, or self-hosted /
     * offline tiles via `VALHALLA_BASE_URL`. When on **and** async I/O is on,
     * Navigate / Optimise / Create-route polylines use Valhalla truck costing;
     * otherwise stub (`path-stub`). Sole live routing engine.
     */
    const val VALHALLA_LIVE = "ff_valhalla_live"

    /**
     * Valhalla native optimized route for Optimise (ATNA-124): one
     * `/optimized_route` call (truck costing, start/end fixed, intermediates
     * reordered on the road network) instead of geographicTourOrder + N×
     * `/route`. Requires [VALHALLA_LIVE] + live endpoint; falls back to
     * PathRouter tour when unavailable. On in debug dogfood.
     */
    const val VALHALLA_OPTIMIZED = "ff_valhalla_optimized"

    /**
     * While navigating, always show the next destination address (upcoming stop)
     * on map-home (ATNA-83) — not turn-only chrome. Drivers may know a better way.
     * Does not touch style route overlays / MapRoutePathStyle.
     */
    const val NEXT_DESTINATION_DISPLAY = "ff_next_destination_display"

    /**
     * Single active-tour facade (ATNA-86 / P1-1): map-home Route + Plan Trip /
     * Optimise + demo share one `ActiveTourSession`.
     * TripStop is a projection; Route remains the editable SoT.
     */
    const val ACTIVE_TOUR = "ff_active_tour"

    /**
     * Navigate multi-stop tour path (ATNA-87 / P1-2): Navigate consumes the same
     * ordered MultiStopTourComposer / PathRouter geometry as Optimise + map
     * polyline via ActiveTourPath. Start→end-only Navigate path is deleted.
     * Defaults on.
     */
    const val NAVIGATE_MULTI_STOP = "ff_navigate_multi_stop"

    /**
     * Navigate reuses already-computed constrained route (ATNA-135): prefer
     * MapRoutePolylineSession Optimise / home-preview geometry via ActiveTourPath
     * instead of recalculating / redrawing the tour from scratch. Defaults on.
     * No new navigation stack.
     */
    const val NAVIGATE_REUSE_COMPUTED_ROUTE = "ff_navigate_reuse_computed_route"

    /**
     * Google Maps multi-stop route handoff (ATNA-134): after in-app PathRouter /
     * Valhalla computes the constrained tour, post-route handoff to installed
     * Google Maps carries **start + ordered intermediate stops + end** via
     * Maps Directions URL (`dir_action=navigate`). Never replaces in-app routing.
     * Defaults on. Requires [NAVIGATE]; Settings `navigation_app_package` still
     * gates whether an external app opens.
     */
    const val GOOGLE_MAPS_ROUTE_HANDOFF = "ff_google_maps_route_handoff"

    /**
     * Navigate location course pointer (ATNA-147): while Navigate is active,
     * LocationComponent uses RenderMode.GPS + gpsDrawable course/heading
     * indicator — not a large blue puck matching the home small puck. Home
     * keeps the small blue NORMAL puck. Defaults on. Native location/bearing
     * only — no Annotation revival.
     */
    const val NAVIGATE_LOCATION_POINTER = "ff_navigate_location_pointer"

    /**
     * Route path approach from current location (ATNA-99): ActiveTourPath
     * prepends a PathRouter leg from the fused fix to route start, then
     * ordered stops → end. When no fix, falls back to start → stops → end.
     * Defaults on.
     */
    const val ROUTE_PATH_FROM_LOCATION = "ff_route_path_from_location"

    /**
     * Async Valhalla + Nominatim I/O (ATNA-88 / P1-3): live PathRouter and
     * Nominatim are suspend and hop off the Compose main thread. Sync-on-main
     * live HTTP is deleted. Defaults on. Does not enable [VALHALLA_LIVE].
     */
    const val ASYNC_ROUTING_IO = "ff_async_routing_io"

    /**
     * Room-persist active route + stops (ATNA-89 / P1-4): Real AppDataSource
     * ActiveTour reads/writes through Room. Demo stays isolated read-only
     * in-memory. Defaults on. No Firebase.
     */
    const val ROOM_ROUTE_PERSIST = "ff_room_route_persist"

    /**
     * Alternate around geographic path blocks via PathRouter (ATNA-102):
     * live Valhalla truck costing / exclude polygons — never erase the tour
     * polyline. Stub PathRouter only for tests / when live credentials unset.
     * Defaults on.
     */
    const val PATH_BLOCK_DETOUR = "ff_path_block_detour"

    /**
     * Owned AU address pack (ATNA-109 / ATNA-111 / ATNA-115): versioned
     * local-first **G-NAF-only** JSON pack as stop-geocode SoT (AU national
     * bootstrap sample → downloadable G-NAF state slices ACT–WA; one
     * pack/search path; no multi-dataset merges). Defaults on.
     * Nominatim = typeahead UI at most until G-NAF resolves the hit.
     */
    const val OWNED_ADDRESS_PACK = "ff_owned_address_pack"

    /**
     * Settings safety disclaimer (ATNA-96): not a permit; roadside signs
     * override packs; NHVR / authority verify; weight is guidance only.
     * Defaults on for Play / select-user.
     */
    const val SETTINGS_DISCLAIMER = "ff_settings_disclaimer"

    /**
     * In-app Licenses page (ATNA-116): Settings → Licenses lists third-party
     * libraries/services from assets/licenses/third_party.json. Defaults on
     * (legal / attribution surface for Play norms).
     */
    const val LICENSES_PAGE = "ff_licenses_page"

    /**
     * One download acknowledgment, shown once, pointing to the full list of
     * the driver's legal obligations. Defaults on.
     */
    const val PACK_DOWNLOAD_TERMS = "ff_pack_download_terms"

    /**
     * Map overlay z-order (ATNA-122 + puck topmost): LocationComponent blue
     * puck above stop symbols, route line next, bridges / other overlays
     * below — via MapLibre native Style.addLayerAbove / addLayerBelow
     * (not Annotation zIndex).
     */
    const val MAP_OVERLAY_Z_ORDER = "ff_map_overlay_z_order"

    /**
     * Map-home Recenter + Navigation (orientation lock) attach to the map
     * layer under the route drag sheet (ATNA-170). Compose Box draw order
     * places those controls before the sheet Surface so the drawer paints
     * over them. Defaults on. Sizes / spacing / styling unchanged.
     */
    const val MAP_CONTROLS_UNDER_DRAWER = "ff_map_controls_under_drawer"

    /**
     * Flat 2D map presentation (ATNA-133): one TextureView MapView path,
     * camera pitch 0, hide OpenFreeMap Liberty `building-3d`, disable NavHost
     * crossfade so Settings → Home remount and Navigate never stack a brief
     * 3D map under the flat one. Defaults on. No globe.
     */
    const val MAP_FLAT_2D = "ff_map_flat_2d"

    /**
     * CabView Stitch redesign (ATNA-149): navy/amber glanceable cab-mount UI,
     * Plus Jakarta Sans + Inter, shared components, legal bridge notice once,
     * commentary-free chrome. Defaults **on in debug**; seed in production
     * once approved. Flag off restores the previous Material look.
     */
    const val CABVIEW_REDESIGN = "ff_cabview_redesign"

    /**
     * View and cancel routes (ATNA-161): Routes menu entry + list (name, date,
     * start–end, stops count, vehicle), open to make active, cancel/delete with
     * confirm (including active). Defaults on (prod + debug).
     */
    const val VIEW_CANCEL_ROUTES = "ff_view_cancel_routes"

    /**
     * Optional JankStats window listener (Project Butter tooling). Defaults
     * **off** — enable in dogfood when measuring frame jank via Logcat /
     * Perfetto. See docs/project-butter.md.
     */
    const val JANK_STATS = "ff_jank_stats"

    /**
     * Project Butter — share one on-device [AddressPackSqliteStore] across
     * WorkManager G-NAF import and autocomplete UI (no open-per-factory churn).
     * Defaults on. See docs/project-butter.md, features/butter_address_pack_fts.feature.
     */
    const val SHARED_ADDRESS_SQLITE = "ff_shared_address_sqlite"

    /**
     * Project Butter — FTS5 index for G-NAF address suggest (replaces
     * `LIKE '%token%'` full scans). Defaults on. Flag off keeps legacy LIKE.
     * See docs/project-butter.md, features/butter_address_pack_fts.feature.
     */
    const val ADDRESS_PACK_FTS = "ff_address_pack_fts"

    /**
     * Project Butter — pause/slow G-NAF pack import while the driver interacts
     * or on battery saver / low battery (unless charging). Defaults on.
     * Yields only between packs / at SQLite checkpoints — never inside insertBatch.
     * See docs/project-butter.md, features/butter_import_throttle.feature.
     */
    const val ADDRESS_PACK_IMPORT_THROTTLE = "ff_address_pack_import_throttle"

    /**
     * Download covering / nearby G-NAF state packs only (ATNA-176): cold start
     * selects packs that cover last-known location (Brisbane default) plus
     * neighbours within 250 km (typical day travel 250–500 km). Other states
     * from Settings / missing-pack prompt. Flag off → all AU states.
     * Defaults on. See features/nearest_address_pack_only.feature.
     */
    const val NEAREST_ADDRESS_PACK_ONLY = "ff_nearest_address_pack_only"

    /**
     * Atomic stage+replace + header/schema verify before promoting on-disk
     * address, bridge, and toll packs (ATNA-187). Write `.tmp`, verify
     * (SQLite header / JSON parse / schema+version), rename; keep old on
     * failure. Defaults on. See features/pack_atomic_install.feature.
     */
    const val PACK_ATOMIC_INSTALL = "ff_pack_atomic_install"

    /**
     * Pack ready-only-when-complete (ATNA-187): Installed/Done require every
     * planned state's SQLite `state_meta`; unreadable manifest ≠ missing;
     * small-slice import failure → Failed. Defaults on.
     * See features/pack_ready_complete.feature, docs/pack-ready-complete.md.
     */
    const val PACK_READY_COMPLETE = "ff_pack_ready_complete"

    /**
     * Free-space gate before large pack downloads (ATNA-187): require
     * usable bytes ≥ 1.3× expected size. Defaults on.
     * See features/pack_free_space.feature, docs/pack-free-space.md.
     */
    const val PACK_FREE_SPACE = "ff_pack_free_space"

    /**
     * Global scheduled pack update checks via WorkManager (ATNA-187):
     * Daily / Weekly / Monthly (default Monthly; no Off), unmetered-only
     * default on. One unique PeriodicWorkRequest for bridge + toll + address.
     * Defaults on. See features/pack_update_schedule.feature.
     */
    const val PACK_UPDATE_SCHEDULE = "ff_pack_update_schedule"

    /**
     * Tiled G-NAF address packs (ATNA-196): first install downloads ~50 km
     * tiles intersecting a 250 km radius; later route / pan / travel fetch
     * missing tiles. Download then upsert into the same on-device SQLite
     * index. Flag off keeps whole-state packs. Defaults on once tile assets
     * are published; catalog miss falls back to state packs.
     * See features/tiled_address_pack_catalog.feature.
     */
    const val TILED_ADDRESS_PACKS = "ff_tiled_address_packs"

    /**
     * G-NAF source, personal use, and required licence terms on the one
     * legal obligations list. Defaults on. Address packs and tiles do not
     * show a separate download notice card.
     * See features/address_pack_download_notice.feature.
     */
    const val ADDRESS_PACK_DOWNLOAD_NOTICE = "ff_address_pack_download_notice"

    /**
     * Idle map power save: balanced fused location on idle home, high accuracy
     * only while navigating or driving, no infinite home-puck pulse, freeze
     * approach location against ~1 m GPS jitter, and stop the fused
     * subscription on pause/stop. Defaults on.
     * See features/idle_power_save.feature.
     */
    const val IDLE_POWER_SAVE = "ff_idle_power_save"

    /**
     * Bound map-viewport G-NAF tile requests: zooming out or panning a view
     * wider than 250 km does not enqueue address tiles. Nearby pan, route
     * create, travel, and a missing verified address still request tiles.
     * Defaults on. See features/bounded_viewport_address_tiles.feature.
     */
    const val BOUNDED_VIEWPORT_ADDRESS_TILES = "ff_bounded_viewport_address_tiles"

    /**
     * Cancel an in-progress pack download (address tiles, address state packs,
     * bridges, tolls). One Cancel control while a download is running. Finished
     * packs stay installed. Defaults on.
     * See features/cancel_pack_downloads.feature.
     */
    const val CANCEL_PACK_DOWNLOADS = "ff_cancel_pack_downloads"

    /**
     * Vehicle definition fields. Defaults on. Removes the unclear Mass (t)
     * input. Kerb weight with full fuel and fluids, plus sundries, is the
     * legal baseline. Flag off keeps the previous form.
     * See features/vehicle_definition_fields.feature.
     */
    const val VEHICLE_DEFINITION_FIELDS = "ff_vehicle_definition_fields"

    /** Offline manufacturer fluid data for the vehicle definition form. */
    const val MANUFACTURER_FLUID_DATA = "ff_manufacturer_fluid_data"

    /**
     * Hide address suggestions after selecting an address until the driver edits the field.
     * See features/hide_address_suggestions_after_selection.feature.
     */
    const val HIDE_ADDRESS_SUGGESTIONS_AFTER_SELECTION = "ff_hide_address_suggestions_after_selection"

    /** Generic vehicle information across manufacturers. Model includes variant and model-year details. */
    const val GENERIC_VEHICLE_INFORMATION = "ff_generic_vehicle_information"

    /**
     * Daily start, end and round trip on the stop-first pull-up.
     * Start is a place the driver chooses. Same start and end is a round trip.
     * Defaults on. Requires [STOP_FIRST_PULLUP].
     * See features/daily_start_end.feature.
     */
    const val DAILY_START_END = "ff_daily_start_end"

    /** Multi-page Settings. Defaults on. See features/settings_pages.feature. */
    const val SETTINGS_PAGES = "ff_settings_pages"
}

/**
 * Local in-memory flags. Production defaults are off.
 *
 * Optional [onOverrideChanged] is the single write-through hook for durable
 * prefs (ATNA-93): [setEnabled] notifies; [seedIfAbsent] does not (dogfood /
 * structural defaults stay out of the store until explicitly toggled).
 */
class LocalFeatureFlags(
    initial: Map<String, Boolean> = emptyMap(),
    private val onOverrideChanged: ((key: String, enabled: Boolean) -> Unit)? = null,
) : FeatureFlags {
    private val overrides = initial.toMutableMap()

    override fun isEnabled(key: String): Boolean = overrides[key] == true

    /** True when [key] was hydrated or [setEnabled] / [seedIfAbsent] wrote it. */
    fun hasOverride(key: String): Boolean = overrides.containsKey(key)

    fun setEnabled(
        key: String,
        enabled: Boolean,
    ) {
        overrides[key] = enabled
        onOverrideChanged?.invoke(key, enabled)
    }

    /**
     * In-memory only. Skips when [key] already has an override (including
     * persisted `false`). Does **not** notify [onOverrideChanged].
     */
    fun seedIfAbsent(
        key: String,
        enabled: Boolean,
    ) {
        if (overrides.containsKey(key)) return
        overrides[key] = enabled
    }
}
