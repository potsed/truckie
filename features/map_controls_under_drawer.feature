Feature: Map controls sit under the route drawer
  As a single-owner-operator driver
  I want Recenter and Navigation (orientation lock) attached to the map layer
  So that the pull-up drawer draws over them and they never float above the sheet

  # ATNA-170: Compose z-order — map-attached chrome before the route drag sheet.
  # Sizes / spacing / styling unchanged (MapChromeIconControls). Project Butter:
  # followState.showsRecenter reads stay in the map-controls leaf, not map-home root.

  @ff_map_controls_under_drawer @ff_map_home @ff_map_location_puck @ff_map_heading_up
  Scenario: Recenter and Navigation attach to the map layer under the drawer
    Given feature flag "ff_map_controls_under_drawer" is enabled
    And map-home shows Recenter and the Navigation orientation lock
    When the Compose chrome stack is laid out bottom-to-top
    Then Recenter and Navigation are map-layer content after the MapLibre surface
    And the route drag sheet is drawn above those map controls
    And the controls do not float above the drawer on the z axis

  @ff_map_controls_under_drawer
  Scenario: Control chrome keeps existing sizes spacing and styling
    Given feature flag "ff_map_controls_under_drawer" is enabled
    Then Recenter and Navigation keep MapChromeIconControls sizes spacing and primary circle styling
    And no new commentary text is introduced on map-home

  @ff_map_controls_under_drawer
  Scenario: Map-control follow reads stay in a leaf composable
    Given feature flag "ff_map_controls_under_drawer" is enabled
    Then followState.showsRecenter is read only inside the map-controls leaf
    And map-home does not add an extra full-tree recomposition path for those controls

  @ff_map_controls_under_drawer
  Scenario: Map controls under drawer is feature-flagged
    Given feature flag "ff_map_controls_under_drawer" is disabled
    Then MapControlsUnderDrawerCatalog reports disabled
    And when the flag is enabled the catalog reports enabled with drawer-above-controls ordering
