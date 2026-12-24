Feature: First-run address pack import starts and surfaces failure
  As a driver opening Truckie for the first time
  I want G-NAF address import to actually start after the app is loaded
  So that downloads are visible, and a failure can be retried

  # ff_owned_address_pack defaults on.
  # First-run import must not depend on Application.onCreate enqueue alone.
  # Enqueue after the app is interactive, matching pack-update schedule.
  # Do not publish a GitHub toll release in this change.

  @ff_owned_address_pack
  Scenario: First-run import starts after the app is loaded
    Given ff_owned_address_pack is enabled
    When the process starts
    Then Application.onCreate does not enqueue AddressPackImportWorker
    And MainActivity starts G-NAF address pack import after the app is loaded
    And import progress becomes Running so the Downloading Data Packs pill can show

  @ff_owned_address_pack
  Scenario: Enqueue failure is surfaced
    Given ff_owned_address_pack is enabled
    When first-run import cannot be enqueued
    Then AddressPackImportProgress is Failed
    And the failure is not swallowed as a log-only warning

  @ff_owned_address_pack
  Scenario: Failed import is visible on map home
    Given ff_owned_address_pack is enabled
    When address pack import is Failed
    Then the floating pack pill is shown with a failed download label
    And tapping the pill retries import
    And Settings still shows AddressPackImportIndicator with Retry
