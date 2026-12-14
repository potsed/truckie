Feature: Shared G-NAF autocomplete store with FTS (Project Butter)
  As a single-owner-operator driver
  I want address typeahead to stay snappy while several AU state packs import
  So that search stays within the Butter latency budget on one G-NAF path

  # butter-autocomplete-shared-store + butter-search-fts
  # One shared on-device SQLite store for import + UI (no open-per-factory churn).
  # FTS5 backs suggest so LIKE '%token%' does not full-scan multi-state packs.
  # G-NAF first only — no multi-dataset merges. Finished states stay searchable
  # while import continues (WAL + checkpoints unchanged).

  @project_butter @ff_shared_address_sqlite
  Scenario: Shared SQLite store backs import and autocomplete
    Given feature flag "ff_shared_address_sqlite" defaults on
    And ff_owned_address_pack is enabled
    When TruckieApp opens the address pack SQLite store for import
    And AddressAutocompleteFactory builds the owned-pack chain
    Then both paths use the same AddressPackSqliteStore instance
    And finished imported states remain searchable while other states continue

  @project_butter @ff_address_pack_fts
  Scenario: FTS5 suggest stays within Butter search budget
    Given feature flag "ff_address_pack_fts" defaults on
    And several state packs are imported into the shared G-NAF SQLite index
    When the driver types a multi-token address query after debounce
    Then suggest uses FTS MATCH (not LIKE '%token%' full scan)
    And P50 suggest latency is at most 150 ms in the unit timing harness
    And hits remain G-NAF-only (one dataset path)

  @project_butter @ff_address_pack_fts
  Scenario: FTS flag off falls back to LIKE suggest
    Given ff_address_pack_fts is disabled
    When AddressPackSqliteStore opens
    Then suggest uses the legacy LIKE token path
    And unit tests still resolve Kallangur U21 from imported rows

  @project_butter @ff_address_pack_fts
  Scenario: Bulk FTS flush does not slow pack import
    Given ff_address_pack_fts defaults on
    When a large state pack streams into AddressPackSqliteStore
    Then address rows insert without per-row FTS DELETE+INSERT
    And FTS rows flush in bulk at each import checkpoint and on state finish
    And the import-time harness shows bulk FTS faster than the legacy per-row path
    And checkpoint callbacks expose rowsCommitted for CabView / FGS progress
    And finished states remain searchable while other states continue
