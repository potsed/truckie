Feature: Navigate reuses already-computed constrained route
  As a single-owner-operator driver
  I want Navigate to reuse the PathRouter tour already drawn on the home map
  So that tapping Navigate does not recalculate or redraw the route from scratch

  # ATNA-135. Polish only — reuse MapRoutePolylineSession Optimise / preview
  # geometry via ActiveTourPath (existing optimisedPath preference). No new
  # navigation stack. Product toggle: ff_navigate_reuse_computed_route
  # (defaults on). Requires ff_navigate + ff_navigate_multi_stop.
  # Out of scope: Google Maps handoff (ATNA-134), Android Auto, offline packs.

  @ff_navigate_reuse_computed_route @ff_navigate @ff_navigate_multi_stop
  Scenario: Navigate reuse is feature-flagged and defaults on
    Given a fresh app start
    Then ff_navigate_reuse_computed_route is on
    And Navigate prefers MapRoutePolylineSession constrained geometry when present
    And PathRouter is not called again for a full tour recalculation

  @ff_navigate_reuse_computed_route @ff_navigate @ff_map_route_polyline
  Scenario: Navigate reuses home preview path without PathRouter recalculation
    Given ff_navigate, ff_navigate_multi_stop, and ff_navigate_reuse_computed_route are enabled
    And the home map has already composed a constrained preview path for the active route
    When the driver taps Navigate
    Then Navigate uses that same preview RoutePath geometry
    And MultiStopTourComposer / PathRouter is not invoked for a full tour recompose

  @ff_navigate_reuse_computed_route @ff_navigate
  Scenario: Navigate reuses Optimise cache when present
    Given ff_navigate and ff_navigate_reuse_computed_route are enabled
    And Optimise has cached a multi-stop tour path for the active route
    When the driver taps Navigate
    Then Navigate uses that same optimised tour geometry
    And no full PathRouter tour recalculation runs

  @ff_navigate_reuse_computed_route @ff_navigate
  Scenario: Identical reused geometry does not bump polyline redraw
    Given ff_navigate_reuse_computed_route is enabled
    And Navigate reuses the same constrained points already on the map
    When Navigate becomes Ready
    Then the map polyline revision is not bumped solely to redraw identical points

  @ff_navigate_reuse_computed_route
  Scenario: Without a cached constrained path Navigate still composes via ActiveTourPath
    Given ff_navigate_reuse_computed_route is enabled
    And MapRoutePolylineSession has no Optimise or preview path
    When the driver taps Navigate
    Then ActiveTourPath composes ordered PathRouter legs as before
