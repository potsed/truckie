Feature: Download and upsert G-NAF tiles into the on-device database
  As a Truckie driver
  I want each downloaded tile upserted into the same SQLite address index
  So that search stays one G-NAF path and other tiles stay usable

  @ff_tiled_address_packs
  Scenario: Two tiles import and both remain searchable
    Given two tiny fixture tiles
    When both tiles download and upsert
    Then suggest hits addresses from both tiles
    And reimporting tile A does not remove tile B rows
    And autocomplete treats imported tiles as G-NAF coverage even when state_meta is empty

  @ff_tiled_address_packs
  Scenario: Failed tile is not Ready
    Given tile A is imported
    When tile B fails hash verification
    Then the planned set is not Ready
    And tile A remains searchable

  @ff_tiled_address_packs
  Scenario: Ready only when every planned tile matches version
    Given a planned set of two tiles
    When only one tile has matching tile_meta
    Then the planned set is not Ready

  @ff_tiled_address_packs
  Scenario: Flag off keeps whole-state import
    Given ff_tiled_address_packs is disabled
    When address packs import
    Then state_meta import behaviour is unchanged

  @ff_tiled_address_packs @ff_pack_atomic_install
  Scenario: Published tile envelope imports under atomic install
    Given ff_tiled_address_packs is enabled
    And ff_pack_atomic_install is enabled
    And a tiny published tile envelope with version and schemaVersion and no generatedAt
    When the tile downloads, inflates, and upserts
    Then the tile version is recorded in tile_meta
    And the address-pack import is not Failed for missing generatedAt
    And a state pack body that omits generatedAt is still rejected by PackFileVerifier
