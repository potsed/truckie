Feature: Scheduled pack update checks (global frequency)
  As a single-owner-operator driver
  I want Truckie to check bridge, toll, and address packs for updates on one schedule
  So that safety-relevant packs stay current without per-type timers or Application.onCreate downloads

  # ATNA-187 — ff_pack_update_schedule (defaults on).
  # ONE global frequency: Daily, Weekly, or Monthly (default MONTHLY).
  # Cannot be turned Off. ONE global unmetered-only toggle (default ON).
  # ONE unique PeriodicWorkRequest + shared checker for all enabled pack types.
  # Schedule after app fully loaded — never Application.onCreate.
  # Tiny fixtures only — no full packs or live downloads in unit tests.

  @ff_pack_update_schedule
  Scenario: Feature flag defaults on with Monthly global frequency
    Given a fresh Truckie install with no persisted flag overrides
    Then ff_pack_update_schedule is enabled by default
    And the global pack update check frequency default is Monthly
    And the frequency options are only Daily, Weekly, and Monthly
    And there is no Off option for update checks
    And there is no per-pack-type frequency setting
    And unmetered network only defaults to on

  @ff_pack_update_schedule
  Scenario: One periodic job checks every enabled pack type
    Given ff_pack_update_schedule is enabled
    And the global check frequency is Monthly
    When the unique PackUpdateCheckWorker runs
    Then it examines bridge, toll, and address packs that are feature-flagged on
    And for each pack whose remote version is newer than installed it requests the existing download path
    And last-checked is persisted for the single global schedule

  @ff_pack_update_schedule
  Scenario: Changing global frequency updates the unique periodic work
    Given ff_pack_update_schedule is enabled
    And the global check frequency is Monthly
    When the driver sets the global check frequency to Weekly
    Then enqueueUniquePeriodicWork updates the one periodic request to a weekly interval with flex
    And bridge, toll, and address still share that same job

  @ff_pack_update_schedule
  Scenario: Unmetered-only is a global constraint on the same job
    Given ff_pack_update_schedule is enabled
    When unmetered network only is on
    Then the periodic work requires NetworkType UNMETERED
    When unmetered network only is off
    Then the periodic work requires NetworkType CONNECTED
    And requiresBatteryNotLow remains true in both cases

  @ff_pack_update_schedule
  Scenario: Settings shows last checked and next check for the one schedule
    Given ff_pack_update_schedule is enabled
    And a pack update check has completed
    Then Settings shows Last checked for the global schedule
    And Settings shows Next check derived from last checked plus the global interval

  @ff_pack_update_schedule
  Scenario: Schedule is not enqueued from Application.onCreate
    Given ff_pack_update_schedule is enabled
    When the process starts
    Then Application.onCreate does not enqueue the pack update periodic work
    And the periodic work is scheduled only after the app is fully loaded
    And bridge and toll refresh do not use a raw Thread from Application.onCreate
