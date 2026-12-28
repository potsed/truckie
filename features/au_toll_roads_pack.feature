Feature: Australia toll-roads pack (national)
  As a single-owner-operator driver
  I want Truckie to consume one local-first AU toll-roads JSON pack
  So that map positions, road identity, toll fees, and admin extras
  (including video matching) are available for Allow-some / richer costing

  # ATNA-131 — ff_au_toll_roads_pack (defaults ON).
  # One national pack only — do not split SEQ / Toowoomba / states into
  # separate downloadable packs; grow coverage inside this pack.
  # Mirror bridge-pack local-first: loadActive never networks; refresh only
  # when remote version is newer. Bootstrap bundled AU sample (QLD seed rows
  # including Toowoomba Bypass) with clear upgrade path to a published Release.
  # Pack includes fee types + amounts + provenance per road/operator.
  # Fees are public on operator sites (Linkt); Wikipedia is national inventory
  # + cited price tables. Corridor positions may store an official OSM
  # centreline path whose endpoints bound Allow-some detour routing;
  # gantry points stay coordinates.
  # Vehicle optional electronicTollTagSerial (ATNA-132):
  # empty = video-matching rates; non-empty = tagged rates (omit video matching).
  # See features/vehicle_electronic_toll_tag.feature.

  @ff_au_toll_roads_pack
  Scenario: Toll pack is feature-flagged and defaults on
    Given a fresh production start
    Then ff_au_toll_roads_pack is on by default
    And the toll pack repository can load the bundled AU sample

  @ff_au_toll_roads_pack
  Scenario: Shared pack schema parses roads, positions, fees, and admin extras
    Given ff_au_toll_roads_pack is enabled
    And a toll pack JSON includes operators with video_matching admin fees
    And roads with positions, toll points, and class amounts with source provenance
    When Truckie parses the pack JSON
    Then each road keeps id name state operatorId and positions
    And each fee keeps type amountAud vehicleClass period and source
    And operator adminFees include video_matching with appliesWhen electronic_tag_not_detected
    And Toowoomba Bypass is in the same national pack as SEQ roads

  @ff_au_toll_roads_pack
  Scenario: Local-first load never networks; refresh only when newer
    Given ff_au_toll_roads_pack is enabled
    And the local cache is at bootstrap sample version
    When loadActive runs
    Then no network download occurs
    And the on-device pack exposes AU toll roads including QLD seed rows
    When a remote manifest advertises a newer version
    Then refresh downloads and stores the newer pack
    And subsequent loadActive reads cache without networking

  @ff_au_toll_roads_pack
  Scenario: Flag off uses NoOp downloader
    Given ff_au_toll_roads_pack is disabled
    When the app starts
    Then the toll pack downloader stays NoOp
    And no remote au-toll-roads refresh runs

  @ff_au_toll_roads_pack
  Scenario: Allow-some can list pack roads for a future allowlist
    Given ff_au_toll_roads_pack is enabled
    And the active toll pack is loaded
    When Allow-some requests candidate toll roads
    Then the catalog returns stable road ids and display names from the pack
    And individual road choices are described in features/individual_toll_selection.feature
    And Settings Allow some lists pack toll points (features/allow_some_toll_list.feature)

  @ff_au_toll_roads_pack @ff_vehicle_electronic_toll_tag
  Scenario: Vehicle electronic toll tag serial changes fee extras
    Given a vehicle with electronicTollTagSerial empty
    And the pack has a Gateway Murarrie class_4_hcv toll plus operator video_matching
    When Truckie estimates the passage cost for that toll point
    Then the breakdown includes the toll amount and the video_matching extra
    When the vehicle electronicTollTagSerial is "ABCD123456"
    Then the breakdown includes the toll amount only
    And video_matching is omitted
