Feature: Allow some toll list
  As a single-owner-operator driver
  I want Allow some to list each toll with my vehicle price and distance
  So that I can see which tolls the setting covers

  # Gated by existing ff_tolls (Settings toll modes) and ff_au_toll_roads_pack
  # (published pack fees + OSM positions). Defaults ON. No extra commentary.
  # Price is the pack toll amountAud for the selected vehicle's Linkt class.
  # Missing class amount → Unavailable. Do not invent prices.
  # Distance around the toll uses official pack geometry only:
  # an open centreline path stored on a linked position, otherwise the
  # great-circle km of two or more linked pack positions.
  # A single gantry, centroid, closed outline, or approximate map point
  # has no length → Unavailable. Do not invent a radius or a length.
  # App distance unit is kilometres. Routing stays the ATNA-7 soft Valhalla MVP.

  @ff_tolls @ff_au_toll_roads_pack
  Scenario: Allow some lists pack tolls with vehicle price and distance
    Given feature flag "ff_tolls" is enabled
    And feature flag "ff_au_toll_roads_pack" is enabled
    And the toll preference is "ALLOW_SOME"
    And a selected vehicle maps to Linkt class_4_hcv
    And the active toll pack has a priced toll with two linked OSM positions
    When I open toll preferences
    Then the Allow some list shows that toll name
    And the row shows the class_4_hcv pack price for that toll
    And the row shows the kilometre distance of those linked positions

  @ff_tolls @ff_au_toll_roads_pack
  Scenario: Official centreline path shows the toll distance
    Given feature flag "ff_tolls" is enabled
    And feature flag "ff_au_toll_roads_pack" is enabled
    And the toll preference is "ALLOW_SOME"
    And a pack toll is linked to an open centreline path of official positions
    When I open toll preferences
    Then that toll row shows the kilometre length of that path

  @ff_tolls @ff_au_toll_roads_pack
  Scenario: Missing vehicle-class price is shown as unavailable
    Given feature flag "ff_tolls" is enabled
    And feature flag "ff_au_toll_roads_pack" is enabled
    And the toll preference is "ALLOW_SOME"
    And a selected vehicle maps to Linkt class_4_hcv
    And a pack toll has no class_4_hcv amountAud
    When I open toll preferences
    Then that toll row shows the price as Unavailable

  @ff_tolls @ff_au_toll_roads_pack
  Scenario: Tolls without a supporting length stay unavailable
    Given feature flag "ff_tolls" is enabled
    And feature flag "ff_au_toll_roads_pack" is enabled
    And the toll preference is "ALLOW_SOME"
    And a pack toll is linked to only one OSM position and no centreline path
    When I open toll preferences
    Then that toll row shows the distance as Unavailable

  @ff_tolls @ff_au_toll_roads_pack
  Scenario: Avoid all and Allow all hide the toll list
    Given feature flag "ff_tolls" is enabled
    And feature flag "ff_au_toll_roads_pack" is enabled
    And the active toll pack is loaded
    When the driver selects "Avoid all"
    Then the Allow some toll list is hidden
    When the driver selects "Allow all"
    Then the Allow some toll list is hidden
    When the driver selects "Allow some"
    Then the Allow some toll list is shown

  @ff_tolls @ff_au_toll_roads_pack
  Scenario: Toll list stays behind the existing toll flags
    Given the toll preference is "ALLOW_SOME"
    And the active toll pack is loaded
    When ff_tolls is turned off
    Then the Allow some toll list is hidden
    When ff_tolls is turned on
    And ff_au_toll_roads_pack is turned off
    Then the Allow some toll list is hidden
