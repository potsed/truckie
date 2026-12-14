Feature: View and cancel routes
  As a single-owner-operator driver
  I want a Routes entry in the app menu that lists my saved and planned routes
  So that I can open one on the map or cancel (and delete) it with confirmation

  # Product toggle: ff_view_cancel_routes (defaults on). ATNA-161.
  # Menu product areas: Vehicles, Routes, Navigation (Trip), Driver, Settings.
  # List shows name, date, start–end, stops count, and vehicle.
  # Opening a route makes it active and returns to map home.
  # Cancel clears an active route and removes it from the list after confirm.
  # Demo mode stays read-only for cancel/delete.

  Scenario: View and cancel routes is feature-flagged and defaults on
    Given a fresh app start
    Then ff_view_cancel_routes is on
    And the app menu shows a Routes entry when the flag is on
    When ff_view_cancel_routes is turned off
    Then the Routes menu entry is hidden

  Scenario: App menu orders Routes among product areas
    Given ff_view_cancel_routes and ff_cabview_redesign are on
    When the driver opens the map-home overflow menu
    Then menu order is Vehicles, Routes, Trip, Driver, Settings
    And Routes uses the same dropdown item styling as its siblings

  Scenario: Driver can list saved and planned routes
    Given ff_view_cancel_routes is enabled
    And saved routes exist with names, dates, start and end, stops, and a vehicle
    When the driver opens Routes from the app menu
    Then each row shows route name, date, start–end, stops count, and vehicle

  Scenario: Driver can open a route from the list
    Given ff_view_cancel_routes is enabled
    And a saved route "Depot run" is not active
    When the driver opens "Depot run" from the Routes list
    Then "Depot run" becomes the active route
    And map home shows that route

  Scenario: Driver can cancel an active route with confirmation
    Given ff_view_cancel_routes is enabled
    And an active route "Morning run"
    When the driver cancels "Morning run" and confirms
    Then there is no active route
    And "Morning run" is removed from the Routes list

  Scenario: Driver can delete a non-active route with confirmation
    Given ff_view_cancel_routes is enabled
    And a planned route "Tomorrow job" is not active
    When the driver deletes "Tomorrow job" and confirms
    Then "Tomorrow job" is removed from the Routes list
    And the active route is unchanged

  Scenario: Creating a new route keeps the previous route in the list
    Given ff_view_cancel_routes is enabled
    And an active route "First job"
    When the driver creates a new route "Second job"
    Then both "First job" and "Second job" appear in the Routes list
    And "Second job" is the active route

  @ff_demo_mode
  Scenario: Demo mode blocks cancel and delete
    Given demo mode is enabled with the seeded demo route
    When the driver tries to cancel or delete the demo route
    Then the demo route remains in the list
    And it stays active
