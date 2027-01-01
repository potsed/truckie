package com.truckie1.app

import android.app.Application
import com.truckie1.app.packs.PackAtomicInstallCatalog
import com.truckie1.app.packs.PackFreeSpaceCatalog
import com.truckie1.app.packs.PackReadyCompleteCatalog
import com.truckie1.app.packs.PackUpdateScheduleCatalog
import com.truckie1.app.packs.PackUpdateScheduleStore
import com.truckie1.app.packs.SharedPackUpdateScheduleStore
import com.truckie1.app.profiles.RoomActiveTour
import com.truckie1.app.profiles.RoomVehicleProfileRepository
import com.truckie1.app.profiles.VehicleDatabase
import com.truckie1.app.routing.AsyncRoutingIoCatalog
import com.truckie1.app.routing.GeographicTourOrderCatalog
import com.truckie1.app.routing.PathBlockDetourCatalog
import com.truckie1.app.routing.RoutingBridgePackMapper
import com.truckie1.app.routing.ValhallaLiveCatalog
import com.truckie1.app.routing.ValhallaOptimizedCatalog
import com.truckie1.app.settings.DataStoreFeatureFlagStore
import com.truckie1.app.settings.FeatureFlagPersistence
import com.truckie1.app.settings.FeatureFlagStore
import com.truckie1.app.settings.GoogleMapsRouteHandoffCatalog
import com.truckie1.app.settings.NavigationAppStore
import com.truckie1.app.settings.PackageManagerNavigationAppQuery
import com.truckie1.app.settings.SharedAddressPackDownloadNoticeStore
import com.truckie1.app.settings.SharedLegalBridgeNoticeStore
import com.truckie1.app.settings.SharedNavigationAppStore
import com.truckie1.app.settings.SharedPackDownloadTermsNoticeStore
import com.truckie1.app.settings.SharedThemeAppearanceStore
import com.truckie1.app.settings.SharedTollPreferenceStore
import com.truckie1.app.settings.ThemeAppearanceStore
import com.truckie1.app.settings.TollPreferenceRepository
import com.truckie1.app.trips.AddressPackFtsCatalog
import com.truckie1.app.trips.AddressPackImportProgress
import com.truckie1.app.trips.AddressPackImportStartGate
import com.truckie1.app.trips.AddressPackImportThrottleCatalog
import com.truckie1.app.trips.AddressPackImportWorker
import com.truckie1.app.trips.AddressPackRepository
import com.truckie1.app.trips.AddressPackSharedStoreCatalog
import com.truckie1.app.trips.AddressPackSqliteStore
import com.truckie1.app.trips.AddressTileCatalog
import com.truckie1.app.trips.AddressTileCatalogLoader
import com.truckie1.app.trips.AddressTileSelector
import com.truckie1.app.trips.BoundedViewportAddressTiles
import com.truckie1.app.trips.CachedAddressPackRepository
import com.truckie1.app.trips.GeoPoint
import com.truckie1.app.trips.NearestAddressPackCatalog
import com.truckie1.app.trips.NearestAddressPackSelector
import com.truckie1.app.trips.OwnedAddressPack
import com.truckie1.app.trips.PackDownloadCancelSession
import com.truckie1.app.trips.PrefsAddressPackImportLocationSource
import com.truckie1.app.trips.PrefsAddressPackSelectionStore
import com.truckie1.app.trips.PrefsAddressTileSelectionStore
import com.truckie1.app.trips.RouteNavigateSession
import com.truckie1.app.trips.TiledAddressPackCatalog
import com.truckie1.app.trips.UserInteractionClock
import com.truckie1.app.ui.ActiveTourCatalog
import com.truckie1.app.ui.AddressPackDownloadNoticeCatalog
import com.truckie1.app.ui.AddressPackDownloadNoticeStore
import com.truckie1.app.ui.AuLowBridgesPack
import com.truckie1.app.ui.AuTollRoadsPack
import com.truckie1.app.ui.BridgePackRepository
import com.truckie1.app.ui.CabViewCatalog
import com.truckie1.app.ui.CachedBridgePackRepository
import com.truckie1.app.ui.CachedTollRoadPackRepository
import com.truckie1.app.ui.DemoAppDataSource
import com.truckie1.app.ui.DemoModeCatalog
import com.truckie1.app.ui.DemoModeController
import com.truckie1.app.ui.DualModeAppDataSource
import com.truckie1.app.ui.ElectronicTollTagCatalog
import com.truckie1.app.ui.IdlePowerSaveCatalog
import com.truckie1.app.ui.JankStatsCatalog
import com.truckie1.app.ui.LegalBridgeNoticeStore
import com.truckie1.app.ui.LicensesCatalog
import com.truckie1.app.ui.MapControlsUnderDrawerCatalog
import com.truckie1.app.ui.MapFlatPresentationCatalog
import com.truckie1.app.ui.MapOverlayZOrderCatalog
import com.truckie1.app.ui.MapRoutePolylineSession
import com.truckie1.app.ui.NavigateLocationPointerCatalog
import com.truckie1.app.ui.NavigateMultiStopCatalog
import com.truckie1.app.ui.NavigateReuseComputedRouteCatalog
import com.truckie1.app.ui.NotifyingAddressPackRepository
import com.truckie1.app.ui.NotifyingBridgePackRepository
import com.truckie1.app.ui.NotifyingTollRoadPackRepository
import com.truckie1.app.ui.PackDownloadCancelCatalog
import com.truckie1.app.ui.PackDownloadKind
import com.truckie1.app.ui.PackDownloadTermsNoticeCatalog
import com.truckie1.app.ui.PackDownloadTermsNoticeStore
import com.truckie1.app.ui.RealAppDataSource
import com.truckie1.app.ui.RoomRoutePersistCatalog
import com.truckie1.app.ui.RoutePathFromLocationCatalog
import com.truckie1.app.ui.StartupDeferCatalog
import com.truckie1.app.ui.StopCrudCatalog
import com.truckie1.app.ui.TollRoadCatalog
import com.truckie1.app.ui.TollRoadPackRepository
import com.truckie1.app.ui.TollRoadSelection
import com.truckie1.app.ui.TollsCatalog
import com.truckie1.app.ui.ViewCancelRoutesCatalog
import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.maps.MapLibreNativeEngine
import com.truckie1.profiles.VehicleProfileRepository
import com.truckie1.routing.MultiStopTourComposer
import com.truckie1.routing.PathRouter
import com.truckie1.routing.StubPathRouter
import com.truckie1.routing.TollPreferencePolicy
import com.truckie1.routing.TruckRoutingPreferences
import com.truckie1.routing.ValhallaPathRouterFactory
import com.truckie1.trips.ActiveTourFacade
import com.truckie1.trips.ActiveTourSession
import com.truckie1.trips.ClearanceBuffer
import com.truckie1.trips.RouteRepository
import com.truckie1.trips.TripRepository

