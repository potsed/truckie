Feature: Owned AU address pack (G-NAF source of truth)
  As a single-owner-operator driver
  I want stop geocoding from Truckie's versioned G-NAF address pack
  So that Navigate uses premise-precise G-NAF coords and high-quality formatted addresses

  # ATNA-109 / ATNA-111 / ATNA-115 — ff_owned_address_pack.
  # G-NAF data first only — one G-NAF-backed pack/search path.
  # Do not merge other address datasets (OpenAddresses, OSM, etc.).
  # Nominatim = typeahead UI at most until G-NAF resolves the hit (not SoT).
  # JSON primary; optional Room/FTS derived. No full national G-NAF dump in the APK.
  # National: AU bootstrap sample + downloadable full G-NAF state slices for ALL AU states.
  # Lookup scope is Australia-wide (not QLD-only). Flag defaults ON (prod + debug).

  Scenario: Owned address pack is feature-flagged
    Given the feature flag ff_owned_address_pack is off
    Then the owned address pack index is not consulted for autocomplete
    When ff_owned_address_pack is enabled
    And a local G-NAF pack covers the query
    Then autocomplete resolves the hit from the G-NAF pack premise
    And Nominatim must not supply the Navigate coordinate for that hit

  Scenario: Owned address pack defaults on for shipped builds
    Given a fresh Truckie install with no persisted flag overrides
    Then ff_owned_address_pack is enabled by default
    And OwnedAddressPack.DEFAULT_ENABLED is true

  Scenario: Pack row carries required G-NAF geocode and provenance fields
    Given an addresses JSON row with id lat lon formatted number street locality state postcode precision and G-NAF source
    When Truckie parses the owned address pack
    Then the AddressPackRecord keeps those fields without inventing missing unit
    And precision is unit house or building for SoT rows
    And id is the G-NAF ADDRESS_DETAIL_PID

  Scenario: Autocomplete yields a verified Place for Navigate from G-NAF
    Given ff_address_autocomplete and ff_owned_address_pack are enabled
    And the local G-NAF pack includes unit U21 at a G-NAF premise point
    When the driver selects that suggestion
    Then the RouteStop stores the formatted label with non-null latitude and longitude
    And the coordinates match the G-NAF pack premise not a Nominatim street centroid

  Scenario: Nominatim is typeahead only until G-NAF resolves
    Given ff_owned_address_pack is enabled
    When the driver types before a G-NAF hit is resolved
    Then Nominatim may contribute typeahead labels only
    And Navigate must wait for or use the G-NAF-resolved premise
    And public OSM incompleteness must not become SoT

  Scenario: Remote pack refresh is local-first like bridges
    Given ff_owned_address_pack is enabled
    And the local cache is at bootstrap sample version
    And the remote G-NAF address pack manifest advertises a newer version
    When the pack repository refreshes
    Then the on-device cache stores the newer version
    And subsequent loadActive reads local cache without networking

  Scenario: QLD G-NAF ETL produces owned pack schema
    Given a G-NAF extract filtered to QLD
    When the G-NAF ETL runs
    Then the output pack region is QLD
    And each row id is an ADDRESS_DETAIL_PID
    And each row has premise lat lon unit-or-number street locality state postcode precision and G-NAF provenance
    And no non-G-NAF address rows are present

  Scenario: National G-NAF ETL produces one pack per AU state
    Given a G-NAF extract covering Australia
    When the G-NAF ETL runs for all AU states
    Then it emits a pack for each of ACT NSW NT QLD SA TAS VIC WA
    And each pack region matches its state filter
    And every row id is an ADDRESS_DETAIL_PID from that state
    And no non-G-NAF address rows are present

  Scenario: Kallangur U21 resolves from the owned pack
    Given ff_owned_address_pack is enabled
    And the active pack includes GAQLD163067541 for U21 1-31 Elsie Street Kallangur
    When the driver types U21 1-31 Elsie Street Kallangur
    Then the top verified suggestion uses G-NAF coords -27.25532783 152.99620218
    And placeId is GAQLD163067541
    And Nominatim street centroids are not used for that hit

  Scenario: National bootstrap covers every AU state for dogfood
    Given ff_owned_address_pack is enabled
    And the active pack is the AU national bootstrap sample
    Then the pack region is AU
    And the pack includes at least one premise-precise G-NAF row for each of ACT NSW NT QLD SA TAS VIC WA
    And QLD still includes GAQLD163067541

  Scenario: State slice refresh merges into the AU pack without multi-dataset blends
    Given ff_owned_address_pack is enabled
    And the active pack is an AU G-NAF pack
    When a newer NSW G-NAF state pack refreshes
    Then NSW rows in the on-device cache are replaced from that G-NAF pack
    And rows for other states are retained
    And autocomplete still uses one G-NAF AddressPackIndex path

  # ATNA-146 — full G-NAF packs (not #100 national samples)
  Scenario: Remote catalog advertises full per-state G-NAF Release assets
    Given ff_owned_address_pack is enabled
    Then OwnedAddressPack.REMOTE_VERSION is a non-sample full pack semver
    And OwnedAddressPack.COVERAGE is FULL
    And statePackSpecs lists ACT NSW NT QLD SA TAS VIC WA
    And each state downloadUrl is an HTTPS GitHub Release asset ending in .json.gz
    And the optional whole-AU downloadUrl also ends in .json.gz

  Scenario: Cold start refreshes every AU state full pack
    Given ff_owned_address_pack is enabled
    And the local cache is still the bootstrap national sample
    And remote full G-NAF state packs are available for every AU state
    When the address pack repository refreshes all state packs
    Then each state pack is streamed into the on-device SQLite G-NAF index
    And subsequent loadActive reads local cache without networking
    And autocomplete searches all of Australia via one G-NAF path
    And Nominatim remains typeahead only until G-NAF resolves

  Scenario: Gzipped remote pack bodies decompress on download
    Given ff_owned_address_pack is enabled
    And a remote state pack downloadUrl points at a .json.gz asset
    When the pack downloader fetches that asset
    Then the repository stream-gunzips into SQLite without holding the whole body in RAM
    And the imported state region matches the pack manifest

  Scenario: Pack search matches units ranges abbreviations and street-only
    Given a full G-NAF SQLite index includes U21 1-31 Elsie Street Kallangur and 10 Queen Street Brisbane City
    When the driver types "U21 1-31 Elsie Street Kallangur"
    Then the top hit is GAQLD163067541 with G-NAF coords
    When the driver types "1-31 Elsie Street" or "Elsie Street Kallangur"
    Then Elsie complex / street matches return from G-NAF
    When the driver types "10 Queen St Brisbane"
    Then 10 Queen Street Brisbane City resolves from G-NAF (St expands to Street)

  Scenario: Bootstrap street-only does not lock Nominatim typeahead
    Given only the tiny bootstrap sample is loaded (no SQLite state import yet)
    When the driver types a street-only query that happens to hit the sample
    Then Nominatim may still contribute typeahead labels
    And premise-precise bootstrap hits remain usable before full AU import

  Scenario: Pack download import shows CabView progress
    Given ff_owned_address_pack is enabled
    When cold start refreshes every AU state full pack
    Then CabView shows a compact address pack import indicator in Settings
    And a floating Downloading Data Packs badge shows packs and MB progress while Running
    And the route drawer does not show the address pack import indicator
    And the Settings label is per-state counts or percent with no commentary
    And Done shows full completion
    And Failed shows Retry which restarts the refresh

  Scenario: Pack import yields to interactive work (Project Butter)
    Given ff_owned_address_pack is enabled
    When cold start refreshes every AU state full pack
    Then the import thread runs at THREAD_PRIORITY_BACKGROUND
    And the G-NAF SQLite index uses write-ahead logging
    And progress listener callbacks are posted to the main looper
    And suggest readers are not blocked by default journal locking during import

  Scenario: Pack import is background resumable and nearest-first (Project Butter)
    Given ff_owned_address_pack is enabled
    When the app schedules G-NAF pack import
    Then import runs via WorkManager with a foreground notification (not tied to a screen)
    And states are ordered nearest-first from last-known location (else rego state, else catalog order)
    And each state commits chunk checkpoints so a kill resumes without restarting from zero
    And a finished state is immediately searchable while others continue
    And progress completed/total stays accurate across resume

  # ATNA-166 — cold-start crash after #115 (expedited CoroutineWorker)
  Scenario: Expedited pack import declares foreground info and dataSync FGS
    Given ff_owned_address_pack is enabled
    And AddressPackImportWorker is enqueued as expedited unique work
    Then getForegroundInfo returns a dataSync ForegroundInfo (not IllegalStateException Not implemented)
    And the app manifest declares SystemForegroundService with foregroundServiceType dataSync
    And FOREGROUND_SERVICE_DATA_SYNC remains declared
