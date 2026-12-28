# Individual toll road selection

**Flag:** `ff_individual_toll_selection` — defaults **ON** in production and debug.
Requires `ff_tolls` and `ff_au_toll_roads_pack`.
**Gherkin:** `features/individual_toll_selection.feature`

## Settings

When **Allow some** is selected, Settings shows one checkbox for each toll road
in the active local toll pack. A checked road remains available under the
existing Allow some routing preferences. An unchecked road is excluded from
in-app routing. Each road retains its existing toll-point prices and distances
around the toll.

All roads start checked. Choices are saved immediately in the existing settings
SharedPreferences under `toll_disallowed_roads`, using stable pack road ids.
The existing `toll_preference`, other settings, and toll pack data are unchanged.
Saved ids for roads temporarily absent from a pack are retained.

**Avoid all** and **Allow all** keep their existing behavior and hide the
individual choices. Returning to **Allow some** restores the saved choices.
Turning off the feature flag restores the previous list and routing behavior
without deleting saved choices.

## Routing

Navigate, Optimise, and the home map use the same toll choices.
`/route` and `/optimized_route` send Valhalla `exclude_locations` for the
disallowed roads, with a 60 m radius to cover both carriageways. Existing bridge
`exclude_polygons` are sent separately and remain in place.

Each recorded toll position contributes one exclusion. An open centreline uses
its middle vertex, and duplicate locations are removed. The exclusion depends
on the locations recorded in the toll pack; it does not describe every segment
of a toll road.

Valhalla's default limit is 50 excluded locations. If the saved choices exceed
that limit, the router requests a route and retries with exclusions for the
disallowed roads that route encounters. If no route is available, or the
required exclusions still exceed the limit, routing reports a blocked route.
The router does not retry a blocked request by removing the driver's toll
exclusions.

Previously computed map and navigation routes are discarded when their
individual toll choices differ from the current choices. The map then computes
a new route.

The Settings detour-distance calculation continues to compare its own
allow-tolls and avoid-tolls routes. External navigation handoff still sends
the start, ordered stops, and end to the external navigation app.
