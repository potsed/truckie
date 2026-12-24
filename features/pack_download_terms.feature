Feature: Download notice for every data pack
  As a single-owner-operator driver
  I want each pack download to tell me the source, that the data is for my personal use, and that source's other terms
  So that I can use each downloaded pack under the terms that actually apply to it

  # Download notice, not the Licenses page.
  # Licenses stay attribution-only. Each notice lists only that pack's sources.
  # ff_pack_download_terms defaults on.

  Scenario: Download notice is feature-flagged and defaults on
    Given a fresh production start
    Then ff_pack_download_terms is on by default

  Scenario: Bridge pack download notice names each bridge source
    Given the AU low-bridges pack has downloaded
    Then the notice names TMR Structure Clearances
    And the notice names Brisbane City Council Road Height Restrictions
    And the notice names Queensland Rail
    And the notice names Transport for NSW
    And the notice names VicRoads
    And the notice says the data is for personal use
    And the notice includes the other requirements of those bridge sources
    And the notice does not include G-NAF or Linkt terms

  Scenario: Address pack download notice is limited to G-NAF terms
    Given the G-NAF address pack has downloaded
    Then the notice names G-NAF
    And the notice says the data is for personal use
    And the notice includes the G-NAF mail-use restriction
    And the notice does not include VicRoads or Linkt terms

  Scenario: Toll pack download notice is limited to toll sources
    Given the AU toll-roads pack has downloaded
    Then the notice names Linkt
    And the notice names Transport and Main Roads toll roads
    And the notice names OpenStreetMap
    And the notice names Wikipedia
    And the notice says the data is for personal use
    And the notice includes the other requirements of those toll sources
    And the notice does not include VicRoads or G-NAF terms

  Scenario: Background download still shows the notice
    Given a pack download finished while the driver was not watching
    When map home is shown
    Then the pending pack download notice is visible until the driver acknowledges it

  Scenario: Flag off hides the download notice
    Given ff_pack_download_terms is disabled
    And a pack download is pending notice
    Then the download notice is not shown
