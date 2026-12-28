Feature: One pack download acknowledgment
  As a single-owner-operator driver
  I want one acknowledgment that points to the list of my legal obligations
  So that I am not asked to acknowledge copyright terms for every pack or tile

  # One acknowledgment, shown once. Full obligations live on one list.
  # Licenses stay attribution-only. Safety disclaimers stay short and once in context.
  # ff_pack_download_terms defaults on.

  Scenario: Download acknowledgment is feature-flagged and defaults on
    Given a fresh production start
    Then ff_pack_download_terms is on by default

  Scenario: First pack download shows one short acknowledgment
    Given a data pack has downloaded
    And the download acknowledgment has not been accepted
    Then one acknowledgment is shown
    And the acknowledgment points to the legal obligations list
    And the acknowledgment does not list each pack source
    And the acknowledgment offers "I understand"
    And the acknowledgment offers "Legal obligations"

  Scenario: Later pack or tile downloads do not show another acknowledgment
    Given the driver has accepted the download acknowledgment
    When another pack or address tile downloads
    Then the download acknowledgment is not shown again

  Scenario: Background download still shows the one acknowledgment
    Given a pack download finished while the driver was not watching
    When map home is shown
    Then the pending download acknowledgment is visible until the driver accepts it

  Scenario: Legal obligations list holds every pack source term
    Given the legal obligations list
    Then it names TMR Structure Clearances
    And it names Brisbane City Council Road Height Restrictions
    And it names Queensland Rail
    And it names Transport for NSW
    And it names VicRoads
    And it names G-NAF
    And it names Linkt
    And it names Transport and Main Roads toll roads
    And it names OpenStreetMap
    And it names Wikipedia
    And it says the data is for personal use
    And it includes the other requirements of those sources' terms

  Scenario: Settings can reopen the legal obligations list
    Given ff_pack_download_terms is on
    Then Settings shows a Legal obligations entry
    When the driver opens Legal obligations
    Then the legal obligations list is shown

  Scenario: Flag off hides the acknowledgment
    Given ff_pack_download_terms is disabled
    And a pack download is pending acknowledgment
    Then the download acknowledgment is not shown
