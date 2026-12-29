Feature: Individual toll road selection
  As a single-owner-operator driver
  I want to allow or disallow individual toll roads under Allow some
  So that in-app routes avoid the toll roads I do not want to use

  # Flag ff_individual_toll_selection defaults ON (prod + debug).
  # Requires ff_tolls and ff_au_toll_roads_pack.
  # Choices are stored by stable pack road id. Roads without a saved choice
  # remain allowed, preserving existing routing. Pack data is not modified.

  @ff_individual_toll_selection
  Scenario: Existing drivers keep all toll roads allowed
    Given individual toll selection is enabled
    And the driver has an existing toll mode and no saved individual choices
    When I open toll preferences with Allow some selected
    Then each toll road in the active pack has one checked checkbox
    And the existing toll mode and toll pack are unchanged

  @ff_individual_toll_selection
  Scenario: Driver disallows and allows a toll road
    Given individual toll selection is enabled
    And the toll preference is "ALLOW_SOME"
    When the driver unchecks a toll road
    Then that toll road is saved as disallowed
    And the choice remains after the app restarts
    When the driver checks that toll road
    Then that toll road is saved as allowed

  @ff_individual_toll_selection
  Scenario: Navigate and Optimise exclude disallowed toll roads
    Given individual toll selection is enabled
    And the toll preference is "ALLOW_SOME"
    And the driver has disallowed one toll road
    When Navigate or Optimise requests a truck route
    Then Valhalla excludes the recorded toll locations of that road in both directions
    And the other toll roads are not excluded
    And existing bridge exclusions are retained

  @ff_individual_toll_selection
  Scenario: Other toll modes retain saved individual choices
    Given individual toll selection is enabled
    And the driver has disallowed one toll road
    When the driver selects "Avoid all" or "Allow all"
    Then the individual toll road choices are hidden
    And routing uses the selected toll mode without individual exclusions
    When the driver selects "Allow some"
    Then the saved individual choices are shown and applied again

  @ff_individual_toll_selection
  Scenario: Changed choices replace previously computed routes
    Given individual toll selection is enabled
    And a route was computed before the driver changed a toll road choice
    When the map or Navigate requests the route
    Then the route is recomputed with the current toll road choices

  @ff_individual_toll_selection
  Scenario: No route avoids a disallowed toll road
    Given individual toll selection is enabled
    And the driver has disallowed a toll road
    When Valhalla cannot find a route that avoids that road
    Then routing reports that the route is blocked

  @ff_individual_toll_selection
  Scenario: Disabled feature preserves previous behavior
    Given the driver has saved individual toll road choices
    When ff_individual_toll_selection is turned off
    Then the individual toll road checkboxes are hidden
    And routing uses the previous toll mode behavior
    And the saved individual choices are retained
