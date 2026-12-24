Feature: Cold-start startup deferrals
  As a single-owner-operator driver
  I want TruckieApp cold start to skip non-critical main-thread work
  So that map-home paints sooner under dogfood load

  # Project Butter (butter-startup). Catalog: StartupDeferCatalog.
  # Not a product toggle — structural performance contract.
  # Do not break G-NAF pack import (still starts at cold start off-main).
  # Out of scope: full async FeatureFlagStore hydrate; Baseline Profiles.

  Scenario: Disclaimer and Licenses seed without force DataStore edits
    Given a fresh app start
    Then Settings disclaimer and Licenses are seeded via seedIfAbsent
    And a persisted user-off for those flags is respected
    And onCreate does not call setEnabled for those keys every launch

  Scenario: Room ActiveTour hydrate is deferred off Application construction
    Given a fresh app start
    When RoomActiveTour is constructed for the real AppDataSource
    Then Room hydrate has not run yet
    When the driver first reads or mutates the active tour
    Then Room hydrates once and restores the persisted route

  Scenario: Address pack index waits for address field focus
    Given ff_owned_address_pack and address autocomplete are enabled
    When map-home composes AddressAutocompleteFactory.create
    Then the deferred autocomplete has not loaded pack or SQLite yet
    When the driver focuses an address field or types a suggest query
    Then the pack/index loads once
    And cold-start address pack import still runs in the background after the app is loaded
