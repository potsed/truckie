Feature: Select tiled G-NAF packs for a 250 km radius
  As a Truckie driver
  I want first install to cover a 500 km diameter around me
  So that I download only nearby tiles instead of whole states

  # 250 km radius = 500 km diameter. Brisbane default when there is no fix.
  # Size preview sums manifest bytes. Corridor default 30 km. Pan uses viewport bbox.

  @ff_tiled_address_packs
  Scenario: Brisbane 250 km disk selects a stable tile set
    Given ff_tiled_address_packs is enabled
    And the driver's location is Brisbane
    When first-run tile selection runs
    Then every selected tile bbox intersects the 250 km disk
    And a tile whose bbox is fully outside 250 km is omitted
    And the selected tile ids are stable for that location

  @ff_tiled_address_packs
  Scenario: No location falls back to Brisbane
    Given ff_tiled_address_packs is enabled
    And no last-known location is available
    When first-run tile selection runs
    Then selection uses the Brisbane default centre

  @ff_tiled_address_packs
  Scenario: Size preview sums catalog bytes
    Given a fixture tile catalog with known bytes
    When size preview runs for a selected tile set
    Then the preview bytes equal the sum of those tiles
    And the preview omits MB when any selected tile lacks bytes

  @ff_tiled_address_packs
  Scenario: Route corridor selects intersecting tiles
    Given a route polyline
    When corridor selection runs with a 30 km buffer
    Then tiles whose bbox intersects the corridor are selected

  @ff_tiled_address_packs
  Scenario: Map viewport selects intersecting tiles
    Given a map bounding box
    When viewport selection runs
    Then tiles whose bbox intersects the viewport are selected
