# Daily start and end from Settings

Feature flag: `ff_daily_start_end` (defaults **on** in production and debug).
Requires `ff_stop_first_pullup`. Turning this flag off restores daily stops without start or end.

Gherkin: [`features/daily_start_end.feature`](../features/daily_start_end.feature).

## Settings

Default start and end are a Settings choice. The trip pull-up does not show Start, End, or Round trip.

Settings → Trip Settings → Default start and end offers **Same start and end**. When that is on, one verified G-NAF place is both the start and the end. When it is off, start and end can be different verified places.

If no default is set, today's trip is only the pickup, drop-off, and other stops the driver adds.

If a default is set, that place is added to today's trip automatically as start and end stops. Addresses must be verified G-NAF suggestions that match the typed query. Suggestions hide after a place is selected.

## Trip stops

Start and end are stops on the day's trip, with pickup, drop-off and other. They are not a named route.

Pickup, drop-off and other stops can be added at any time. Adding them does not change the default start or end. After all stops are made, that is the end of the trip: start first, then those stops, then end. The other choice is labelled Other. Choosing Other lists Refuel, Break, and Vehicle Maintenance. Break covers a meal, toilets, and similar stops. Vehicle Maintenance covers wash, service, and repair. The saved stop shows the chosen option.

The day trip keeps start first and end last. Routing uses those stops. Named-route start and end fields stay empty. Adding these stops does not create a route.

Demo mode stays isolated. Default places are not applied to demo data.

## Saved routes

**Create route** still creates a named route with its own start and end. Daily trip stops are not copied onto that route. Existing routes, stops, vehicles and downloaded packs are retained.

Settings layout: [`docs/settings-layout.md`](./settings-layout.md).
