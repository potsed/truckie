Feature: Cancel in-progress pack downloads
  As a driver
  I want to cancel a pack download that is already running
  So that I can stop the transfer without losing packs that already finished

  # Product toggle: ff_cancel_pack_downloads (defaults on).
  # One Cancel control while a download is in progress.
  # Covers address tiles, address state packs, bridges, tolls, and the
  # Downloading Data Packs pill. Finished packs stay installed.

  @ff_cancel_pack_downloads
  Scenario: Feature flag defaults on
    Given a fresh Truckie install with no persisted flag overrides
    Then ff_cancel_pack_downloads is enabled by default
    And PackDownloadCancelCatalog.DEFAULT_ENABLED is true

  @ff_cancel_pack_downloads
  Scenario: Flag off hides Cancel
    Given ff_cancel_pack_downloads is disabled
    And a pack download is Running
    Then the Cancel control is hidden

  @ff_cancel_pack_downloads
  Scenario: Running address tile download shows one Cancel control
    Given ff_cancel_pack_downloads is enabled
    And G-NAF address tile import is Running
    Then one Cancel control is shown
    And the Downloading Data Packs pill stays visible

  @ff_cancel_pack_downloads
  Scenario: Running address state pack download shows Cancel
    Given ff_cancel_pack_downloads is enabled
    And a G-NAF state pack import is Running
    Then one Cancel control is shown

  @ff_cancel_pack_downloads
  Scenario: Running bridge or toll download shows Cancel
    Given ff_cancel_pack_downloads is enabled
    And a bridge or toll pack download is Running
    Then one Cancel control is shown

  @ff_cancel_pack_downloads
  Scenario: Cancel stops the in-progress download
    Given ff_cancel_pack_downloads is enabled
    And a pack download is Running
    When the driver taps Cancel
    Then the in-progress download stops
    And the Cancel control is hidden
    And remaining unfinished packs are not started

  @ff_cancel_pack_downloads
  Scenario: Cancel keeps finished packs installed
    Given ff_cancel_pack_downloads is enabled
    And QLD and tile g50_31_79 already finished installing
    And another pack download is Running
    When the driver taps Cancel
    Then QLD stays installed
    And tile g50_31_79 stays installed
    And finished bridge and toll packs stay installed

  @ff_cancel_pack_downloads
  Scenario: Failed download still offers Retry
    Given ff_cancel_pack_downloads is enabled
    And address pack import is Failed
    Then the Cancel control is hidden
    And Retry is still offered

  @ff_cancel_pack_downloads
  Scenario: Automatic pan or travel does not restart a cancelled download
    Given ff_cancel_pack_downloads is enabled
    And the driver cancelled an in-progress download
    When the map pans or travel requests more address tiles
    Then those automatic requests do not start a new download

  @ff_cancel_pack_downloads
  Scenario: An explicit download can start again after cancel
    Given ff_cancel_pack_downloads is enabled
    And the driver cancelled an in-progress download
    When the driver taps Download, Retry, or a missing-pack prompt
    Then a pack download may start again
