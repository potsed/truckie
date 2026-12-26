Feature: Idle map power save
  As a single-owner-operator driver
  I want Truckie to stop wasting battery while the home map is open and I am not driving
  So that location radios, the puck pulse, and route recalculation stay quiet until I navigate or move

  # Product toggle: ff_idle_power_save (defaults on).
  # Uses existing ff_map_home, ff_map_location_puck, ff_route_path_from_location,
  # and ff_navigate. Does not change PathRouter / Valhalla geometry when the
  # driver creates a route or taps Navigate.

  @ff_idle_power_save
  Scenario: Feature flag defaults on
    Given feature flag "ff_idle_power_save" defaults on
    Then idle home does not keep PRIORITY_HIGH_ACCURACY fused updates
    And high accuracy is used only while navigating or driving

  @ff_idle_power_save @ff_map_home @ff_map_location_puck
  Scenario: Idle home uses balanced location updates
    Given ff_idle_power_save is enabled
    And the map home is open with the location puck shown
    And Navigate is not active
    And the vehicle is not driving
    When continuous fused updates start
    Then the request uses PRIORITY_BALANCED_POWER_ACCURACY
    And PRIORITY_HIGH_ACCURACY is not used

  @ff_idle_power_save @ff_navigate
  Scenario: High accuracy while navigating or driving
    Given ff_idle_power_save is enabled
    When Navigate is active
    Then continuous fused updates use PRIORITY_HIGH_ACCURACY
    When Navigate is not active and GPS speed shows driving
    Then continuous fused updates use PRIORITY_HIGH_ACCURACY

  @ff_idle_power_save
  Scenario: Pause or stop unregisters the fused location subscription
    Given ff_idle_power_save is enabled
    And continuous fused updates are running
    When the activity pauses or stops
    Then stopUpdates removes the fused location callback
    And updates resume with the current idle or driving priority when the map starts again

  @ff_idle_power_save @ff_map_location_puck
  Scenario: Idle home puck does not pulse
    Given ff_idle_power_save is enabled
    And the map is not actively navigating
    Then the home LocationComponent pulse is off
    And the small blue puck remains visible when a fix is available

  @ff_idle_power_save @ff_route_path_from_location
  Scenario: Small GPS jitter does not recalculate the drawn route
    Given ff_idle_power_save is enabled
    And ff_route_path_from_location is enabled
    And a home route preview already used an approach fix
    When a later fix moves about 1 metre
    Then the committed approach stays at the previous fix
    And the preview cache key does not change
    When the driver moves a meaningful distance
    Then the committed approach updates
    And the preview cache key may change so the route can recompose

  @ff_idle_power_save
  Scenario: Flag off keeps previous high-accuracy idle behaviour
    Given ff_idle_power_save is disabled
    Then idle fused updates stay PRIORITY_HIGH_ACCURACY
    And the home puck may pulse
    And every fused fix updates the approach location
    And stopUpdates still runs when the map composable is disposed