class TruckieApp : Application() {
    /**
     * Durable via [featureFlagStore] (ATNA-93). Created in [onCreate] after
     * DataStore hydrate — production defaults stay off until seeded / toggled.
     */
    lateinit var featureFlags: LocalFeatureFlags
        private set

    /** Single FeatureFlagStore path — Demo mode and flag overrides share it. */
    lateinit var featureFlagStore: FeatureFlagStore
        private set
    lateinit var dataSource: DualModeAppDataSource
        private set
    lateinit var demoModeController: DemoModeController
        private set
    lateinit var navigationAppStore: NavigationAppStore
        private set
    lateinit var navigationAppQuery: PackageManagerNavigationAppQuery
        private set

    /** Settings toll mode (ATNA-7) — SharedPreferences in truckie_settings. */
    lateinit var tollPreferenceStore: TollPreferenceRepository
        private set

    /** CabView Appearance: System / Light / Dark. */
    lateinit var themeAppearanceStore: ThemeAppearanceStore
        private set

    /** Global pack update schedule (Daily/Weekly/Monthly + unmetered). */
    lateinit var packUpdateScheduleStore: PackUpdateScheduleStore
        private set

    /** CabView dismissible legal bridge notice (shown once). */
    lateinit var legalBridgeNoticeStore: LegalBridgeNoticeStore
        private set

    /** G-NAF address pack download notice store (card is no longer shown). */
    lateinit var addressPackDownloadNoticeStore: AddressPackDownloadNoticeStore
        private set

    /** Once-only pack download acknowledgment. */
    lateinit var packDownloadTermsNoticeStore: PackDownloadTermsNoticeStore
        private set
    lateinit var bridgePackRepository: BridgePackRepository
        private set

    /** AU toll-roads pack (ATNA-131) — one national local-first pack. */
    lateinit var tollRoadPackRepository: TollRoadPackRepository
        private set

    /**
     * AU G-NAF address packs (ATNA-146) — shared for WorkManager import + Retry.
     * Null when `ff_owned_address_pack` is off.
     */
    var addressPackRepository: AddressPackRepository? = null
        private set

    /**
     * Address pack download/import progress — Settings indicator + floating badge.
     * Listener callbacks post to the main looper (Project Butter).
     */
    val addressPackImport: AddressPackImportProgress =
        AddressPackImportProgress { runnable ->
            android.os.Handler(android.os.Looper.getMainLooper()).post(runnable)
        }
    lateinit var addressPackImportLocation: PrefsAddressPackImportLocationSource
        private set

    /** Requested G-NAF state packs (nearest default + Settings / prompts). */
    lateinit var addressPackSelectionStore: PrefsAddressPackSelectionStore
        private set

    lateinit var addressTileSelectionStore: PrefsAddressTileSelectionStore
        private set

    @Volatile
    private var addressTileCatalog: AddressTileCatalog? = null

    @Volatile
    internal var lastTravelTileId: String? = null

    fun bindAddressTileCatalog(catalog: AddressTileCatalog?) {
        addressTileCatalog = catalog
    }

    fun cachedAddressTileCatalog(): AddressTileCatalog? = addressTileCatalog

    /**
     * Last map pan / drawer drag / address typing — import throttle quiet window
     * (Project Butter `ff_address_pack_import_throttle`).
     */
    val userInteractionClock: UserInteractionClock = UserInteractionClock()

