Feature: Navigate and Optimise polylines follow road network geometry
  As a single-owner-operator driver
  I want Truckie route lines to follow the road network
  So that Navigate and Optimise show real road paths, not straight stubs

  # ATNA-113 / ATNA-123. Root cause on main before dogfood fix: missing live
  # endpoint → StubPathRouter linear interpolate (straight geometry).
  # Engine: Valhalla truck costing. Interim dogfood (no secrets): FOSSGIS
  # public Valhalla (AU coverage). Optional: Simple Routing via API key
  # (NA/EU free tier — not AU). Long-term: OCI self-host / on-device tiles.
  # GraphHopper removed; Valhalla is the sole live PathRouter.
  # Flag: ff_valhalla_live (+ ff_async_routing_io). Docs: docs/valhalla-live.md

  @ff_valhalla_live @ff_map_route_polyline @ff_route_optimize @ff_navigate
  Scenario: FOSSGIS public interim when no secrets (AU dogfood)
    Given feature flag "ff_valhalla_live" is enabled
    And feature flag "ff_async_routing_io" is enabled
    And VALHALLA_API_KEY and VALHALLA_BASE_URL are unset
    When ValhallaLiveCatalog resolves the endpoint
    Then effectiveBaseUrl defaults to https://valhalla1.openstreetmap.de
    And ValhallaPathRouterFactory selects LiveValhallaPathRouter without Bearer
    And RoutePath.source is valhalla-live (road-network geometry, truck costing)
    And Create / Optimise / Navigate share the same PathRouter
    And home sheet shows no degraded stub notice

  @ff_valhalla_live
  Scenario: Hosted Simple Routing when API key is set
    Given feature flag "ff_valhalla_live" is enabled
    And VALHALLA_API_KEY is configured (secrets.properties / env / gradle)
    And VALHALLA_BASE_URL is unset
    When ValhallaLiveCatalog resolves credentials
    Then effectiveBaseUrl defaults to https://api.simplerouting.io/valhalla
    And ValhallaPathRouterFactory selects LiveValhallaPathRouter with Bearer apiKey
    And dogfoodAuCoverageNotes warn that Simple Routing free tier is NA/EU not AU

  @ff_valhalla_live
  Scenario: Self-hosted or offline tiles swap leaves the same LiveValhallaPathRouter
    Given QLD/SEQ Valhalla tiles are available via infra/oci-valhalla or on-device host
    When VALHALLA_BASE_URL is set to https://vh.example.com
    And VALHALLA_API_KEY is cleared
    Then LiveValhallaPathRouter calls {base}/route without Authorization
    And ValhallaLiveCatalog.selfHostedSwapSteps documents the cutover
    And OciValhallaHostCatalog.buildConfigWiringSteps lists secrets/local.properties

  @ff_valhalla_live
  Scenario: Live flag off falls back to stub and surfaces degraded notice
    Given feature flag "ff_valhalla_live" is disabled
    When ValhallaPathRouterFactory resolves via TruckieApp.pathRouter
    Then StubPathRouter is selected
    And ValhallaLiveCatalog reports degraded stub (not road network)
    And OptimizeResultSummary / Settings / home sheet label the path as degraded stub
    And stub PathRouter geometry is colinear start→end interpolate

  @ff_valhalla_live
  Scenario: Live PathRouter decodes Valhalla encoded polylines (precision 6)
    Given a Valhalla /route trip response with leg shape strings
    When LiveValhallaPathRouter parses the response
    Then coordinates are decoded into RoutePath points (≥2)
    And RoutePath.source is valhalla-live
