Feature: Atomic pack install with header verification
  As a single-owner-operator driver
  I want on-disk address, bridge, and toll packs written atomically and verified before promote
  So that a killed download never leaves a half-written pack and never replaces a good install

  # ATNA-187 — ff_pack_atomic_install (defaults on).
  # Ideas from Vela datapack loading review (docs/vela-datapack-loading.md §12) —
  # no Vela GPL-3.0 code copied.
  # Stage to .tmp, verify (SQLite header / JSON parse / schema+version), then
  # rename into place; keep the previous pack on any failure.
  # Applies to address, bridge, and toll on-disk pack files.
  # Follow-ups (not this feature): delta/patch updates, Wi-Fi auto-update policy,
  # separate keeper foreground service.

  @ff_pack_atomic_install
  Scenario: Feature flag defaults on
    Given a fresh Truckie install with no persisted flag overrides
    Then ff_pack_atomic_install is enabled by default
    And PackAtomicInstallCatalog.DEFAULT_ENABLED is true

  @ff_pack_atomic_install
  Scenario: Atomic text write stages then renames
    Given ff_pack_atomic_install is enabled
    When Truckie writes an on-disk pack file via AtomicFiles
    Then content is written to a sibling .tmp first
    And the target is replaced only after a successful rename
    And no orphan .tmp remains after success

  @ff_pack_atomic_install
  Scenario: Failed promote keeps the previous pack
    Given ff_pack_atomic_install is enabled
    And an installed pack file already exists on disk
    When a staged replace fails before the final rename succeeds
    Then the previous pack content remains at the target path
    And the incomplete staged file is cleaned up

  @ff_pack_atomic_install
  Scenario: SQLite header must be present before promote
    Given ff_pack_atomic_install is enabled
    When a candidate pack file lacks the SQLite format 3 header
    Then PackFileVerifier rejects it
    And the previous on-disk pack is not replaced

  @ff_pack_atomic_install
  Scenario: Address pack JSON requires parseable schema and version
    Given ff_pack_atomic_install is enabled
    When a staged address pack body is not valid JSON or lacks schemaVersion and version
    Then PackFileVerifier rejects it before cache promote
    And CachedAddressPackRepository keeps the previous cache

  @ff_pack_atomic_install
  Scenario: Bridge and toll pack JSON require parseable schema before promote
    Given ff_pack_atomic_install is enabled
    When a staged bridge or toll pack body fails JSON parse or schema checks
    Then PackFileVerifier rejects it
    And the previous bridge or toll cache remains installed

  @ff_pack_atomic_install
  Scenario: Streaming address download writes through a temp file
    Given ff_pack_atomic_install is enabled
    And UrlAddressPackDownloader streams a state pack to disk
    Then bytes land in a .tmp file during transfer
    And the final pack path is atomically replaced only after the stream completes
    And a failed stream deletes the partial .tmp without clobbering an older good file