    /** Call from UI on user gestures that should pause pack import briefly. */
    fun noteUserInteraction() {
        userInteractionClock.noteInteraction()
    }

    /**
     * Shared on-device G-NAF SQLite index (Project Butter). Import + autocomplete
     * reuse one connection when `ff_shared_address_sqlite` is on.
     */
    @Volatile
    private var addressPackSqlite: AddressPackSqliteStore? = null
    private val addressPackSqliteLock = Any()

    fun bindAddressPackRepository(repository: AddressPackRepository) {
        addressPackRepository =
            if (repository is NotifyingAddressPackRepository) {
                repository
            } else {
                NotifyingAddressPackRepository(
                    inner = repository,
                    onDownloaded = {
                        packDownloadTermsNoticeStore.markPending(PackDownloadKind.ADDRESS)
                    },
                )
            }
    }

    /**
     * Process-wide [AddressPackSqliteStore] for WorkManager import and UI suggest.
     * Do not [AddressPackSqliteStore.close] the returned instance from workers —
     * it outlives a single import pass.
     */
    fun sharedAddressPackSqlite(): AddressPackSqliteStore {
        addressPackSqlite?.let { return it }
        synchronized(addressPackSqliteLock) {
            addressPackSqlite?.let { return it }
            val fts =
                if (::featureFlags.isInitialized) {
                    AddressPackFtsCatalog.isEnabled(featureFlags)
                } else {
                    AddressPackFtsCatalog.DEFAULT_ENABLED
                }
            return AddressPackSqliteStore.open(this, ftsEnabled = fts).also {
                addressPackSqlite = it
            }
        }
    }

    /**
     * Active vehicle/route/trip stores — swap with [dataSource] when
     * `ff_demo_mode` flips. Same repository contracts for Real and Demo
     * (ATNA-75). Route + TripStop projection share one [ActiveTourFacade]
     * (ATNA-86); real mode persists via Room (ATNA-89).
     */
    val vehicleProfiles: VehicleProfileRepository
        get() = if (::dataSource.isInitialized) dataSource.vehicles else error("TruckieApp not initialised")
    val tripSession: TripRepository
        get() = if (::dataSource.isInitialized) dataSource.trips else bootstrapTour
    val routeSession: RouteRepository
        get() = if (::dataSource.isInitialized) dataSource.routes else bootstrapTour

    /** Placeholder until [onCreate] wires Room-backed ActiveTour + dual mode. */
    private val bootstrapTour: ActiveTourFacade = ActiveTourSession()

    /**
     * Navigate session shares the app [routeOptimizer] / PathRouter (ATNA-71/87)
     * via ActiveTourPath — never a start→end-only stub that skips stops.
     */
    val routeNavigateSession = RouteNavigateSession(composerProvider = { routeOptimizer })

    /** Last Optimise tour path for home map polyline (`ff_map_route_polyline`). */
    val mapRoutePolylineSession = MapRoutePolylineSession()

    val stopFirstOptimizer by lazy {
        com.truckie1.app.ui.StopFirstOptimizer(
            routes = { routeSession },
            trips = { tripSession },
            flags = featureFlags,
            composer = { routeOptimizer },
            vehicle = { vehicleProfiles.activeRego?.let { vehicleProfiles.findByRego(it) } },
            bufferM = { clearanceBufferM },
            polyline = mapRoutePolylineSession,
            routingContext = {
                listOf(
                    effectiveTollPreference(),
                    tollRoadSelection.effectiveDisallowedRoads(),
                    featureFlags.isEnabled(FlagKeys.BRIDGE_PASSAGE),
                    featureFlags.isEnabled(FlagKeys.VALHALLA_LIVE),
                    featureFlags.isEnabled(FlagKeys.VALHALLA_OPTIMIZED),
                    featureFlags.isEnabled(FlagKeys.GEOGRAPHIC_TOUR_ORDER),
                )
            },
        )
    }
    val mapEngine = MapLibreNativeEngine()

    /**
     * Valhalla base: explicit `VALHALLA_BASE_URL`, Simple Routing when API key
     * set, else FOSSGIS public interim (AU dogfood).
     */
    var valhallaBaseUrl: String? = ValhallaLiveCatalog.effectiveBaseUrl().ifBlank { null }

    /** Simple Routing Bearer (BuildConfig / secrets). Blank for FOSSGIS / self-host. */
    var valhallaApiKey: String? = ValhallaLiveCatalog.configuredApiKey().ifBlank { null }

    /**
     * Single app-owned PathRouter: live Valhalla (`ff_valhalla_live` +
     * endpoint) or stub. Gated by async routing I/O (ATNA-88). Injected into
     * Create-route polyline, Navigate, **and** Optimise. Sole live engine —
     * no GraphHopper path.
     */
    fun pathRouter(): PathRouter {
        if (AsyncRoutingIoCatalog.allowsLiveValhalla(featureFlags) &&
            ValhallaLiveCatalog.isLivePathRouterActive(featureFlags)
        ) {
            return ValhallaPathRouterFactory.create(
                liveEnabled = true,
                baseUrl = valhallaBaseUrl ?: ValhallaLiveCatalog.effectiveBaseUrl(),
                apiKey = valhallaApiKey ?: ValhallaLiveCatalog.configuredApiKey().ifBlank { null },
                tollRoadExclusionSource = tollRoadSelection,
            )
        }
        return StubPathRouter()
    }

