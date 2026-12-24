Feature: Tiled G-NAF address pack catalog
  As a Truckie owner-operator
  I want G-NAF addresses published as a fixed ~50 km grid of tiles
  So that the app can download only the tiles it needs

  # ATNA-196 — ff_tiled_address_packs
  # Tile scheme: fixed grid, about 50 km. No ABS / electorate / region names.
  # One G-NAF search path. G-NAF attribution stays on the catalog.
  # Flag off keeps whole-state packs.

  @ff_tiled_address_packs
  Scenario: Feature flag key is documented
    Given a fresh Truckie install with no persisted flag overrides
    Then ff_tiled_address_packs is the tiled pack flag key
    And TiledAddressPackCatalog.TILE_KM is 50
    And TiledAddressPackCatalog.RADIUS_KM is 250

  @ff_tiled_address_packs
  Scenario: Fixture points map to deterministic tile ids
    Given two G-NAF fixture addresses more than 50 km apart
    When the tile publisher assigns tile ids
    Then each address lands in a stable g50_<latIndex>_<lonIndex> id
    And the two addresses are in different tiles

  @ff_tiled_address_packs
  Scenario: Catalog lists bytes, sha256, version, and bbox
    Given a published tile catalog
    Then each tile entry has tileId, bbox, version, url, bytes, sha256, and recordCount
    And the catalog records G-NAF licence attribution
    And the catalog does not require region or electorate names

  @ff_tiled_address_packs
  Scenario: Flag off ignores the tile catalog
    Given ff_owned_address_pack is enabled
    And ff_tiled_address_packs is disabled
    When cold start plans address pack downloads
    Then whole-state G-NAF packs are selected as today
