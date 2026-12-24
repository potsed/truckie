Feature: Pack download badge
  As a driver whose AU address packs are downloading
  I want a floating badge like DEMO MODE — not drawer progress —
  So that map-home stays calm while packs import in the background

  # Product chrome: floating StatusPill twin of DEMO MODE (ATNA-169).
  # Title: "Downloading Data Packs". Gated by ff_owned_address_pack.
  # Compact progress: "[N] of [N] Packs" and "[N]% of [N]MB" when known.
  # Unknown totals are omitted, never invented.
  # Shown while AddressPackImportPhase.Running or Failed; hidden when Idle/Done.
  # Failed is tappable Retry so first-run download failure is visible on map home.
  # Drawer / route sheet must not host AddressPackImportIndicator.
  # Project Butter: import snapshot is remembered in the badge leaf only.

  Scenario: Pack download badge is feature-flagged
    Given ff_owned_address_pack is off
    And address pack import is Running
    Then the Downloading Data Packs pill is hidden
    When ff_owned_address_pack is enabled
    And address pack import is Running
    Then a floating pill labelled Downloading Data Packs is shown

  Scenario: Badge appears only while download or import is active
    Given ff_owned_address_pack is enabled
    When address pack import is Idle
    Then the Downloading Data Packs pill is hidden
    When address pack import is Running
    Then a floating pill labelled Downloading Data Packs is shown
    When address pack import is Done
    Then the Downloading Data Packs pill is hidden
    When address pack import is Failed
    Then a floating pill labelled Data pack download failed is shown
    And tapping that pill retries address pack import

  Scenario: Badge shows packs and download size progress when known
    Given ff_owned_address_pack is enabled
    And address pack import is Running with 3 of 8 packs complete
    And 130 of 310 MiB downloaded across queued packs
    Then the badge formats as Downloading Data Packs with "3 of 8 Packs" and "42% of 310 MB"
    When total download bytes are unknown
    Then the badge omits the MB figure and still shows "3 of 8 Packs"
    When pack totals are unknown
    Then the badge omits the packs figure rather than inventing one

  Scenario: Badge matches DEMO MODE pill chrome
    Given ff_owned_address_pack is enabled
    And address pack import is Running
    Then the Downloading Data Packs pill reuses the shared StatusPill pattern
    And size spacing shape and TopCenter placement match the DEMO MODE pill

  Scenario: Route drawer does not show pack import progress
    Given ff_owned_address_pack is enabled
    And address pack import is Running
    When the Home map route sheet is shown
    Then the drawer does not show address_pack_import_progress
    And Settings still shows the compact AddressPackImportIndicator with Retry on Failed

  Scenario: Import snapshot is scoped to the badge leaf (Project Butter)
    Given ff_owned_address_pack is enabled
    When address pack import publishes progress
    Then rememberAddressPackImportSnapshot runs under the badge leaf composable
    And map-home root does not subscribe to AddressPackImportProgress
