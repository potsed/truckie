Feature: Stop-first home pull-up
  As a single-owner-operator driver
  I want to add today's pickup, drop-off and other stops on the home map
  So that daily work does not require creating a route
  And a route I choose to create can hold its own regular stops

  # Flag ff_stop_first_pullup defaults ON (prod + debug).

  @ff_stop_first_pullup
  Scenario: Driver adds the first stop without creating a route
    Given the stop-first pull-up is enabled
    And there is no active route
    When the driver opens the home pull-up
    Then the pull-up shows pickup, drop-off and other choices and an address search
    And the other choice is labelled Other
    And default start and end follow features/daily_start_end.feature
    When the driver selects a verified G-NAF address
    Then Truckie saves that stop for the current day
    And no route is created
    And the address search is cleared and its suggestions are hidden

  @ff_stop_first_pullup
  Scenario: Other lists the chosen stop options
    Given the stop-first pull-up is enabled
    When the driver chooses Other
    Then Other lists Refuel, Break, and Vehicle Maintenance
    And Break covers a meal, toilets, and similar stops
    And Vehicle Maintenance covers wash, service, and repair
    And Other does not list Rest or sleep
    And Other does not list Meal or Toilets as separate options
    And Other does not list Vehicle wash, Service, or Repair as separate options
    And Other does not list any other option

  @ff_stop_first_pullup
  Scenario: Driver adds pickup, drop-off and other stops
    Given the stop-first pull-up is enabled
    When the driver adds a verified pickup, a verified drop-off and a verified Refuel stop
    Then those stops appear in the pull-up with their stop types
    And the saved stop shows the chosen option
    And the Refuel stop chip is labelled Refuel
    And no route is created
    And Truckie optimises the day's stops in the background

  @ff_stop_first_pullup
  Scenario: Current location is unavailable
    Given the stop-first pull-up is enabled
    And the driver's current location is unavailable
    When the driver adds a verified G-NAF stop
    Then the stop is saved for the current day
    And no route is created

  @ff_stop_first_pullup
  Scenario: Unverified addresses are rejected
    Given the stop-first pull-up is enabled
    When the driver types an address or selects an address that is not verified by G-NAF
    Then no stop or route is created

  @ff_stop_first_pullup
  Scenario: Existing saved data is preserved
    Given the driver has saved routes, stops, vehicles and downloaded packs
    When the driver opens the stop-first pull-up and adds a daily stop
    Then previously saved routes, stops, vehicles and downloaded packs remain available
    And the daily stop is not copied onto those saved routes

  @ff_stop_first_pullup
  Scenario: Driver creates an optional regular route
    Given the driver has daily pickup, drop-off or other stops
    When the driver creates a named route from Routes
    Then a route is saved with the name and dates the driver chose
    And the daily stops are not copied onto that route
    And the driver can add regular stops on that route

  @ff_stop_first_pullup
  Scenario: Driver returns to daily stops
    Given a saved route is open
    When the driver starts new stops
    Then the day's pickup, drop-off and other stops are shown again
    And the saved route and its stops remain available

  @ff_stop_first_pullup
  Scenario: Driver manages saved routes
    Given the stop-first pull-up is enabled
    When the driver opens Routes from the map menu
    Then the driver can open saved routes, return to daily stops or create a named route

  @ff_stop_first_pullup
  Scenario: A background optimisation result is out of date
    Given Truckie is optimising the driver's stops
    When the driver changes the stops or opens another saved route
    Then the outdated result does not overwrite the current stops

  @ff_stop_first_pullup
  Scenario: Demo mode remains read-only
    Given demo mode is enabled
    When the driver tries to add a stop
    Then the demo route is unchanged

  Scenario: Stop-first pull-up is disabled
    Given ff_stop_first_pullup is disabled
    When the driver opens the home pull-up
    Then the previous route creation and stop controls are shown
