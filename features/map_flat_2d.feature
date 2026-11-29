Feature: Flat 2D map presentation — no dual MapView flash
  As a single-owner-operator driver
  I want a single flat MapLibre map when returning from Settings or starting Navigate
  So that I never see a brief 3D map stacked under or over the normal flat map

  # ATNA-133. Daniel: Settings → back and Navigate feel like two MapViews (one under
  # the other), not merely a pitch animate. Root cause: PrimaryNavigation remounts
  # map home fresh (needed after dead restoreState), NavHost crossfade keeps
  # destinations overlapped, default MapView SurfaceView punches through, and
  # OpenFreeMap Liberty `building-3d` fill-extrusion flashes on remount.
  # Fix: one MapFlatPresentationPolicy — TextureView MapView, pitch 0, hide
  # building-3d, disable NavHost crossfade. No globe. Native library features first.

  @ff_map_flat_2d @ff_map_home
  Scenario: Flat 2D presentation is feature-flagged and defaults on
    Given feature flag "ff_map_flat_2d" is enabled by default for shipped builds
    Then MapFlatPresentationCatalog reports enabled
    And camera pitch is locked to 0 degrees
    And MapView is created with MapLibre textureMode so surfaces do not stack
    And OpenFreeMap Liberty building-3d fill-extrusion layers are hidden
    And root NavHost enter and exit transitions are none so destinations do not overlap

  @ff_map_flat_2d @ff_map_home
  Scenario: Settings back remounts one flat map without dual overlay
    Given ff_map_home and ff_map_flat_2d are enabled
    And the driver is on Settings after leaving map home
    When the driver returns to Home via PrimaryNavigation
    Then map home remounts fresh without restoreState
    And only one MapLibre MapView is presented
    And the camera tilt is 0 with no 3D building flash

  @ff_map_flat_2d @ff_navigate
  Scenario: Navigate enter and exit stay on the same flat map path
    Given ff_map_home, ff_navigate, and ff_map_flat_2d are enabled
    When the driver starts or clears Navigate on map home
    Then Navigate reuses the same MapLibre MapView path
    And camera pitch remains 0 degrees
    And no second MapView is stacked under the flat map
