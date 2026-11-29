Feature: Stop CRUD on a route
  As a single-owner-operator driver
  I want to add, list, view, edit, and delete stops on my route
  So that pickups and drop-offs stay accurate with verified addresses

  Background:
    Given feature flag "ff_stop_crud" is enabled
    And feature flag "ff_active_tour" is enabled

  @ff_stop_crud
  Scenario: Driver can add a verified stop to the active route
    Given an active route with start and end
    When I add a verified pickup stop "28 Quarry Road, Stapylton QLD 4207"
    Then the route stop list includes "28 Quarry Road, Stapylton QLD 4207"
    And that stop is kind pickup/load

  @ff_stop_crud
  Scenario: Driver can list stops on the active route
    Given an active route with stops "Depot A" and "Site B"
    When I list route stops
    Then the stop list order is "Depot A" then "Site B"

  @ff_stop_crud
  Scenario: Driver can view a stop's details
    Given an active route with a drop-off stop "13 Christensen Road, Stapylton QLD 4207"
    When I view that stop
    Then I see address "13 Christensen Road, Stapylton QLD 4207"
    And I see kind drop-off/unload

  @ff_stop_crud
  Scenario: Driver can edit a stop address and kind
    Given an active route with a pickup stop "Old Address"
    When I edit that stop to verified address "61 Brandl Street, Eight Mile Plains QLD 4113" as drop-off/unload
    Then the stop address is "61 Brandl Street, Eight Mile Plains QLD 4113"
    And the stop kind is drop-off/unload
    And the stop id is unchanged

  @ff_stop_crud
  Scenario: Driver can delete a stop from the route
    Given an active route with stops "Keep" and "Remove"
    When I delete stop "Remove"
    Then the route stop list is only "Keep"
    And stop orders are renumbered from zero

  @ff_stop_crud @ff_demo_mode
  Scenario: Demo mode blocks structural stop CRUD but allows Optimise reorder
    Given demo mode is enabled with the seeded demo route
    When I try to add, edit, or delete a demo stop
    Then the demo stop list is unchanged
    And Optimise same-id reorder is still allowed
