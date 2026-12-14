Feature: Download nearest / covering address packs only
  As a single-owner-operator driver
  I want Truckie to download only the G-NAF state pack(s) that cover my area
  So that cold start does not pull all ~773 MB of AU packs when I only need my region

  # ATNA-176 — ff_nearest_address_pack_only (defaults on).
  # Cold start resolves last-known location (else Brisbane/QLD default when
  # permission denied / no fix) → covering state pack(s), plus any neighbour
  # whose coverage lies within BORDER_BUFFER_KM = 250 km of the fix.
  # Buffer rationale: average Truckie driver travels 250–500 km/day, so 250 km
  # keeps neighbouring packs ready without downloading all of AU.
  # Interior → one pack; near a border (QLD/NSW, VIC/SA, NSW/ACT, …) → both.
  # Other AU states stay available from Settings without redesigning UI.
  # When a route start/stop/end is in a state whose pack is missing, show a
  # simple prompt to download that pack (verified G-NAF autocomplete needs it).
  # Badge "N of N Packs · % of MB" uses the reduced selected set only.
  # Keeps G-NAF verified-autocomplete SoT and ff_address_pack_import_throttle.
  # Flag off restores downloading every AU state (nearest-first order).

  @ff_nearest_address_pack_only
  Scenario: Feature flag defaults on
    Given a fresh Truckie install with no persisted flag overrides
    Then ff_nearest_address_pack_only is enabled by default
    And NearestAddressPackCatalog.DEFAULT_ENABLED is true
    And NearestAddressPackCatalog.BORDER_BUFFER_KM is 250

  @ff_nearest_address_pack_only
  Scenario: Interior Rockhampton downloads QLD only
    Given ff_owned_address_pack and ff_nearest_address_pack_only are enabled
    And the driver's last-known location is Rockhampton (well inside QLD, >250 km from NSW)
    When cold start plans default address pack downloads
    Then the selected packs are only QLD
    And the Downloading Data Packs badge total is 1 of 1 packs
    And badge MB total is QLD's expected compressed size only

  @ff_nearest_address_pack_only
  Scenario: QLD and NSW border downloads both packs
    Given ff_owned_address_pack and ff_nearest_address_pack_only are enabled
    And the driver's last-known location is near the QLD/NSW border within 250 km of both
    When cold start plans default address pack downloads
    Then the selected packs are QLD and NSW
    And the Downloading Data Packs badge total is 2 of 2 packs

  @ff_nearest_address_pack_only
  Scenario: VIC and SA border downloads both packs
    Given ff_owned_address_pack and ff_nearest_address_pack_only are enabled
    And the driver's last-known location is near the VIC/SA border within 250 km of both
    When cold start plans default address pack downloads
    Then the selected packs are VIC and SA
    And the Downloading Data Packs badge total is 2 of 2 packs

  @ff_nearest_address_pack_only
  Scenario: NSW and ACT border downloads both packs
    Given ff_owned_address_pack and ff_nearest_address_pack_only are enabled
    And the driver's last-known location is near Canberra within 250 km of NSW and ACT
    When cold start plans default address pack downloads
    Then the selected packs are ACT and NSW
    And the Downloading Data Packs badge total is 2 of 2 packs

  @ff_nearest_address_pack_only
  Scenario: Location outside AU uses nearest pack only
    Given ff_owned_address_pack and ff_nearest_address_pack_only are enabled
    And the driver's last-known location is in the Tasman Sea east of Sydney
    When cold start plans default address pack downloads
    Then the selected packs include the nearest AU state pack
    And packs farther than 250 km from every state coverage are omitted

  @ff_nearest_address_pack_only
  Scenario: Permission denied falls back to Brisbane default
    Given ff_owned_address_pack and ff_nearest_address_pack_only are enabled
    And no last-known location is available
    When cold start plans default address pack downloads
    Then the location falls back to the Brisbane default
    And the selected packs are QLD and NSW
    # Brisbane is within 250 km of NSW — matches the day-travel buffer.

  @ff_nearest_address_pack_only
  Scenario: Settings can add other state packs on demand
    Given ff_owned_address_pack and ff_nearest_address_pack_only are enabled
    And QLD is already installed from the default selection
    When the driver requests WA from Settings
    Then WA is added to the requested pack set
    And import is enqueued for the missing requested packs
    And G-NAF autocomplete remains one SQLite search path
    And ff_address_pack_import_throttle behaviour is unchanged

  @ff_nearest_address_pack_only
  Scenario: Flag off restores full AU catalog download
    Given ff_owned_address_pack is enabled
    And ff_nearest_address_pack_only is disabled
    When cold start plans default address pack downloads
    Then all eight AU state packs are selected
    And the Downloading Data Packs badge total is 8 of 8 packs

  @ff_nearest_address_pack_only
  Scenario: Missing pack for route stop prompts download
    Given ff_owned_address_pack and ff_nearest_address_pack_only are enabled
    And only QLD is installed
    When the driver verifies a stop address in WA
    Then Truckie surfaces a simple prompt to download the WA pack
    And accepting the prompt adds WA to the requested pack set and enqueues import
