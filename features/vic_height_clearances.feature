Feature: Victorian DTP / VicRoads height clearances in the AU low-bridges pack
  As a single-owner-operator driver
  I want Truckie to consume official Victorian height clearances from the shared pack
  So that published HV_MIN values stay unchanged and VicRoads is acknowledged

  # Uses existing ff_au_low_bridges_pack and ff_licenses_page.
  # Heights come only from the official FeatureServer HV_MIN field.
  # Records without an official height stay out. Coordinates come from the official record.

  Scenario: Victorian pack rows parse with published HV_MIN and VicRoads provenance
    Given a bridges JSON row from VicRoads / DTP Height Clearances
    When Truckie verifies and parses the pack JSON
    Then the BridgePoint keeps the published clearanceHeightM and VicRoads source
    And missing lga or weightRestriction stay null

  Scenario: App downloads pack v0.3.0 that adds Victorian rows
    Given ff_au_low_bridges_pack is enabled
    And the remote au-low-bridges manifest advertises version "0.3.0"
    When the pack repository refreshes from the OSS pack URL
    Then the on-device cache stores version "0.3.0"

  Scenario: Licenses page acknowledges VicRoads
    Given the licenses inventory SoT
    Then it includes VicRoads Height Clearances
    And the VicRoads entry acknowledges VicRoads as the copyright owner

  Scenario: Legal obligations list includes VicRoads terms
    Given the legal obligations list
    Then the list names VicRoads
    And the list says the data is for personal use
    And the list includes the other VicRoads Height Clearance map terms
    And a Victorian pack download does not show its own acknowledgment popup