    /**
     * Multi-stop tour optimiser (ATNA-68/71/102). Same [pathRouter] as Navigate;
     * pack bridges → routing constraints when `ff_bridge_passage` is on;
     * PathBlockDetour retries PathRouter around geographic blocks.
     */
    val routeOptimizer: MultiStopTourComposer
        get() {
            val passageOn = featureFlags.isEnabled(FlagKeys.BRIDGE_PASSAGE)
            val packBridges =
                if (::bridgePackRepository.isInitialized) {
                    bridgePackRepository.loadActive().bridges
                } else {
                    emptyList()
                }
            val router = pathRouter()
            val tollMode = effectiveTollPreference()
            return MultiStopTourComposer(
                pathRouter = router,
                bridges =
                RoutingBridgePackMapper.bridgesForComposer(
                    packBridges = packBridges,
                    bridgePassageEnabled = passageOn,
                ),
                bridgePassageEnabled = passageOn,
                pathBlockDetourEnabled = PathBlockDetourCatalog.isEnabled(featureFlags),
                tollPreference = tollMode,
                preferences = TruckRoutingPreferences.DEFAULT.copy(
                    tollPreference = tollMode,
                    disallowedTollRoadIds = tollRoadSelection.effectiveDisallowedRoads(),
                ),
                geographicTourOrder = GeographicTourOrderCatalog.isEnabled(featureFlags),
                valhallaOptimized = ValhallaOptimizedCatalog.isEnabled(featureFlags),
                optimizedTourRouter =
                ValhallaOptimizedCatalog.optimizedTourRouter(
                    flags = featureFlags,
                    pathRouter = router,
                ),
            )
        }

    /**
     * Stored Settings mode when `ff_tolls` is on; allow-all passthrough when off
     * ([TollPreferencePolicy.effectivePreference]).
     */
    fun effectiveTollPreference() = TollPreferencePolicy.effectivePreference(
        flagEnabled = TollsCatalog.isEnabled(featureFlags),
        stored =
        if (::tollPreferenceStore.isInitialized) {
            tollPreferenceStore.mode()
        } else {
            TollPreferencePolicy.DEFAULT_MODE
        },
    )

    val tollRoadSelection by lazy {
        TollRoadSelection(
            flags = featureFlags,
            store = { if (::tollPreferenceStore.isInitialized) tollPreferenceStore else null },
            pack = {
                check(::tollRoadPackRepository.isInitialized) { "Toll road pack is not initialized" }
                tollRoadPackRepository.loadActive()
            },
        )
    }

    /** System clearance buffer (Settings only). Clamped 0.15–1.0 m. */
    var clearanceBufferM: Double = ClearanceBuffer.DEFAULT_M
        set(value) {
            field = ClearanceBuffer.clamp(value)
        }

