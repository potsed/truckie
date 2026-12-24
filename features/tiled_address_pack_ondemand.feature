Feature: On-demand G-NAF tile download
  As a Truckie driver
  I want missing tiles fetched when I route, pan, or pick an address outside installed tiles
  So that extra G-NAF data arrives only as needed

  @ff_tiled_address_packs
  Scenario: First run does not pull whole-state packs
    Given ff_tiled_address_packs is enabled
    And the tile catalog is available
    When cold start plans address pack downloads
    Then only tiles in the 250 km radius are requested
    And QLD plus NSW whole-state packs are not requested

  @ff_tiled_address_packs
  Scenario: Route create requests missing corridor tiles
    Given installed tiles cover only the start
    When the driver creates a route whose corridor leaves those tiles
    Then the missing corridor tile ids are requested

  @ff_tiled_address_packs
  Scenario: Travel requests missing tiles around the new location
    Given installed tiles cover only the previous location
    When the driver travels into an uncovered 250 km disk
    Then the missing tiles around the new location are requested

  @ff_tiled_address_packs
  Scenario: Map pan requests missing viewport tiles
    Given installed tiles cover the current view
    When the driver pans the map onto uncovered tiles
    Then those missing viewport tile ids are requested

  @ff_tiled_address_packs
  Scenario: Missing tile for a verified address prompts download
    Given ff_tiled_address_packs is enabled
    And the tile covering a verified WA address is not installed
    When the driver verifies that address
    Then Truckie prompts to download the missing tile
    And accepting requests that tile and enqueues import

  @ff_tiled_address_packs
  Scenario: Flag off keeps state-pack missing prompt
    Given ff_tiled_address_packs is disabled
    And ff_nearest_address_pack_only is enabled
    When a verified address needs an uninstalled state pack
    Then the existing state-pack prompt is used
