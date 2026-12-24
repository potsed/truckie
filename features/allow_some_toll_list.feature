Feature: Allow some toll list
  As a single-owner-operator driver
  I want Allow some to list each toll with my vehicle price and distance around it
  So that I can see which tolls the setting covers and how far the way around is

  # Gated by existing ff_tolls (Settings toll modes) and ff_au_toll_roads_pack
  # (published pack fees + OSM positions). Defaults ON. No extra commentary.
  # Price is the pack toll amountAud for the selected vehicle's Linkt class.
  # Missing class amount → Unavailable. Do not invent prices.
  # Distance around the toll is NOT the length of the toll road.
  # It is the extra kilometres of leaving the toll road and rejoining after
  # the toll point, compared with travelling the toll between those same two
  # points: (avoid-toll Valhalla route km) minus (on-toll Valhalla route km).
  # Both routes use the selected vehicle and in-app Valhalla routing.
  # The two points come from official pack geometry only:
  # the first and last vertices of exactly one open centreline path, otherwise
  # the first and last of two or more linked pack positions.
  # Valhalla may travel those two points in either order so the on-toll route
  # follows the one-way pack corridor. When both orders work, keep the on-toll
  # route that follows more of the pack centreline, then the shorter on-toll
  # route. Match the live route to the pack centreline, including along route
  # segments. If Avoid all stays on the toll because both points sit on it,
  # ask in-app Valhalla for an around route that excludes that pack corridor.
  # If Valhalla still cannot leave and rejoin, stay Unavailable.
  # A single gantry, centroid, closed outline, approximate map point, stub
  # route, blocked route, a route that did not travel / leave the pack
  # geometry, or an avoid-toll route that is not longer than the on-toll
  # route → Unavailable. Do not invent a radius, a corridor length, or a
  # detour. App distance unit is kilometres. Routing stays the ATNA-7 soft
  # Valhalla MVP for Navigate / Optimise.

  @ff_tolls @ff_au_toll_roads_pack
  Scenario: Allow some lists pack tolls with vehicle price and detour distance
    Given feature flag "ff_tolls" is enabled
    And feature flag "ff_au_toll_roads_pack" is enabled
    And the toll preference is "ALLOW_SOME"
    And a selected vehicle maps to Linkt class_4_hcv
    And a pack toll has two official pack points around the toll
    And in-app Valhalla returns an on-toll route and a longer avoid-toll route between those points
    When I open toll preferences
    Then the Allow some list shows that toll name
    And the row shows the class_4_hcv pack price for that toll
    And the row shows the extra kilometre distance of the avoid-toll route over the on-toll route

  @ff_tolls @ff_au_toll_roads_pack
  Scenario: Official centreline endpoints are the two detour points
    Given feature flag "ff_tolls" is enabled
    And feature flag "ff_au_toll_roads_pack" is enabled
    And the toll preference is "ALLOW_SOME"
    And a pack toll is linked to an open centreline path of official positions
    And in-app Valhalla routes between the first and last path vertices
    When I open toll preferences
    Then that toll row shows the extra kilometre detour distance
    And that toll row does not show the centreline length as the distance

  @ff_tolls @ff_au_toll_roads_pack
  Scenario: Corridor detour uses the travel order that follows the pack centreline
    Given feature flag "ff_tolls" is enabled
    And feature flag "ff_au_toll_roads_pack" is enabled
    And the toll preference is "ALLOW_SOME"
    And a pack toll is linked to an open centreline path of official positions
    And the on-toll Valhalla route follows that centreline only in the reverse order of those two points
    When I open toll preferences
    Then that toll row shows the extra kilometre detour distance

  @ff_tolls @ff_au_toll_roads_pack
  Scenario: Around route may exclude the pack corridor when Avoid all stays on the toll
    Given feature flag "ff_tolls" is enabled
    And feature flag "ff_au_toll_roads_pack" is enabled
    And the toll preference is "ALLOW_SOME"
    And a pack toll has two official pack points on the toll
    And Avoid all stays on that toll between those points
    And in-app Valhalla returns a longer around route when that pack corridor is excluded
    When I open toll preferences
    Then that toll row shows the extra kilometre detour distance
    When Valhalla cannot leave and rejoin after excluding the corridor
    Then that toll row shows the distance as Unavailable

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
  Scenario: Tolls without two official pack points stay unavailable
    Given feature flag "ff_tolls" is enabled
    And feature flag "ff_au_toll_roads_pack" is enabled
    And the toll preference is "ALLOW_SOME"
    And a pack toll is linked to only one OSM position and no centreline path
    When I open toll preferences
    Then that toll row shows the distance as Unavailable

  @ff_tolls @ff_au_toll_roads_pack
  Scenario: Missing vehicle or missing Valhalla route stays unavailable
    Given feature flag "ff_tolls" is enabled
    And feature flag "ff_au_toll_roads_pack" is enabled
    And the toll preference is "ALLOW_SOME"
    And a pack toll has two official pack points around the toll
    When there is no selected vehicle
    Then that toll row shows the distance as Unavailable
    When a vehicle is selected and either Valhalla route is blocked or not a live road-network route
    Then that toll row shows the distance as Unavailable
    When the avoid-toll route is not longer than the on-toll route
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
