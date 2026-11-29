Feature: Logan River M1 under-passages (not river decks)
  As a single-owner-operator driver near the Logan River M1 crossing
  I want low-bridge markers on the under-road corridors north and south of the river
  So that avoidance applies under the bridges — never the M1 overpass deck

  # Hard rule (Daniel / preferences): low-bridge avoidance is only for the road
  # passing *under* the bridge. Never avoid or mark the overpass carriageway
  # (e.g. M1 deck). Markers and Valhalla exclude_polygons attach to under-road
  # geometry/passage.
  #
  # Daniel’s outer-edge coordinates bound two underpass corridors (outermost
  # bridge edges). Spans are close enough to treat as one underpass per bank;
  # pack markers sit at each corridor midpoint. Clearance 3.6 m (height kept;
  # positions corrected off the river decks).
  #   North (Loganholme): (-27.695432,153.194093)–(-27.695385,153.195309)
  #   South (Beenleigh):  (-27.697968,153.195576)–(-27.697902,153.196433)
  # Flag: ff_bridge_passage (ATNA-129)

  @ff_bridge_passage @ff_bridge_markers @ff_w5_8_low_only @ff_tmr_structure_clearances
  Scenario: Two 3.6 m underpass corridors at bank midpoints
    Given the Australia-first bridge pack is loaded
    Then qld-tmr-15 is the Loganholme north-bank underpass at the outer-edge midpoint
    And qld-tmr-14 is the Beenleigh south-bank underpass at the outer-edge midpoint
    And each has clearance 3.6 m and passage under
    And neither remains at the M1 river-crossing deck coordinates

  @ff_bridge_passage @ff_bridge_markers @ff_w5_8_low_only @ff_vehicle_height_bridge_filter
  Scenario: Markers and avoidance attach to under-road not M1 deck
    Given ff_bridge_passage and related bridge visibility flags are enabled
    And the active vehicle height plus buffer conflicts with 3.6 m
    When the home-map visibility pipeline runs on the bootstrap pack
    Then the two underpass corridors can appear as low-bridge markers
    And a path along the M1 deck over the Logan River is not hard-blocked by them
    And a path through each underpass corridor midpoint is hard-blocked when uncleared

  @ff_bridge_passage @ff_w5_8_low_only
  Scenario: Real under-bridges elsewhere remain avoidable
    Given ff_bridge_passage is enabled
    Then Queensland Rail underbridges still restrict under-passage
    And other TMR underpass rows remain passage under
