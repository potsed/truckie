# Stop-first home pull-up

Feature flag: `ff_stop_first_pullup` (defaults **on** in production and debug).
Turning it off restores the previous home pull-up.

Gherkin: [`features/stop_first_pullup.feature`](../features/stop_first_pullup.feature).

## Home map

The driver chooses **Pickup**, **Drop-off** or **Other** and selects a verified G-NAF address.
Choosing **Other** lists **Refuel**, **Break**, and **Vehicle Maintenance**. Break covers a meal, toilets, and similar stops. Vehicle Maintenance covers wash, service, and repair. Meal, Toilets, Rest or sleep, Vehicle wash, Service, and Repair are not separate options. The saved stop shows the chosen option.
Selecting the address adds the stop to today's trip, clears the search and hides its suggestions.
Adding a stop does not create a route. Typed text and addresses from other providers cannot be added as stops.

With `ff_daily_start_end` on, a default start and end chosen in Settings are added to that trip as stops. The pull-up still offers only pickup, drop-off and other. See [daily-start-end.md](./daily-start-end.md).
If the current location is unavailable, the driver can still add stops.

## Optimisation

When the day's stops have coordinates and an active vehicle, Truckie optimises the visit order in the background while `ff_route_optimize` is enabled.
When today's trip has start and end stops, those stops stay first and last. Otherwise the current location is used as the routing origin when a fix is available. Those routing endpoints are not saved as a named route.
A single work stop uses the ordered route. Results are discarded if the stops, vehicle or routing settings changed during calculation.
If routing fails, the pull-up shows the existing routing error.

## Saved routes

**Map menu → Routes** contains **New stops**, **Create route**, saved routes and **Stop order and optimisation**.

- **New stops** returns to today's trip stops and keeps saved routes.
- **Create route** creates a named route with dates and start and end addresses. Daily stops are not copied onto that route. Daily pickup, drop-off and other stops are not assumed to repeat on a regular route.
- Opening a saved route lets the driver add regular stops on that route. **New stops** returns to daily stop entry.
- **Stop order and optimisation** opens the trip screen. A manual order is kept for the current app session until the stops or routing settings change.

Daily stops are stored with the existing Room route library under a day-trip id and are hidden from the Routes list.
Existing routes, stops, vehicles and downloaded packs are retained. Demo mode remains read-only.
