Feature: Map overlay z-order — puck above stops above route above others
  As a single-owner-operator driver
  I want the blue location puck drawn above stop markers, with the route line
  next and bridges / other overlays below
  So that my position stays visible over pins and the polyline

  # ATNA-122 + Daniel 2026-12-03: location blue puck/dot topmost, then stop
  # points, route lines, other layers below. MapLibre native Style.addLayerAbove
  # / addLayerBelow (not Annotation zIndex). LocationComponent layer ids
  # (mapbox-location-*-layer). Same ff_map_overlay_z_order — layer-order fix
  # only; no new control path / Annotation revival.

  @ff_map_overlay_z_order @ff_stop_markers @ff_map_route_polyline @ff_bridge_markers @ff_map_location_puck
  Scenario: Truckie overlays stack with location puck topmost
    Given feature flag "ff_map_overlay_z_order" is enabled
    And bridge, stop, route, and LocationComponent layers are bound on the live MapLibre style
    When MapStyleOverlayBind reconciles overlay z-order
    Then style layer order bottom-to-top places bridges below the route line
    And the route line is below the stop symbol layer
    And LocationComponent puck layers sit above the stop symbol layer
    And the blue location puck is the topmost map overlay

  @ff_map_overlay_z_order
  Scenario: Layer placement uses MapLibre native addLayerAbove
    Given feature flag "ff_map_overlay_z_order" is enabled
    When a Truckie overlay layer is ensured on the style
    Then MapLibre Style.addLayerAbove / addLayerBelow places it relative to siblings
    And Annotation manager zIndex is not used

  @ff_map_overlay_z_order
  Scenario: Overlay z-order is feature-flagged
    Given feature flag "ff_map_overlay_z_order" is disabled
    Then MapOverlayZOrderCatalog reports disabled
    And when the flag is enabled the catalog reports enabled with native layer ordering
    And locationPuckTopmost is true
