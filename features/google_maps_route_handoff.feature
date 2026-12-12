Feature: Google Maps route handoff
  As a single-owner-operator driver
  I want Navigate to hand off start, ordered intermediate stops, and end to Google Maps
  So that I get turn-by-turn while Truckie still draws the constrained in-app route

  # ATNA-134 / ATNA-148. Polish/extend existing Navigate post-route handoff —
  # never replace in-app PathRouter / Valhalla. Product toggle:
  # ff_google_maps_route_handoff (defaults on). Requires ff_navigate. Settings
  # navigation_app_package still gates whether an external app opens; when
  # Google Maps is selected and the flag is on, the intent carries origin +
  # ordered intermediates + destination and launches eagerly from the stop
  # sequence (does not wait on Valhalla compose). Out of scope: Android Auto,
  # offline.

  @ff_google_maps_route_handoff @ff_navigate
  Scenario: Google Maps route handoff is feature-flagged and defaults on
    Given a fresh app start
    Then ff_google_maps_route_handoff is on
    And Navigate still always computes the constrained PathRouter path in-app
    And Google Maps never replaces in-app routing
    And handoff launches before in-app PathRouter Ready when Maps is selected

  @ff_google_maps_route_handoff @ff_navigate @ff_navigate_multi_stop
  Scenario: Navigate hands off start ordered stops and end to Google Maps
    Given ff_navigate and ff_google_maps_route_handoff are enabled
    And an active route with verified start, ordered intermediate stops, and end
    And Settings navigation_app_package is Google Maps
    When the driver taps Navigate
    Then Truckie opens Google Maps with origin equal to route start
    And intermediate waypoints match the ordered intermediate stops
    And destination equals route end
    And PathRouter / ActiveTourPath computes the constrained tour in-app in parallel
    And the path is drawn on the MapLibre map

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

  # ATNA-148: Demo (and cold-cache) Navigate was waiting on serial Valhalla
  # PathRouter legs before launching Maps — 30s–1min on FOSSGIS. Handoff only
  # needs the verified stop sequence; launch immediately while in-app path draws.
  @ff_google_maps_route_handoff @ff_navigate @ff_demo_mode
  Scenario: Demo Navigate opens Google Maps without waiting for PathRouter
    Given ff_navigate and ff_google_maps_route_handoff are enabled
    And Demo mode is on with the seeded SEQ route
    And Settings navigation_app_package is Google Maps
    When the driver taps Navigate
    Then Truckie launches the Google Maps handoff intent immediately from the route stop sequence
    And PathRouter / Valhalla in-app tour composition continues in parallel for MapLibre
    And the handoff does not wait for a second full route recompute
