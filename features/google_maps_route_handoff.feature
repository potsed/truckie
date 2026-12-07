Feature: Google Maps route handoff
  As a single-owner-operator driver
  I want Navigate to hand off start, ordered intermediate stops, and end to Google Maps
  So that I get turn-by-turn after Truckie has already computed the constrained in-app route

  # ATNA-134. Polish/extend existing Navigate post-route handoff — never replace
  # in-app PathRouter / Valhalla. Product toggle: ff_google_maps_route_handoff
  # (defaults on). Requires ff_navigate. Settings navigation_app_package still
  # gates whether an external app opens; when Google Maps is selected and the
  # flag is on, the intent carries origin + ordered intermediates + destination.
  # Out of scope: Navigate redraw reuse (ATNA-135 / #97), Android Auto, offline.

  @ff_google_maps_route_handoff @ff_navigate
  Scenario: Google Maps route handoff is feature-flagged and defaults on
    Given a fresh app start
    Then ff_google_maps_route_handoff is on
    And Navigate still always computes the constrained PathRouter path in-app first
    And Google Maps never replaces in-app routing

  @ff_google_maps_route_handoff @ff_navigate @ff_navigate_multi_stop
  Scenario: Navigate hands off start ordered stops and end to Google Maps
    Given ff_navigate and ff_google_maps_route_handoff are enabled
    And an active route with verified start, ordered intermediate stops, and end
    And Settings navigation_app_package is Google Maps
    When the driver taps Navigate
    Then PathRouter / ActiveTourPath computes the constrained tour in-app first
    And the path is drawn on the MapLibre map
    And Truckie opens Google Maps with origin equal to route start
    And intermediate waypoints match the ordered intermediate stops
    And destination equals route end

  @ff_google_maps_route_handoff @ff_navigate
  Scenario: Flag off keeps destination-only external handoff
    Given ff_navigate is enabled and ff_google_maps_route_handoff is off
    And Settings navigation_app_package is Google Maps
    When the driver taps Navigate on a multi-stop route
    Then PathRouter still computes the constrained path in-app
    And the external handoff intent uses destination only

  @ff_google_maps_route_handoff @ff_navigate
  Scenario: In-app Settings selection never opens Google Maps
    Given ff_navigate and ff_google_maps_route_handoff are enabled
    And Settings navigation_app_package is Truckie in-app
    When the driver taps Navigate
    Then the constrained path is shown on MapLibre
    And no external navigation intent is launched
