Feature: Address pack download notice
  As a driver downloading a G-NAF address pack
  I want G-NAF source and licence terms kept with the other legal obligations
  So that I am not shown a separate popup for every address pack or tile

  # G-NAF required terms stay on the one legal obligations list.
  # Address pack and tile downloads do not show their own notice card.
  # Licence attribution uses only the official Adapted Material wording from
  # data.gov.au G-NAF. Other required notices: EULA / CC BY 4.0, dataset URI,
  # as-is disclaimer, mail-use restriction, Australian Privacy Principles.

  @ff_address_pack_download_notice
  Scenario: Feature flag defaults on
    Given a fresh Truckie install with no persisted flag overrides
    Then ff_address_pack_download_notice is the address pack download notice flag
    And AddressPackDownloadNoticeCatalog.DEFAULT_ENABLED is true

  @ff_address_pack_download_notice
  Scenario: G-NAF terms stay on the legal obligations list
    Given ff_address_pack_download_notice is on
    And ff_owned_address_pack is on
    Then the legal obligations list names Geoscape G-NAF as the source
    And the legal obligations list says the data is for personal use
    And the legal obligations list uses the official G-NAF Adapted Material attribution
    And the legal obligations list refers to the Open G-NAF EULA and CC BY 4.0
    And the legal obligations list includes the G-NAF dataset URI
    And the legal obligations list includes the as-is warranty disclaimer
    And the legal obligations list includes the mail-use restriction
    And the legal obligations list includes the Australian Privacy Principles

  @ff_address_pack_download_notice
  Scenario: Address pack or tile download does not show a separate notice
    Given ff_address_pack_download_notice is on
    And ff_owned_address_pack is on
    When an address pack download is running
    Then the address pack download notice card is hidden
    When an address tile download finishes
    Then the address pack download notice card is hidden

  @ff_address_pack_download_notice
  Scenario: Flag off or idle download still hides the address notice card
    Given ff_owned_address_pack is on
    And an address pack download is running
    When ff_address_pack_download_notice is off
    Then the address pack download notice card is hidden
    When ff_address_pack_download_notice is on
    And address pack import is Idle
    Then the address pack download notice card is hidden