    override fun onCreate() {
        super.onCreate()
        // ATNA-93: hydrate durable flag overrides (Demo mode, heading-up, …).
        featureFlagStore = DataStoreFeatureFlagStore(this)
        featureFlags = FeatureFlagPersistence.bind(featureFlagStore)
        val db = VehicleDatabase.build(this)
        // Structural defaults — seedIfAbsent so persisted user toggles win and
        // seeds do not write the DataStore (production defaults stay off).
        featureFlags.seedIfAbsent(FlagKeys.ACTIVE_TOUR, ActiveTourCatalog.DEFAULT_ENABLED)
        featureFlags.seedIfAbsent(
            FlagKeys.NAVIGATE_MULTI_STOP,
            NavigateMultiStopCatalog.DEFAULT_ENABLED,
        )
        featureFlags.seedIfAbsent(
            FlagKeys.NAVIGATE_REUSE_COMPUTED_ROUTE,
            NavigateReuseComputedRouteCatalog.DEFAULT_ENABLED,
        )
        // ATNA-134: Google Maps multi-stop post-route handoff — defaults on.
        featureFlags.seedIfAbsent(
            FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF,
            GoogleMapsRouteHandoffCatalog.DEFAULT_ENABLED,
        )
        // ATNA-147: Navigate course/heading pointer — defaults on.
        featureFlags.seedIfAbsent(
            FlagKeys.NAVIGATE_LOCATION_POINTER,
            NavigateLocationPointerCatalog.DEFAULT_ENABLED,
        )
        featureFlags.seedIfAbsent(
            FlagKeys.ROUTE_PATH_FROM_LOCATION,
            RoutePathFromLocationCatalog.DEFAULT_ENABLED,
        )
        featureFlags.seedIfAbsent(
            FlagKeys.ASYNC_ROUTING_IO,
            AsyncRoutingIoCatalog.DEFAULT_ENABLED,
        )
        featureFlags.seedIfAbsent(
            FlagKeys.ROOM_ROUTE_PERSIST,
            RoomRoutePersistCatalog.DEFAULT_ENABLED,
        )
        featureFlags.seedIfAbsent(
            FlagKeys.PATH_BLOCK_DETOUR,
            PathBlockDetourCatalog.DEFAULT_ENABLED,
        )
        featureFlags.seedIfAbsent(
            FlagKeys.GEOGRAPHIC_TOUR_ORDER,
            GeographicTourOrderCatalog.DEFAULT_ENABLED,
        )
        featureFlags.seedIfAbsent(
            FlagKeys.MAP_OVERLAY_Z_ORDER,
            MapOverlayZOrderCatalog.DEFAULT_ENABLED,
        )
        // ATNA-170: Recenter + Navigation under the route drawer — defaults on.
        featureFlags.seedIfAbsent(
            FlagKeys.MAP_CONTROLS_UNDER_DRAWER,
            MapControlsUnderDrawerCatalog.DEFAULT_ENABLED,
        )
        // ATNA-133: flat 2D MapView — no dual/3D flash on Settings back / Navigate.
        featureFlags.seedIfAbsent(
            FlagKeys.MAP_FLAT_2D,
            MapFlatPresentationCatalog.DEFAULT_ENABLED,
        )
        // Project Butter: optional JankStats — defaults off.
        featureFlags.seedIfAbsent(
            FlagKeys.JANK_STATS,
            JankStatsCatalog.DEFAULT_ENABLED,
        )
        featureFlags.seedIfAbsent(
            FlagKeys.STOP_CRUD,
            StopCrudCatalog.DEFAULT_ENABLED,
        )
        com.truckie1.app.ui.DailyStartEndCatalog.seedDefault(featureFlags)
        // ATNA-161: view / cancel routes list — defaults on.
        featureFlags.seedIfAbsent(
            FlagKeys.VIEW_CANCEL_ROUTES,
            ViewCancelRoutesCatalog.DEFAULT_ENABLED,
        )
        // ATNA-7: Toll preferences Settings + Valhalla costing — defaults on.
        featureFlags.seedIfAbsent(
            FlagKeys.TOLLS,
            TollsCatalog.DEFAULT_ENABLED,
        )
        // ATNA-131: AU toll-roads pack (Linkt/operator fees + positions) — defaults on.
        featureFlags.seedIfAbsent(
            FlagKeys.AU_TOLL_ROADS_PACK,
            TollRoadCatalog.DEFAULT_ENABLED,
        )
        featureFlags.seedIfAbsent(
            FlagKeys.INDIVIDUAL_TOLL_SELECTION,
            TollRoadSelection.DEFAULT_ENABLED,
        )
        // ATNA-115: owned G-NAF address packs (national state slices) — defaults on.
        featureFlags.seedIfAbsent(
            FlagKeys.OWNED_ADDRESS_PACK,
            OwnedAddressPack.DEFAULT_ENABLED,
        )
        // Project Butter: shared SQLite + FTS suggest — defaults on.
        AddressPackSharedStoreCatalog.seedDefault(featureFlags)
        AddressPackFtsCatalog.seedDefault(featureFlags)
        AddressPackImportThrottleCatalog.seedDefault(featureFlags)
        NearestAddressPackCatalog.seedDefault(featureFlags)
        TiledAddressPackCatalog.seedDefault(featureFlags)
        BoundedViewportAddressTiles.seedDefault(featureFlags)
        PackDownloadCancelCatalog.seedDefault(featureFlags)
        AddressPackDownloadNoticeCatalog.seedDefault(featureFlags)
        IdlePowerSaveCatalog.seedDefault(featureFlags)
        // ATNA-187: atomic pack install + header/schema verify — defaults on.
        PackAtomicInstallCatalog.seedDefault(featureFlags)
        PackReadyCompleteCatalog.seedDefault(featureFlags)
        PackFreeSpaceCatalog.seedDefault(featureFlags)
        PackUpdateScheduleCatalog.seedDefault(featureFlags)
        // ATNA-198: live AU low-bridges pack — defaults on (prod + debug).
        featureFlags.seedIfAbsent(
            FlagKeys.AU_LOW_BRIDGES_PACK,
            AuLowBridgesPack.DEFAULT_ENABLED,
        )
        featureFlags.seedIfAbsent(
            FlagKeys.PACK_DOWNLOAD_TERMS,
            PackDownloadTermsNoticeCatalog.DEFAULT_ENABLED,
        )
        // ATNA-132: vehicle e-TAG serial field — defaults on.
        featureFlags.seedIfAbsent(
            FlagKeys.VEHICLE_ELECTRONIC_TOLL_TAG,
            ElectronicTollTagCatalog.DEFAULT_ENABLED,
        )
        com.truckie1.app.ui.AddressSuggestState.seedDefault(featureFlags)
        // Vehicle definition fields — defaults on. Removes the Mass (t) input.
        com.truckie1.app.profiles.VehicleDefinitionCatalog.seedDefault(featureFlags)
        com.truckie1.app.profiles.ManufacturerFluidDataset.seedDefault(featureFlags)
        com.truckie1.app.profiles.GenericVehicleInformationCatalog.seedDefault(featureFlags)
        // ATNA-96 / ATNA-116 + Project Butter: seed disclaimer + Licenses
        // (seedIfAbsent — no DataStore force-write every cold start).
        StartupDeferCatalog.seedStructuralDefaults(featureFlags)
        val realTour: ActiveTourFacade = RoomActiveTour(db.activeTourDao())
        // ATNA-75: Real (Room vehicles + Room tour) vs Demo (read-only seed).
        dataSource =
            DualModeAppDataSource(
                real =
                RealAppDataSource(
                    vehicles = RoomVehicleProfileRepository(db.vehicleDao()),
                    tour = realTour,
                ),
                demo = DemoAppDataSource.create(),
                flags = featureFlags,
            )
        demoModeController = DemoModeController(flags = featureFlags)
        navigationAppStore = SharedNavigationAppStore(this)
        navigationAppQuery = PackageManagerNavigationAppQuery(packageManager)
        tollPreferenceStore = SharedTollPreferenceStore(this)
        themeAppearanceStore = SharedThemeAppearanceStore(this)
        packUpdateScheduleStore = SharedPackUpdateScheduleStore(this)
        legalBridgeNoticeStore = SharedLegalBridgeNoticeStore(this)
        addressPackDownloadNoticeStore = SharedAddressPackDownloadNoticeStore(this)
        packDownloadTermsNoticeStore = SharedPackDownloadTermsNoticeStore(this)
        // Dogfood: enable shipped capabilities in debug builds only.
        // seedIfAbsent — never clobber persisted Demo / heading-up overrides.
        if (BuildConfig.DEBUG) {
            featureFlags.seedIfAbsent(FlagKeys.VEHICLE_PROFILES, true)
            featureFlags.seedIfAbsent(FlagKeys.MULTI_STOP, true)
            featureFlags.seedIfAbsent(FlagKeys.STOP_CARGO, true)
            featureFlags.seedIfAbsent(FlagKeys.ROUTE_OPTIMIZE, true)
            featureFlags.seedIfAbsent(
                FlagKeys.GEOGRAPHIC_TOUR_ORDER,
                GeographicTourOrderCatalog.ENABLED_BY_DEFAULT_IN_DEBUG,
            )
            featureFlags.seedIfAbsent(FlagKeys.NAV_CHROME, true)
            featureFlags.seedIfAbsent(FlagKeys.MAP_HOME, true)
            featureFlags.seedIfAbsent(FlagKeys.ADDRESS_AUTOCOMPLETE, true)
            featureFlags.seedIfAbsent(FlagKeys.GNAF_ADDRESS_GEOCODE, true)
            featureFlags.seedIfAbsent(FlagKeys.MAP_LOCATION_PUCK, true)
            featureFlags.seedIfAbsent(FlagKeys.MAP_HEADING_UP, true)
            featureFlags.seedIfAbsent(FlagKeys.MAP_STREET_LABELS, true)
            featureFlags.seedIfAbsent(FlagKeys.ROUTE_START_END, true)
            featureFlags.seedIfAbsent(FlagKeys.NAVIGATE, true)
            featureFlags.seedIfAbsent(
                FlagKeys.NAVIGATE_REUSE_COMPUTED_ROUTE,
                NavigateReuseComputedRouteCatalog.ENABLED_BY_DEFAULT_IN_DEBUG,
            )
            featureFlags.seedIfAbsent(
                FlagKeys.GOOGLE_MAPS_ROUTE_HANDOFF,
                GoogleMapsRouteHandoffCatalog.ENABLED_BY_DEFAULT_IN_DEBUG,
            )
            featureFlags.seedIfAbsent(
                FlagKeys.NAVIGATE_LOCATION_POINTER,
                NavigateLocationPointerCatalog.ENABLED_BY_DEFAULT_IN_DEBUG,
            )
            featureFlags.seedIfAbsent(FlagKeys.BRIDGE_MARKERS, true)
            featureFlags.seedIfAbsent(FlagKeys.STOP_MARKERS, true)
            featureFlags.seedIfAbsent(FlagKeys.MAP_ROUTE_POLYLINE, true)
            featureFlags.seedIfAbsent(
                FlagKeys.MAP_OVERLAY_Z_ORDER,
                MapOverlayZOrderCatalog.ENABLED_BY_DEFAULT_IN_DEBUG,
            )
            featureFlags.seedIfAbsent(
                FlagKeys.MAP_FLAT_2D,
                MapFlatPresentationCatalog.ENABLED_BY_DEFAULT_IN_DEBUG,
            )
            featureFlags.seedIfAbsent(
                FlagKeys.VALHALLA_LIVE,
                ValhallaLiveCatalog.ENABLED_BY_DEFAULT_IN_DEBUG,
            )
            featureFlags.seedIfAbsent(
                FlagKeys.VALHALLA_OPTIMIZED,
                ValhallaOptimizedCatalog.ENABLED_BY_DEFAULT_IN_DEBUG,
            )
            featureFlags.seedIfAbsent(FlagKeys.PATH_BLOCK_DETOUR, true)
            featureFlags.seedIfAbsent(FlagKeys.NEXT_DESTINATION_DISPLAY, true)
            featureFlags.seedIfAbsent(FlagKeys.VERIFIED_CBD_CLEARANCES, true)
            featureFlags.seedIfAbsent(FlagKeys.QUEENSLAND_RAIL_CLEARANCES, true)
            featureFlags.seedIfAbsent(FlagKeys.W5_8_LOW_ONLY, true)
            featureFlags.seedIfAbsent(FlagKeys.TMR_STRUCTURE_CLEARANCES, true)
            featureFlags.seedIfAbsent(FlagKeys.BCC_ROAD_HEIGHT_RESTRICTIONS, true)
            featureFlags.seedIfAbsent(FlagKeys.VEHICLE_HEIGHT_BRIDGE_FILTER, true)
            featureFlags.seedIfAbsent(FlagKeys.BRIDGE_PASSAGE, true)
            // Demo mode stays off unless persisted / Settings opt-in.
            if (DemoModeCatalog.ENABLED_BY_DEFAULT_IN_DEBUG) {
                featureFlags.seedIfAbsent(FlagKeys.DEMO_MODE, true)
            }
            // Offline maps / Android Auto / NHVR overlay stay off (ATNA-95) —
            // see OfflineMapsCatalog / AndroidAutoCatalog / NhvrOverlayCatalog
            // ENABLED_BY_DEFAULT_IN_DEBUG = false. Do not seed those FlagKeys here.
            // CabView redesign: on in debug; prod seed waits for approval.
            featureFlags.seedIfAbsent(
                FlagKeys.CABVIEW_REDESIGN,
                CabViewCatalog.ENABLED_BY_DEFAULT_IN_DEBUG,
            )
        }
        // AU bridge pack: local-first (bundled sample → disk cache). loadActive
        // never networks; refresh only when a newer remote version is advertised.
        // ff_au_low_bridges_pack → HTTPS GitHub Release asset (shared OSS schema).
        bridgePackRepository =
            NotifyingBridgePackRepository(
                inner =
                CachedBridgePackRepository(
                    context = this,
                    downloader = AuLowBridgesPack.downloaderFor(featureFlags),
                    atomicInstall = PackAtomicInstallCatalog.isEnabled(featureFlags),
                    readyComplete = PackReadyCompleteCatalog.isEnabled(featureFlags),
                ),
                onDownloaded = {
                    packDownloadTermsNoticeStore.markPending(PackDownloadKind.BRIDGE)
                },
            )
        // Bridge/toll remote refresh: PackUpdateCheckWorker (WorkManager) after
        // app load — never raw Thread from Application.onCreate (ATNA-187).
        // AU toll-roads pack: local-first (one national bundled sample → disk cache).
        // loadActive never networks; refresh only when a newer remote is advertised.
        tollRoadPackRepository =
            NotifyingTollRoadPackRepository(
                inner =
                CachedTollRoadPackRepository(
                    context = this,
                    downloader = AuTollRoadsPack.downloaderFor(featureFlags),
                    atomicInstall = PackAtomicInstallCatalog.isEnabled(featureFlags),
                    readyComplete = PackReadyCompleteCatalog.isEnabled(featureFlags),
                ),
                onDownloaded = {
                    packDownloadTermsNoticeStore.markPending(PackDownloadKind.TOLL)
                },
            )
        // AU G-NAF address packs: local-first bootstrap → WorkManager import
        // (nearest-first, resumable checkpoints). Not tied to any screen.
        addressPackImportLocation =
            PrefsAddressPackImportLocationSource(
                context = this,
                // Vehicle profiles do not yet store jurisdiction; location / default order apply.
                registrationStateProvider = { null },
            )
        addressPackSelectionStore = PrefsAddressPackSelectionStore(this)
        addressTileSelectionStore = PrefsAddressTileSelectionStore(this)
        if (OwnedAddressPack.isEnabled(featureFlags)) {
            seedDefaultAddressPackSelection()
            addressPackRepository = newAddressPackRepository()
        }
        // First-run G-NAF import starts from MainActivity after the app is loaded
        // (features/address_pack_first_run_start.feature) — not Application.onCreate.
    }

