Feature: Map-home must not open G-NAF SQLite on the main thread
  As a single-owner-operator driver
  I want Truckie to paint map-home without an ANR dialog
  So that cold start stays responsive while packs import or FTS upgrades

  # Regression for blank grey screen + "Truckie isn't responding" after
  # #126 shared store / FTS, #128 heartbeats, #124 badge, #129 throttle.
  # Root cause: MapHomeRoute remember{} called sharedAddressPackSqlite() during
  # composition, running openOrCreateDatabase + FTS backfill on the main thread.
  # Progress listener floods (64 KiB download ticks → Main Handler → notify +
  # Compose) compounded the ANR under load.

  @project_butter @anr
  Scenario: Map-home composition defers shared SQLite open
    Given ff_owned_address_pack and ff_shared_address_sqlite are enabled
    And StartupDeferCatalog defers address pack index until focus
    When map-home composes AddressAutocompleteFactory.create
    Then MapHomeRoute does not call sharedAddressPackSqlite during remember
    And the deferred autocomplete has not opened SQLite yet

  @project_butter @anr
  Scenario: FTS upgrade backfill is not constructor work
    Given an on-device addresses table already has rows and addresses_fts is empty
    When AddressPackSqliteStore opens with ff_address_pack_fts on
    Then the constructor creates the FTS virtual table only
    And it does not INSERT SELECT the full addresses table into FTS
    And the first suggest or import open backfills FTS off the UI thread

  @project_butter @anr
  Scenario: Import progress listeners are conflated on async notifiers
    Given AddressPackImportProgress posts listeners through an async notifier
    When download/import publishes many rapid bytesProgress updates
    Then snapshot always reflects the latest bytes
    And listener callbacks are conflated (far fewer than publish count)
