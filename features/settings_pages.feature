Feature: Multi-page Settings
  As a single-owner-operator driver
  I want Settings split into groups that open their own pages
  So that choices are easy to find and every control looks the same

  # Flag ff_settings_pages defaults on. Flag off restores the one-page layout.
  # Existing choices, flags and saved values are unchanged.

  Scenario: Multi-page Settings is feature-flagged and defaults on
    Given a fresh app start
    Then ff_settings_pages is on by default
    When ff_settings_pages is off
    Then Settings shows every choice on one page

  Scenario: Root page lists the groups
    Given the Settings screen is open
    Then Settings lists Trip Settings, Packs, Advanced and Legal
    And no individual choice is shown on the root page

  Scenario: Trip Settings holds trip choices
    When the driver opens Trip Settings
    Then it offers Default start and end, Clearance buffer, Toll roads and Navigation handoff app
    And Clearance buffer is a read-only value

  Scenario: Allowed toll roads has its own page
    Given the Toll roads page is open
    And Allow some is selected
    When the driver opens Allowed toll roads
    Then each toll road can be allowed or avoided
    When the driver goes back and selects Avoid all
    Then Allowed toll roads is hidden

  Scenario: Packs holds pack choices
    When the driver opens Packs
    Then it offers Address packs and Pack update checks
    And Address packs shows import progress, Retry and the state list when available

  Scenario: Empty pack check times are hidden
    Given packs have never been checked
    When the driver opens Pack update checks
    Then Last checked and Next check are hidden
    Given packs were checked
    Then Last checked and Next check are shown

  Scenario: Advanced holds app choices
    When the driver opens Advanced
    Then it offers Appearance, Demo mode and App version
    And App version is shown in both the phone and CabView looks

  Scenario: Legal opens the existing legal pages
    When the driver opens Legal
    Then it offers Licenses and Legal obligations

  Scenario: Navigation rows show the current value
    When the driver changes a choice and goes back
    Then the choice is saved
    And the navigation row shows the new value

  Scenario: Back returns one page
    Given the Allowed toll roads page is open
    When the driver goes back
    Then the Toll roads page is shown
    When the driver goes back twice more
    Then the Settings root page is shown

  Scenario: Existing flags still hide choices
    Given every choice in a group is turned off
    Then that group is hidden on the root page

  Scenario: The disclaimer is shown once
    Given the Settings screen is open
    Then the required disclaimer is shown once on the root page
    And no other Settings page repeats it
    And CabView shows the short low-bridge line
    And with CabView off and ff_settings_disclaimer on the full safety disclaimer is shown

  Scenario: Like controls share one style
    Given any Settings page
    Then radio, switch, checkbox and navigation rows use the same shared row

  Scenario: Settings opened from the map home
    Given CabView is on and the map home is open
    When the driver opens Settings from the menu and then a sub-page
    And goes back twice
    Then the Settings root page is shown after the first back
    And the map home is shown after the second back
    And the status bar icons return to their map home style