    /**
     * When nearest-pack-only is on, seed requested states from last-known
     * location (Brisbane default). Never shrinks an existing requested set.
     */
    fun seedDefaultAddressPackSelection() {
        if (!OwnedAddressPack.isEnabled(featureFlags)) return
        if (TiledAddressPackCatalog.isEnabled(featureFlags)) {
            val cacheDir = java.io.File(filesDir, CachedAddressPackRepository.CACHE_DIR_NAME)
            val catalog = addressTileCatalog ?: AddressTileCatalogLoader.loadCached(cacheDir)
            if (catalog != null) {
                bindAddressTileCatalog(catalog)
                val tiles = AddressTileSelector.firstRunTiles(
                    catalog,
                    addressPackImportLocation.lastKnownLocation(),
                )
                addressTileSelectionStore.ensureRequested(tiles.map { it.tileId })
                return
            }
        }
        if (!NearestAddressPackCatalog.isEnabled(featureFlags)) {
            addressPackSelectionStore.ensureRequested(OwnedAddressPack.AU_STATES)
            return
        }
        val selected =
            NearestAddressPackSelector.selectStates(
                location = addressPackImportLocation.lastKnownLocation(),
                flags = featureFlags,
            )
        addressPackSelectionStore.ensureRequested(selected)
    }

