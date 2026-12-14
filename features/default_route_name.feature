Feature: Default route name from date letter
  As a single-owner-operator driver
  I want an automatic route name from the chosen date
  So that I do not have to invent a name for every new run

  # Product toggle: ships with ff_map_home create-route form (no new flag)
  # Format: "d MMM yyyy - Route [L]" where [L] is A, B, C… then AA after Z
  # Example: "14 Dec 2026 - Route A"
  # Out of scope: multi-route history UI, renaming after create.

  Scenario: Default name uses date then letter for that date
    Given the driver has not typed a route name
    And the chosen route date has N existing routes
    Then the default name is "d MMM yyyy - Route [letter for N]"
    And the first route of a date uses letter A
    And the second uses B and the twenty-seventh uses AA

  Scenario: Changing date refreshes default when name was not edited
    Given the default name is showing for Today
    When the driver selects Tomorrow without editing the name
    Then the default name updates to Tomorrow's date with that day's letter

  Scenario: User-typed name is never overwritten
    Given the driver has edited the route name field
    When the driver changes the route date
    Then the typed name stays unchanged
