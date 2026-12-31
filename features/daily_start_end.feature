Feature: Daily start, end and round trip
  As a single-owner-operator driver
  I want start and end to be stops on today's trip
  So that I can leave from a depot or address and finish at the same place or somewhere else
  And I do not have to create a named route

  # Flag ff_daily_start_end defaults ON (prod + debug).
  # Requires ff_stop_first_pullup. Flag off restores daily stops without start, end or round trip.
  # Start and end are stops on the day's trip, with pickup, drop-off and fuel.
  # They are not a named route.

  @ff_daily_start_end
  Scenario: Daily pull-up lets the driver add start and end as trip stops
    Given the stop-first pull-up and daily start and end are enabled
    When the driver opens the home pull-up
    Then the pull-up shows start, end, pickup, drop-off and fuel choices
    And start is empty until the driver chooses a place
    And start is not filled with the current location
    And the pull-up shows a round trip choice

  @ff_daily_start_end
  Scenario: Start is a verified depot or address stop
    Given the stop-first pull-up and daily start and end are enabled
    When the driver selects a verified G-NAF depot or address as the start stop
    Then Truckie saves that start stop on today's trip
    And the day trip has no saved route start or end
    And no named route is created
    And the address suggestions are hidden

  @ff_daily_start_end
  Scenario: Unverified start or end is rejected
    Given the stop-first pull-up and daily start and end are enabled
    When the driver types an address or selects an address that is not verified by G-NAF
    Then today's start and end stops are unchanged
    And no named route is created

  @ff_daily_start_end
  Scenario: Round trip uses the start stop as the end stop
    Given the driver has chosen a verified start stop for today's trip
    When the driver selects round trip
    Then the end stop is the same place as that start stop
    And both stops appear on today's trip
    And no named route is created

  @ff_daily_start_end
  Scenario: Driver chooses a different end stop
    Given today's trip is a round trip
    When the driver turns off round trip and selects a different verified G-NAF end stop
    Then the end stop is that chosen place
    And today's trip is not a round trip
    And the address suggestions are hidden
    And no named route is created

  @ff_daily_start_end
  Scenario: Changing the start stop of a round trip updates the end stop
    Given today's trip is a round trip
    When the driver chooses a different verified start stop
    Then the end stop is the same place as the new start stop

  @ff_daily_start_end
  Scenario: Pickup, drop-off and fuel can be added at any time
    Given the driver has chosen start and end stops for today's trip
    When the driver adds a verified pickup, a verified drop-off and a verified fuel stop
    Then those stops appear on today's trip with their stop types
    And the start and end stops stay the same
    And no named route is created

  @ff_daily_start_end
  Scenario: After all stops are made, that is the end of the trip
    Given the driver has chosen start and end stops for today's trip
    When the driver finishes adding pickup, drop-off and fuel stops
    Then today's trip is start, those stops and end
    And the end stop is last
    And routing ends at that end stop
    And the start and end stops stay the same
    And no named route is created

  @ff_daily_start_end
  Scenario: Current location is available and is not the default start
    Given the stop-first pull-up and daily start and end are enabled
    And the driver's current location is available
    When the driver opens the home pull-up and adds a verified pickup stop
    Then today's trip still has no start stop until the driver chooses a place
    And no named route is created

  @ff_daily_start_end
  Scenario: Current location is unavailable
    Given the stop-first pull-up and daily start and end are enabled
    And the driver's current location is unavailable
    When the driver chooses a verified start stop and adds a verified pickup stop
    Then today's start and pickup stops are saved
    And no named route is created

  @ff_daily_start_end
  Scenario: Existing saved data is preserved
    Given the driver has saved routes, stops, vehicles and downloaded packs
    And the driver has daily pickup, drop-off or fuel stops without start or end stops
    When the driver chooses start and end stops for today's trip
    Then previously saved routes, stops, vehicles and downloaded packs remain available
    And today's start, end and other stops are not copied onto those saved routes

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
    And the driver can still add pickup, drop-off and fuel stops