    /**
     * First-run / resume: enqueue G-NAF import after the activity is interactive.
     * Enqueue failure marks Failed so the download pill and Settings can Retry.
     */
    fun startAddressPackImportAfterAppLoad() {
        if (!OwnedAddressPack.isEnabled(featureFlags)) return
        if (addressPackRepository == null) {
            addressPackRepository = newAddressPackRepository()
        }
        seedDefaultAddressPackSelection()
        AddressPackImportStartGate.ensureStartedAfterAppLoad(
            progress = addressPackImport,
            enabled = true,
            enqueue = { AddressPackImportWorker.enqueue(this) },
        )
    }

    /** CabView Failed → Retry for address pack download/import. */
    fun retryAddressPackImport() {
        if (!OwnedAddressPack.isEnabled(featureFlags)) return
        PackDownloadCancelSession.clear()
        if (addressPackRepository == null) {
            addressPackRepository = newAddressPackRepository()
        }
        runCatching { AddressPackImportWorker.enqueue(this, replace = true) }
            .onFailure { AddressPackImportStartGate.markEnqueueFailed(addressPackImport) }
    }

    /** Stop the in-progress pack download. Finished packs stay installed. */
    fun cancelPackDownloads() {
        PackDownloadCancelActions.cancel(this)
    }

