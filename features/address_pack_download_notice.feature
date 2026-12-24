Feature: Address pack download notice
  As a driver downloading a G-NAF address pack
  I want the download to show the source, personal-use, and G-NAF licence terms
  So that I can see the required notice in context of the download

  # Shown on address pack download (tiles or whole-state packs).
  # Licence attribution uses only the official Adapted Material wording from
  # data.gov.au G-NAF. Other required notices: EULA / CC BY 4.0, dataset URI,
  # as-is disclaimer, mail-use restriction, Australian Privacy Principles.
  # Shown once, then dismissed. Flag off hides the notice.

  @ff_address_pack_download_notice
  Scenario: Feature flag defaults on
    Given a fresh Truckie install with no persisted flag overrides
    Then ff_address_pack_download_notice is the address pack download notice flag
    And AddressPackDownloadNoticeCatalog.DEFAULT_ENABLED is true

  @ff_address_pack_download_notice
  Scenario: Download notice shows source, personal use, and required G-NAF terms
    Given ff_address_pack_download_notice is on
    And ff_owned_address_pack is on
    When an address pack download is running
    Then the download notice names Geoscape G-NAF as the source
    And the download notice says the data is for personal use
    And the download notice uses the official G-NAF Adapted Material attribution
    And the download notice refers to the Open G-NAF EULA and CC BY 4.0
    And the download notice includes the G-NAF dataset URI
    And the download notice includes the as-is warranty disclaimer
    And the download notice includes the mail-use restriction
    And the download notice includes the Australian Privacy Principles
    And the download notice offers "I understand"

  @ff_address_pack_download_notice
  Scenario: Notice shows once during download then stays dismissed
    Given ff_address_pack_download_notice is on
    And ff_owned_address_pack is on
    And the address pack download notice has not been dismissed
    When an address pack download is running
    Then the address pack download notice card is shown
    When the driver taps "I understand"
    Then the address pack download notice card is hidden
    And a later address pack download does not show the notice again

  @ff_address_pack_download_notice
  Scenario: Flag off or idle download hides the notice
    Given ff_owned_address_pack is on
    And an address pack download is running
    When ff_address_pack_download_notice is off
    Then the address pack download notice card is hidden
    When ff_address_pack_download_notice is on
    And address pack import is Idle
    Then the address pack download notice card is hidden
