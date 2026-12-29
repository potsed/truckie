# Stop-first home pull-up

Feature flag: `ff_stop_first_pullup` (defaults **on** in production and debug).
Turning it off restores the previous home pull-up.

Gherkin: [`features/stop_first_pullup.feature`](../features/stop_first_pullup.feature).

## Home map

The driver chooses **Pickup** or **Drop-off** and selects a verified G-NAF address.
Selecting the address adds the stop, clears the search and hides its suggestions.
The first stop automatically creates and saves a route. Typed text and addresses
from other providers cannot be added as stops.

Below the stops, **Start** defaults to the driver's current location and
**Round trip** is selected, so the route returns to its start. The start stays
fixed as the driver moves. The driver can change the start to another verified
G-NAF address or return to the current location. Turning off **Round trip**
shows an **End** field for a separate verified G-NAF address.

If the current location is unavailable, the driver can still add stops. The
first location fix fills the start unless the driver has already selected one.

## Automatic optimisation

When the active route has stops, both endpoints and an active vehicle, Truckie
optimises it in the background while `ff_route_optimize` is enabled. A single
stop uses the ordered route. Start and end remain fixed. Results are discarded
if the route, stops, vehicle or routing settings changed during calculation.
If routing fails, the pull-up shows the existing routing error.

## Saved routes

**Map menu → Routes** contains **New stops**, **Create route**, saved routes and
**Stop order and optimisation**.

- **New stops** opens an empty stop list on the home map and keeps previous routes.
- **Create route** creates a named route with dates and start and end addresses.
- **Stop order and optimisation** opens the trip screen. A manual order is kept
  for the current app session until the stops or routing settings change.

This feature uses the existing Room schema. Existing routes, stops, vehicles and
downloaded packs are retained. Demo mode remains read-only.
