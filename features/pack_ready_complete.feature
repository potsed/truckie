Feature: Pack ready only when complete
  As a single-owner-operator driver
  I want packs marked Installed / Done only when every required piece is present
  So that Settings and autocomplete never claim AU coverage from a half-written pack

  # ATNA-187 PR2 — ff_pack_ready_complete (defaults on).
  # Ready = planned states have matching SQLite state_meta versions.
  # Unreadable on-disk manifest ≠ missing (never soft-empty → bootstrap as "nothing to do").
  # Small-slice SQLite import failure → Failed (keep previous), not Updated.
  # Bridge/toll: corrupt manifest or empty remote body → Failed; keep previous pack.
  # Unit tests use tiny fixtures / fakes only — no full G-NAF or network downloads.

  @ff_pack_ready_complete
  Scenario: Feature flag defaults on
    Given a fresh Truckie install with no persisted flag overrides
    Then ff_pack_ready_complete is enabled by default

  @ff_pack_ready_complete
  Scenario: Planned states are ready only when every SQLite version matches
    Given ff_pack_ready_complete is enabled
    And the planned address packs are QLD and NSW at version 1.0.0
    When only QLD has state_meta version 1.0.0
    Then plannedStatesReady is false
    When NSW also has state_meta version 1.0.0
    Then plannedStatesReady is true

  @ff_pack_ready_complete
  Scenario: Small-slice import failure does not mark Updated
    Given ff_pack_ready_complete is enabled
    And a tiny remote state pack downloads successfully
    When SQLite import for that state throws
    Then refresh returns Failed with the previous pack kept
    And the state is not marked Installed

  @ff_pack_ready_complete
  Scenario: Unreadable address manifest is not treated as missing
    Given ff_pack_ready_complete is enabled
    And cacheDir contains a corrupt manifest.json
    When the repository reads the pack manifest
    Then the result is Unreadable
    And it is not Missing

  @ff_pack_ready_complete
  Scenario: Bridge refresh refuses empty or unparseable remote body
    Given ff_pack_ready_complete is enabled
    And a bridge pack is already cached from the sample
    When refresh downloads a newer version whose body parses to zero bridges
    Then refresh returns Failed
    And the previous cached bridges remain
