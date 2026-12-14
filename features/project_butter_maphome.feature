Feature: Project Butter map-home recompose budget
  As a driver using map-home while moving
  I want GPS fixes and import progress not to thrash MapLibre overlays
  So that the map stays butter-smooth under follow + pack import

  Scenario: Location fixes do not bump the full map-home tree
    Given ff_map_home is enabled
    When the fused location provider delivers a fix
    Then map-home updates approach location for the route polyline only
    And uiTick is not bumped for that fix
    And autocomplete is not recreated
    And bridge GeoJSON is not re-applied when unchanged

  Scenario: Overlay GeoJSON applies are dirty-checked
    Given MapLibre style overlays are bound
    When applyOverlays runs again with identical bridge, stop, and route payloads
    Then setGeoJson is skipped for each unchanged source

  Scenario: Bridge pack loadActive is memory-cached
    Given the bridge pack repository has loaded once
    When composition asks for loadActive again without a refresh
    Then the same in-memory pack instance is returned
    And bridges.json is not re-parsed from disk