    /**
     * Settings / missing-pack prompt: request one more state and enqueue import.
     * Returns false when the flag stack does not offer on-demand packs.
     */
    fun requestAddressPackTiles(
        tileIds: Collection<String>,
        resumeAfterCancel: Boolean = true,
    ): Boolean {
        if (!TiledAddressPackCatalog.isEnabled(featureFlags)) return false
        val ids = tileIds.map { it.trim() }.filter { it.startsWith("g50_") }
        if (ids.isEmpty()) return false
        if (!PackDownloadCancelActions.prepareTileRequest(resumeAfterCancel)) return false
        addressTileSelectionStore.ensureRequested(ids)
        if (addressPackRepository == null) {
            addressPackRepository = newAddressPackRepository()
        }
        runCatching { AddressPackImportWorker.enqueue(this, replace = false) }
            .onFailure { AddressPackImportStartGate.markEnqueueFailed(addressPackImport) }
        return true
    }

    fun requestTilesForViewport(
        minLat: Double,
        minLon: Double,
        maxLat: Double,
        maxLon: Double,
    ): Boolean = packDownloadRequestTilesForViewport(minLat, minLon, maxLat, maxLon)

    fun requestTilesForTravel(location: GeoPoint): Boolean = packDownloadRequestTilesForTravel(location)

    fun requestTilesForRoute(points: List<GeoPoint>): Boolean = packDownloadRequestTilesForRoute(points)

    fun requestAddressPackState(state: String): Boolean {
        if (TiledAddressPackCatalog.isEnabled(featureFlags) &&
            cachedAddressTileCatalog() != null
        ) {
            return false
        }
        if (!NearestAddressPackCatalog.shouldOfferOnDemandPacks(featureFlags)) return false
        val normalized = state.trim().uppercase()
        if (normalized !in OwnedAddressPack.AU_STATES) return false
        PackDownloadCancelSession.clear()
        addressPackSelectionStore.requestState(normalized)
        if (addressPackRepository == null) {
            addressPackRepository = newAddressPackRepository()
        }
        runCatching { AddressPackImportWorker.enqueue(this, replace = false) }
            .onFailure { AddressPackImportStartGate.markEnqueueFailed(addressPackImport) }
        return true
    }

    /**
     * States with a completed on-device G-NAF import (Settings Installed rows).
     * Prefs mirror only — never opens SQLite on the calling thread (ANR-safe).
     */
    fun installedAddressPackStates(): Set<String> {
        if (!OwnedAddressPack.isEnabled(featureFlags)) return emptySet()
        return addressPackSelectionStore.installedStates()
    }

    private fun newAddressPackRepository(): AddressPackRepository {
        val shared = AddressPackSharedStoreCatalog.isEnabled(featureFlags)
        val inner =
            CachedAddressPackRepository(
                context = this,
                downloader = OwnedAddressPack.downloaderFor(featureFlags),
                sqliteStoreFactory =
                if (shared) {
                    { sharedAddressPackSqlite() }
                } else {
                    {
                        AddressPackSqliteStore.open(
                            context = this,
                            ftsEnabled = AddressPackFtsCatalog.isEnabled(featureFlags),
                        )
                    }
                },
                onSqliteCheckpoint = { _, rows ->
                    addressPackImport.importRowsProgress(rowsCommitted = rows)
                },
                atomicInstall = PackAtomicInstallCatalog.isEnabled(featureFlags),
                readyComplete = PackReadyCompleteCatalog.isEnabled(featureFlags),
                freeSpaceEnabled = PackFreeSpaceCatalog.isEnabled(featureFlags),
            )
        return NotifyingAddressPackRepository(
            inner = inner,
            onDownloaded = {
                packDownloadTermsNoticeStore.markPending(PackDownloadKind.ADDRESS)
            },
        )
    }
}
