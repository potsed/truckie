Feature: Licenses page for third-party dependencies
  As a single-owner-operator driver (and Play / select-user reviewer)
  I want a Settings → Licenses page that shows only the attribution each licence requires
  So that OSS / free-commercial attribution stays accurate, short, and consistent

  # ATNA-116 / ATNA-197. SoT is assets/licenses/third_party.json (UI renders from it);
  # docs/licenses.md mirrors the same inventory for humans.
  # Flag ff_licenses_page defaults on (legal / attribution surface, like disclaimer).
  # Daniel rule: name, required attribution/copyright, licence name and link only —
  # no reason/purpose/commentary about why Truckie uses each item.

  Scenario: Licenses page is feature-flagged and defaults on
    Given a fresh production start
    Then ff_licenses_page is on by default
    And Settings shows a Licenses entry
    When ff_licenses_page is turned off
    Then the Licenses entry is hidden from Settings

  Scenario: Drivers can open Licenses from Settings
    Given ff_licenses_page is on
    And the Settings screen is open
    When the driver taps Licenses
    Then the Licenses page lists third-party entries from the inventory SoT
    And each entry shows a name and licence
    And each entry omits reason purpose or commentary notes
    And the page has no intro commentary

  Scenario: Inventory covers the current stack with attribution only
    Given the licenses inventory SoT
    Then it includes MapLibre Native Android
    And it includes OpenFreeMap with OpenStreetMap attribution
    And it includes Valhalla
    And it includes G-NAF with the official Geoscape attribution wording
    And it includes TMR Structure Clearances with the official copyright notice
    And it includes BCC Road Height Restrictions with the dataset attribution notice
    And it includes Queensland Rail SEQ low rail bridges with the official copyright notice
    And it includes Transport for NSW State Roads Vertical Clearances with the official attribution
    And it includes VicRoads Height Clearances
    And no inventory entry uses unverified licence commentary
    And it includes AndroidX / Compose / Room as practical curated entries
    And it does not include ABS
    And it does not include ops-only infra entries (Caddy, Valhalla Docker)
    And no inventory entry carries purpose or commentary notes

  Scenario: OpenStreetMap / OpenFreeMap attribution is visible to drivers
    Given map home or the Licenses page
    Then OpenStreetMap contributor attribution is available to drivers
    And MapLibre map attribution remains enabled (not stripped)
