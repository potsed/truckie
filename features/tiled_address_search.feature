Feature: Search imported G-NAF tiles
  As a driver whose tiled G-NAF packs have imported
  I want address search to find premises from those tiles
  So that Kallangur and other imported rows resolve from G-NAF, not invented data

  # ff_owned_address_pack + ff_tiled_address_packs (both default on).
  # Tile import writes tile_meta, not state_meta.
  # G-NAF stays the source of truth. Nominatim is typeahead only until G-NAF resolves.
  # Do not invent addresses.

  @ff_tiled_address_packs @ff_owned_address_pack
  Scenario: Imported tiles are G-NAF coverage even when state_meta is empty
    Given a fixture tile has been upserted into the on-device G-NAF SQLite index
    And tile_meta lists that tile
    And state_meta is empty
    When the driver types a premise that exists only in that imported tile
    Then autocomplete returns the G-NAF row from the imported tile
    And the placeId is the G-NAF ADDRESS_DETAIL_PID
    And Nominatim street centroids are not used for that hit

  @ff_tiled_address_packs @ff_owned_address_pack
  Scenario: A miss after tile import stays on Nominatim typeahead only
    Given at least one G-NAF tile is imported
    And state_meta is empty
    When SQLite suggest misses the query
    Then Nominatim may contribute typeahead labels only
    And the bootstrap sample must not become source of truth for that miss
    And no address row is invented

  @ff_tiled_address_packs @ff_owned_address_pack
  Scenario: Tile rows missing from FTS are still searchable
    Given tile addresses exist in the addresses table
    And those rows are absent from addresses_fts
    When suggest runs
    Then FTS catch-up indexes the missing G-NAF rows
    And the imported tile premise is found
