Feature: CabView redesign (Stitch)
  As a single-owner-operator driver
  I want a unique CabView navy/amber cab-mount UI
  So that Truckie is glanceable and not a Spoke clone

  # ATNA-149 Phase 1: theme + components + Map home + Navigate + legal notice + Settings.
  # Flag ff_cabview_redesign — on in debug; seed in production once approved.
  # Polish only: no routing / Valhalla / G-NAF / Optimise / Maps handoff / Demo behaviour changes.

  @ff_cabview_redesign
  Scenario: CabView redesign is feature-flagged
    Given the feature flag ff_cabview_redesign exists
    Then CabViewCatalog.DEFAULT_ENABLED is false
    And CabViewCatalog.ENABLED_BY_DEFAULT_IN_DEBUG is true
    And CabViewCatalog.usesSpokeCloneLayout is false
    And CabViewCatalog.saysVehicleNeverTruck is true
    When ff_cabview_redesign is enabled
    Then CabView theme tokens light and dark are used
    And Plus Jakarta Sans and Inter are the bundled typefaces
    When ff_cabview_redesign is disabled
    Then the previous Material Truckie look is restored

  @ff_cabview_redesign
  Scenario: Required legal bridge notice shows once then persists dismissed
    Given ff_cabview_redesign is enabled
    And Navigate is active
    And the legal bridge notice has not been dismissed
    Then a dismissible card shows the required low-bridge disclaimer
    And the card offers "I understand"
    When the driver taps "I understand"
    Then the card is hidden
    And the dismissed state is persisted
    And Settings still shows a short muted legal line

  @ff_cabview_redesign
  Scenario: CabView removes unhelpful commentary
    Given ff_cabview_redesign is enabled
    Then Settings omits stub notes routing status helper copy and long disclaimer body
    And the route sheet omits degraded stub PathRouter notices
    And only the required legal disclaimers remain

  @ff_cabview_redesign
  Scenario: Vehicle terminology never Truck
    Given CabView copy audits run
    Then user-facing CabView labels say Vehicle
    And they do not use Truck as a product noun except Truckie

  @ff_cabview_redesign
  Scenario: Map home CabView chrome
    Given ff_cabview_redesign and ff_map_home are enabled
    Then the map shows a circular menu Recenter orientation lock and Vehicle profile pill
    And Navigate uses a navy course chevron pointer not a large blue puck

  @ff_cabview_redesign
  Scenario: Phase 2 route sheets and Trip stay CabView
    Given ff_cabview_redesign is enabled
    Then the active route Navigate button uses amber CabView styling
    And create-route uses CabView headline typography
    And Pickup and Drop-off chips use short CabView labels
    And verified-address instructional hints are hidden
    And Trip Optimise omits the "Optimize for this vehicle" lead-in
    And list Home omits Auto status commentary
    And Blocked route uses CabView title plus primary and secondary CTAs

  @ff_cabview_redesign
  Scenario: Phase 3 Vehicles Driver Licenses Demo and map-first chrome
    Given ff_cabview_redesign is enabled
    Then Vehicles list shows Active badge without tap-row commentary
    And Vehicle edit groups Identity Dimensions Mass and Toll sections
    And electronic toll tag help copy is hidden
    And Driver placeholder shows Checks and Notes entries without future-tense commentary
    And Licenses omits the long intro paragraph
    And DEMO MODE pill uses restrained amber
    And the bottom tab bar is hidden on every route
    And map overflow includes Driver between Vehicles and Settings
    And primary tabs opened from overflow show Up back to the map
    And Stop edit/view use short Pickup and Drop-off labels
    And Trip reorder uses Up Down Delete not emoji markers
    And create-route Route name omits (optional) help text
    And CabViewCopyAudit covers all CabView-visible string resources

  @ff_cabview_redesign
  Scenario: Dark mode button labels stay readable
    Given ff_cabview_redesign is enabled
    And CabView Appearance is Dark
    Then filled primary button labels contrast with the navy container
    And outlined secondary button labels contrast with the dark background
    And amber primary button labels stay navy on amber
    And light mode keeps white labels on navy fills and navy labels on outlined buttons
