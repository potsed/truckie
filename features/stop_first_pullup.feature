Feature: Stop-first home pull-up
  As a single-owner-operator driver
  I want to add pickup and drop-off stops directly on the home map
  So that Truckie creates and optimises my route automatically

  # Flag ff_stop_first_pullup defaults ON (prod + debug).

  @ff_stop_first_pullup
  Scenario: Driver adds the first stop without creating a route
    Given the stop-first pull-up is enabled
    And there is no active route
    And the driver's current location is available
    When the driver opens the home pull-up
    Then the pull-up shows pickup and drop-off choices and an address search
    And the start is the current location
    And round trip is selected
    When the driver selects a verified G-NAF address
    Then Truckie saves a new route containing that stop
    And the route starts and ends at the current location
    And the address search is cleared and its suggestions are hidden

  @ff_stop_first_pullup
  Scenario: Driver adds pickup and drop-off stops
    Given the stop-first pull-up is enabled
    When the driver adds a verified pickup and a verified drop-off
    Then both stops appear in the pull-up with their stop types
    And Truckie optimises the stops in the background
    And the start and end remain fixed

  @ff_stop_first_pullup
  Scenario: Current location is unavailable
    Given the stop-first pull-up is enabled
    And the driver's current location is unavailable
    When the driver adds a verified G-NAF stop
    Then the stop is saved
    And the driver can select a verified G-NAF start address
    When the current location becomes available before the driver selects a start
    Then the new route starts at the current location

  @ff_stop_first_pullup
  Scenario: Driver chooses a different start and end
    Given the stop-first pull-up is enabled
    When the driver selects a verified G-NAF start address
    Then the start address suggestions are hidden
    When the driver turns off round trip and selects a verified G-NAF end address
    Then the route ends at the selected end address
    And the end address suggestions are hidden
    When the driver turns round trip back on
    Then the route ends at its start

  @ff_stop_first_pullup
  Scenario: Unverified addresses are rejected
    Given the stop-first pull-up is enabled
    When the driver types an address or selects an address that is not verified by G-NAF
    Then no stop or route is created

  @ff_stop_first_pullup
  Scenario: Existing saved data is preserved
    Given the driver has saved routes, stops, vehicles and downloaded packs
    When the driver opens the stop-first pull-up
    Then the existing active route and its stops are shown
    When the driver starts a new set of stops
    Then previously saved routes, stops, vehicles and downloaded packs remain available

  @ff_stop_first_pullup
  Scenario: Driver manages saved routes
    Given the stop-first pull-up is enabled
    When the driver opens Routes from the map menu
    Then the driver can open saved routes, start new stops or create a named route

  @ff_stop_first_pullup
  Scenario: A background optimisation result is out of date
    Given Truckie is optimising the driver's stops
    When the driver changes the stops or opens another saved route
    Then the outdated result does not overwrite the current stops

  @ff_stop_first_pullup
  Scenario: Demo mode remains read-only
    Given demo mode is enabled
    When the driver tries to add a stop or change the start or end
    Then the demo route is unchanged

  Scenario: Stop-first pull-up is disabled
    Given ff_stop_first_pullup is disabled
    When the driver opens the home pull-up
    Then the previous route creation and stop controls are shown
