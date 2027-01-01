Feature: Daily start and end from Settings
  As a single-owner-operator driver
  I want a default start and end chosen in Settings
  So that today's trip starts and ends at that place without extra buttons
  And I do not have to create a named route

  # Flag ff_daily_start_end defaults ON (prod + debug).
  # Requires ff_stop_first_pullup. Flag off restores daily stops without start or end.
  # Start and end are stops on the day's trip, with pickup, drop-off and other.
  # They are not a named route. The trip pull-up does not offer Start, End or Round trip.

  @ff_daily_start_end
  Scenario: Daily pull-up does not offer start, end or round trip
    Given the stop-first pull-up and daily start and end are enabled
    When the driver opens the home pull-up
    Then the pull-up shows pickup, drop-off and other choices
    And the pull-up does not show start, end or round trip choices
    And start is not filled with the current location

  @ff_daily_start_end
  Scenario: No default leaves the trip as the stops the driver adds
    Given the stop-first pull-up and daily start and end are enabled
    And no default start or end is set in Settings
    When the driver adds a verified pickup, a verified drop-off and a verified other stop
    Then today's trip is only those stops
    And today's trip has no start stop and no end stop
    And no named route is created

  @ff_daily_start_end
  Scenario: Settings offers one place or separate start and end
    Given the stop-first pull-up and daily start and end are enabled
    When the driver opens Settings
    Then Settings shows a same start and end choice
    And Settings uses verified G-NAF autocomplete for the default place
    And default place suggestions match the typed query

  @ff_daily_start_end
  Scenario: One default place is both the start and the end
    Given the driver has chosen the same start and end in Settings
    When the driver selects a verified G-NAF depot or address as that place
    Then that place is added to today's trip as the start stop and the end stop
    And the address suggestions are hidden
    And the day trip has no saved route start or end
    And no named route is created

  @ff_daily_start_end
  Scenario: Separate default start and end places
    Given the driver has chosen separate start and end in Settings
    When the driver selects a verified G-NAF start place and a verified G-NAF end place
    Then the start stop is the chosen start place
    And the end stop is the chosen end place
    And today's trip is not a round trip
    And the address suggestions are hidden
    And no named route is created

  @ff_daily_start_end
  Scenario: Unverified default place is rejected
    Given the stop-first pull-up and daily start and end are enabled
    When the driver types an address or selects an address that is not verified by G-NAF
    Then the default start and end stay unchanged
    And no named route is created

  @ff_daily_start_end
  Scenario: A default place is added to the trip automatically
    Given a default start and end place is set in Settings
    When the driver opens today's trip
    Then that place appears on today's trip as the start stop and the end stop
    And no named route is created

  @ff_daily_start_end
  Scenario: Pickup, drop-off and other stops do not change the default start or end
    Given a default start and end place is set in Settings
    And today's trip already has that start stop and end stop
    When the driver adds a verified pickup, a verified drop-off and a verified other stop
    Then those stops appear on today's trip with their stop types
    And the start and end stops stay the same
    And the Settings default stays the same
    And no named route is created

  @ff_daily_start_end
  Scenario: After all stops are made, that is the end of the trip
    Given a default start and end place is set in Settings
    When the driver finishes adding pickup, drop-off and other stops
    Then today's trip is start, those stops and end
    And the end stop is last
    And routing ends at that end stop
    And the start and end stops stay the same
    And no named route is created

  @ff_daily_start_end
  Scenario: Current location is available and is not the default start
    Given the stop-first pull-up and daily start and end are enabled
    And no default start or end is set in Settings
    And the driver's current location is available
    When the driver opens the home pull-up and adds a verified pickup stop
    Then today's trip still has no start stop
    And no named route is created

  @ff_daily_start_end
  Scenario: Existing saved data is preserved
    Given the driver has saved routes, stops, vehicles and downloaded packs
    And the driver has daily pickup, drop-off or other stops without start or end stops
    When the driver sets a default start and end in Settings
    Then previously saved routes, stops, vehicles and downloaded packs remain available
    And today's start and end stops are not copied onto those saved routes

  @ff_daily_start_end
  Scenario: Regular routes stay optional
    Given the driver has start, end and other stops on today's trip
    When the driver creates a named route from Routes
    Then a route is saved with the name and dates the driver chose
    And today's trip stops are not copied onto that route

  Scenario: Daily start and end is disabled
    Given ff_daily_start_end is disabled
    And the stop-first pull-up is enabled
    When the driver opens the home pull-up
    Then the pull-up does not offer start, end or round trip stops
    And Settings does not show the default start and end choice
    And the driver can still add pickup, drop-off and other stops
    And the other choice is labelled Other
    And choosing Other lists Refuel, Break, and Vehicle Maintenance
    And Other does not list Rest or sleep, Meal, Toilets, Vehicle wash, Service, or Repair
