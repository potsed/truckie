Feature: Simple Settings layout
  As a single-owner-operator driver
  I want Settings grouped and free of helper notes
  So that I can change a choice without reading status text

  # Covers the one-page layout (ff_settings_pages off). See settings_pages.feature.
  # Layout only. Existing Settings choices keep the same behaviour.
  # Required legal disclaimers stay, short, and shown once.

  Scenario: Settings groups related choices
    Given the Settings screen is open
    Then related choices are grouped together
    And rows use the same height, spacing and alignment
    And Settings still shows toll allow and avoid choices
    And Allow some lists the toll roads the driver can select
    And Settings still shows address packs and pack update checks
    And clearance buffer stays on Settings

  Scenario: Phone and the other Settings view show the same controls
    Given the Settings screen is open
    When the other Settings view is open
    Then both views show the same Settings controls
    And both views show clearance buffer
    And both views use the same row height, spacing and alignment

  Scenario: Settings drops unhelpful commentary and status text
    Given the Settings screen is open
    Then Settings does not show the offline maps stub note
    And Settings does not show toll, navigation, demo or license helper notes
    And Settings does not show route geometry status
    And the pack update schedule does not show a helper note

  Scenario: Required legal disclaimers stay short and once
    Given the Settings screen is open
    And ff_settings_disclaimer is on
    Then the safety disclaimer is shown once
    And the disclaimer states Truckie is not a permit
    When ff_cabview_redesign is enabled
    Then Settings shows the short low-bridge legal line once
    And the long disclaimer body is hidden

  Scenario: Default start and end follow the same Settings layout
    Given ff_daily_start_end is enabled
    And the Settings screen is open
    Then the default start and end choice uses the same row height and spacing

  Scenario: Default place suggestions match the typed query
    Given ff_daily_start_end is enabled
    And the Settings screen is open
    When the driver types Boronia for the default place
    Then every suggestion contains Boronia
    And every suggestion is a verified G-NAF address
    And an unrelated address is not listed
