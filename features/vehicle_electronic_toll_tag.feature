Feature: Vehicle electronic toll tag serial
  As a single-owner-operator driver
  I want to store my vehicle's electronic toll tag serial number
  So that Truckie uses tagged rates when a serial is present and
  video-matching rates when the serial is empty

  # ATNA-132 — replace boolean hasElectronicTollTag with optional serial.
  # No separate boolean: presence of a non-blank serial = has tag;
  # empty / absent = no tag → video-matching extras apply.
  # Flag ff_vehicle_electronic_toll_tag defaults ON (prod + debug).
  # Room v4 migrates boolean column → electronicTollTagSerial TEXT.

  @ff_vehicle_electronic_toll_tag
  Scenario: Electronic toll tag serial is feature-flagged and defaults on
    Given a fresh production start
    Then ff_vehicle_electronic_toll_tag is on by default
    And the Vehicles edit form can show the electronic toll tag serial field

  @ff_vehicle_electronic_toll_tag
  Scenario: Empty serial uses video-matching rates
    Given a vehicle with electronicTollTagSerial empty
    And the pack has a Gateway Murarrie class_4_hcv toll plus operator video_matching
    When Truckie estimates the passage cost for that toll point
    Then the breakdown includes the toll amount and the video_matching extra

  @ff_vehicle_electronic_toll_tag
  Scenario: Non-empty serial uses tagged rates
    Given a vehicle with electronicTollTagSerial "ABCD123456"
    And the pack has a Gateway Murarrie class_4_hcv toll plus operator video_matching
    When Truckie estimates the passage cost for that toll point
    Then the breakdown includes the toll amount only
    And video_matching is omitted

  @ff_vehicle_electronic_toll_tag
  Scenario: Room migrates boolean tag to serial column
    Given a Room database at schema version 3 with hasElectronicTollTag
    When Truckie migrates to version 4
    Then vehicles keep their other fields
    And electronicTollTagSerial is null for migrated rows
    And hasElectronicTollTag column is gone
