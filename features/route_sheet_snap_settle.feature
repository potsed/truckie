Feature: Home route sheet snap settle
  As a single-owner-operator driver
  I want the map home pull-up drawer to snap cleanly to peek, half, or full
  So that flings and nested content drags do not leave the sheet stuck between anchors

  # Product toggle: ff_map_home (ships with map-home sheet; no new surface flag)
  # Fixes nested-scroll fling settle competing with AnchoredDraggable flingBehavior.
  # Out of scope: PathRouter, map camera follow, CabView chrome.

  Scenario: Nested scroll fling settles via AnchoredDraggable fling behavior
    Given ff_map_home is enabled
    And the route drag sheet uses AnchoredDraggable with default flingBehavior
    Then nested-scroll fling settles through flingBehavior.performFling
    And nested-scroll fling does not call animateTo on the nearest anchor alone

  Scenario: Velocity-aware snap chooses the next anchor in fling direction
    Given peek, half, and full sheet anchors
    When the sheet is between peek and half with a strong upward fling
    Then the sheet settles to half or full in the fling direction
    When the sheet is between anchors with negligible velocity
    Then the sheet settles to the nearest anchor by positional threshold

  Scenario: Sheet settles onto an anchor after a drag gesture
    Given the map home route sheet is at peek
    When the driver swipes the sheet upward and releases
    Then the sheet settles onto half or full
    And the sheet offset matches an anchor position
