Feature: Valhalla native optimized route for Optimise
  As a single-owner-operator driver
  I want Optimise to use Valhalla /optimized_route when live
  So that stop order follows the road network without zig-zag and finishes in one call

  # ATNA-124. Preferences: native library first — Valhalla optimized-route API
  # (https://valhalla.github.io/valhalla/api/optimized/) over client-side
  # geographicTourOrder + N× /route permutations. Start and end stay fixed;
  # intermediate stops reorder. Truck costing + vehicle dims. Shape polyline6.
  # Degraded fallback: PathRouter geographic tour only when live optimized
  # client is absent (stub / flag off) — never dual with live Valhalla (ATNA-127).

  @ff_route_optimize @ff_valhalla_live @ff_valhalla_optimized
  Scenario: Optimise uses one /optimized_route call when live Valhalla is available
    Given feature flag "ff_route_optimize" is enabled
    And feature flag "ff_valhalla_live" is enabled
    And feature flag "ff_valhalla_optimized" is enabled
    And live Valhalla PathRouter credentials resolve a base URL
    And a tour with verified start, at least two intermediate stops, and end
    When I optimise for the active vehicle
    Then MultiStopTourComposer calls Valhalla /optimized_route once
    And it does not issue per-permutation /route legs for stop order
    And start and end remain anchored
    And intermediate stops may be reordered via trip.locations original_index
    And the result includes a road-network path with truck costing and polyline6 shape

  @ff_route_optimize @ff_valhalla_optimized
  Scenario: Live optimized blocked does not dual with geographic tour
    Given feature flag "ff_valhalla_optimized" is enabled
    And a live OptimizedTourRouter is wired
    And Valhalla /optimized_route returns blocked
    When I optimise a multi-stop tour
    Then MultiStopTourComposer does not run geographic PathRouter permutations
    And Optimise returns Blocked (no zig-zag seed-order dual)

  @ff_route_optimize @ff_valhalla_optimized
  Scenario: Geographic PathRouter tour only when live optimized client is absent
    Given feature flag "ff_valhalla_optimized" is enabled
    And live OptimizedTourRouter is null (stub PathRouter)
    When I optimise a multi-stop tour
    Then MultiStopTourComposer uses the PathRouter geographic tour path
    And Optimise still returns a feasible ordered tour when PathRouter can compose one

  @ff_valhalla_optimized
  Scenario: Valhalla optimized Optimise is feature-flagged
    Given feature flag "ff_valhalla_optimized" is disabled
    Then MultiStopTourComposer does not call /optimized_route
    And when the flag is enabled in debug dogfood the native Optimise path is preferred

  # ATNA-125 / ATNA-127. Uncleared under-bridges → budgeted exclude_polygons
  # (Valhalla circumference ≤ 10000 m). Over-deck OK. Unsafe shape keeps
  # Valhalla visit order and recomposes via PathBlockDetour.
  @ff_route_optimize @ff_valhalla_optimized @ff_bridge_passage
  Scenario: Optimized tour excludes budgeted uncleared low under-bridges
    Given feature flag "ff_valhalla_optimized" is enabled
    And feature flag "ff_bridge_passage" is enabled
    And pack under-bridges include many the active vehicle cannot clear
    And pack over-deck bridges the vehicle may drive across
    When I optimise via Valhalla /optimized_route
    Then the request includes exclude_polygons for corridor uncleared under-bridges only
    And exclude_polygons stay within Valhalla circumference budget
    And bridges on intentional stop access are not excluded
    And truck costing still carries vehicle height / clearance
    And over-deck bridges are not excluded
    And if the returned shape still under-passes an uncleared bridge
    Then MultiStopTourComposer keeps the Valhalla visit order
    And recomposes geometry with PathRouter PathBlockDetour (no geographic re-sort)

  # ATNA-126 / ATNA-127. Polyline + stop pins must share visit order after Optimise.
  @ff_route_optimize @ff_valhalla_optimized @ff_demo_mode @ff_stop_markers
  Scenario: Optimise persists visit order to demo Route stops and map pins
    Given feature flag "ff_valhalla_optimized" is enabled
    And Demo mode is on with the seeded SEQ tour (Lytton before Hemmant)
    When Optimise returns a reordered tour (Hemmant before Lytton)
    Then tripSession.replaceStops persists that permutation on the demo tour
    And Route.stops list order and stop.order match the visit sequence
    And map stop pin numbers renumber (former pin 3 becomes 2, former 2 becomes 3)
    And the Optimise polyline cache still uses the optimized path
    And south Hemmant is visited before Lytton when Valhalla road-order says so
