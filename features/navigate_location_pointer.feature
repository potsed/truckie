Feature: Navigate location course pointer
  As a single-owner-operator driver
  I want a distinct course / heading pointer while Navigate is active
  So that my position reads as navigation direction — not a large blue puck matching home

  # ATNA-147: While navigating, use MapLibre LocationComponent RenderMode.GPS
  # with a course/heading pointer (gpsDrawable). Home map keeps the small blue
  # puck (RenderMode.NORMAL). Polish only — native location/bearing preferred;
  # no Annotation revival / rewrite. Flag ff_navigate_location_pointer defaults ON.

  @ff_navigate_location_pointer @ff_map_location_puck @ff_navigate
  Scenario: Navigate location pointer is feature-flagged and defaults on
    Given the feature flag ff_navigate_location_pointer exists
    Then NavigateLocationPointerCatalog.DEFAULT_ENABLED is true
    And the catalog uses MapLibre LocationComponent (not Annotation manager)
    And when the flag is off the course pointer is not applied

  @ff_navigate_location_pointer @ff_map_location_puck @ff_navigate
  Scenario: Active Navigate shows a course pointer not a matching blue puck
    Given ff_navigate_location_pointer is enabled
    And ff_map_location_puck is enabled
    And Navigate has an active in-app path
    Then LocationComponent uses RenderMode.GPS course pointer
    And the appearance does not match the home small blue puck
    And pulse is off for the Navigate pointer
    And gpsDrawable supplies the course / heading indicator

  @ff_navigate_location_pointer @ff_map_location_puck
  Scenario: Home map keeps the small blue puck
    Given ff_navigate_location_pointer is enabled
    And ff_map_location_puck is enabled
    And there is no active Navigate path
    Then LocationComponent keeps the small blue puck (RenderMode.NORMAL)
    And the home puck still pulses subtly unless ff_idle_power_save is on
    And Annotation manager is not used for location

  @ff_navigate_location_pointer
  Scenario: Flag off leaves existing heading-up render behaviour
    Given ff_navigate_location_pointer is disabled
    When heading-up follow is on
    Then LocationComponent render mode follows MapLocationFollow heading-up GPS
    And when heading-up is off render mode stays NORMAL
