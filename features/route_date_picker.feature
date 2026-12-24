Feature: Pick a date on the create-route sheet
  As a single-owner-operator driver
  I want Pick a date to open a calendar and use the day I choose
  So that the route is created on that day rather than a hardcoded offset

  # Product toggle: ships with ff_map_home create-route form (no new flag)
  # Gherkin pairs: features/route_sheet_polish.feature, features/default_route_name.feature
  # Do not keep today+7 as the chosen date.

  @ff_map_home
  Scenario: Pick a date opens a date picker
    Given ff_map_home is enabled
    And the create-route sheet is showing
    When the driver taps Pick a date
    Then a date picker dialog is shown
    And the chosen date is not a hardcoded today plus seven days

  @ff_map_home
  Scenario: Confirm uses the day chosen in the picker
    Given ff_map_home is enabled
    And the driver opened Pick a date
    When the driver confirms a day in the date picker
    Then Create route uses that chosen LocalDate as customDate
    And the default route name uses that same chosen day
    And the Pick a date card shows the chosen day

  @ff_map_home
  Scenario: Cancel leaves the previous date choice
    Given ff_map_home is enabled
    And Today is selected
    When the driver taps Pick a date and dismisses the picker
    Then the route date stays Today
    And customDate is not set to today plus seven days
