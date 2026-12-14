Feature: Throttle G-NAF pack import while interacting or on battery (Project Butter)
  As a single-owner-operator driver
  I want pack import to back off while I use the map or when the phone is on battery saver / low battery
  So that CabView stays responsive without slowing the full-speed bulk import path when I am idle and charging

  # butter-import-throttle-decision
  # Yields only between packs / at SQLite checkpoints — never inside insertBatch.
  # Must not regress ATNA-166 getForegroundInfo / dataSync FGS.

  @project_butter @ff_address_pack_import_throttle
  Scenario: Feature flag defaults on with documented thresholds
    Given feature flag "ff_address_pack_import_throttle" defaults on
    Then the quiet window after user interaction is 1500 ms
    And battery saver while not charging pauses import between yield points
    And battery at or below 15% while not charging applies a slow backoff
    And charging always runs at full speed

  @project_butter @ff_address_pack_import_throttle
  Scenario: Recent interaction pauses import until the quiet window elapses
    Given ff_address_pack_import_throttle is enabled
    And the driver panned the map or typed in address search within the last 1500 ms
    When the import worker reaches a yield point
    Then throttle mode is Pause
    And import resumes at FullSpeed or Slow only after the quiet window with no new interaction

  @project_butter @ff_address_pack_import_throttle
  Scenario: Flag off keeps pre-throttle background priority only
    Given ff_address_pack_import_throttle is disabled
    When the import worker reaches a yield point
    Then no interaction or battery delay is applied
    And import still runs at THREAD_PRIORITY_BACKGROUND

  @project_butter @ff_address_pack_import_throttle
  Scenario: Throttle does not regress FGS or bulk insert path
    Given expedited AddressPackImportWorker remains in place
    Then getForegroundInfo stays implemented for dataSync FGS (ATNA-166)
    And address insertBatch / bulk FTS flush are unchanged by the throttle policy
    And FullSpeed yield applies zero delay
