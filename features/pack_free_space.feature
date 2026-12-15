Feature: Pack free-space gate before large downloads
  As a single-owner-operator driver
  I want Truckie to refuse a pack download when free disk is under 1.3× the expected size
  So that imports do not fail mid-way with a full disk

  # ATNA-187 PR3 — ff_pack_free_space (defaults on).
  # Gate: usable bytes >= ceil(expectedBytes * 1.3) before large whole downloads.
  # Tiny fixtures / fakes only — no full packs or network in unit tests.

  @ff_pack_free_space
  Scenario: Feature flag defaults on
    Given a fresh Truckie install with no persisted flag overrides
    Then ff_pack_free_space is enabled by default

  @ff_pack_free_space
  Scenario: Enough free space allows the download
    Given ff_pack_free_space is enabled
    And a pack expects 1000 bytes
    And usable free space is 1300 bytes
    Then the free-space gate allows the download

  @ff_pack_free_space
  Scenario: Insufficient free space blocks the download
    Given ff_pack_free_space is enabled
    And a pack expects 1000 bytes
    And usable free space is 1299 bytes
    Then the free-space gate refuses with a clear reason

  @ff_pack_free_space
  Scenario: Flag off skips the gate
    Given ff_pack_free_space is off
    And usable free space is 0 bytes
    Then the free-space gate allows the download
