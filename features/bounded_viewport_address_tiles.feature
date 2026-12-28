Feature: Bound map-viewport G-NAF tile requests
  As a Truckie driver
  I want zooming out or panning a wide map view to stop requesting address tiles
  So that a national view does not enqueue the published G-NAF tile catalog

  # Product toggle: ff_bounded_viewport_address_tiles (defaults on).
  # Nearby first-run stays the 250 km disk. Route create and a missing
  # verified address still request their own tiles. Pack acknowledgment
  # popups are unchanged.

  @ff_bounded_viewport_address_tiles @ff_tiled_address_packs
  Scenario: Feature flag defaults on
    Given feature flag "ff_bounded_viewport_address_tiles" defaults on
    Then a wide map viewport does not request address tiles

  @ff_bounded_viewport_address_tiles @ff_tiled_address_packs
  Scenario: Zoomed-out Australia view does not request the national tile set
    Given ff_bounded_viewport_address_tiles is enabled
    And ff_tiled_address_packs is enabled
    And installed tiles cover the Brisbane first-run disk
    When the driver zooms out so the visible map covers Australia
    Then no address tile ids are requested from that viewport

  @ff_bounded_viewport_address_tiles @ff_tiled_address_packs
  Scenario: Panning a wide view does not request the national tile set
    Given ff_bounded_viewport_address_tiles is enabled
    And ff_tiled_address_packs is enabled
    When the driver pans a map view whose span is wider than 250 km
    Then no address tile ids are requested from that viewport

  @ff_bounded_viewport_address_tiles @ff_tiled_address_packs
  Scenario: Nearby map pan still requests missing viewport tiles
    Given ff_bounded_viewport_address_tiles is enabled
    And installed tiles cover the current nearby view
    When the driver pans the map onto an uncovered nearby tile
    Then those missing nearby viewport tile ids are requested

  @ff_bounded_viewport_address_tiles @ff_tiled_address_packs
  Scenario: Nearby travel still requests the 250 km disk
    Given ff_bounded_viewport_address_tiles is enabled
    And installed tiles cover only the previous location
    When the driver travels into an uncovered 250 km disk
    Then the missing tiles around the new location are requested

  @ff_bounded_viewport_address_tiles @ff_tiled_address_packs
  Scenario: Route create still requests missing corridor tiles
    Given ff_bounded_viewport_address_tiles is enabled
    And installed tiles cover only the start
    When the driver creates a route whose corridor leaves those tiles
    Then the missing corridor tile ids are requested

  @ff_bounded_viewport_address_tiles @ff_tiled_address_packs
  Scenario: Missing verified address still requests its covering tile
    Given ff_bounded_viewport_address_tiles is enabled
    And the tile covering a verified address is not installed
    When the driver verifies that address
    Then Truckie still names that missing tile for download

  @ff_bounded_viewport_address_tiles @ff_tiled_address_packs
  Scenario: Brisbane first run stays the 250 km tile set
    Given ff_bounded_viewport_address_tiles is enabled
    And ff_tiled_address_packs is enabled
    When cold start plans address pack downloads for Brisbane
    Then only tiles in the 250 km radius are requested

  @ff_bounded_viewport_address_tiles
  Scenario: Flag off keeps previous wide-viewport tile requests
    Given ff_bounded_viewport_address_tiles is disabled
    And ff_tiled_address_packs is enabled
    When the driver pans a map view whose span is wider than 250 km
    Then the missing tiles intersecting that viewport are requested
