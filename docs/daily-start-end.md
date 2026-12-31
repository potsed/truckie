# Daily start, end and round trip

Feature flag: `ff_daily_start_end` (defaults **on** in production and debug).
Requires `ff_stop_first_pullup`. Turning this flag off restores daily stops without start, end or round trip.

Gherkin: [`features/daily_start_end.feature`](../features/daily_start_end.feature).

## Trip stops

Start and end are stops on the day's trip, with pickup, drop-off and fuel. They are not a named route.

The driver chooses **Start** or **End** and selects a verified G-NAF place, such as a depot or an address. Start is not filled from the current location. Selecting the address adds that stop to today's trip, clears the search and hides its suggestions.

**Round trip** copies the start stop to the end stop. The driver can turn round trip off and choose a different end.

Pickup, drop-off and fuel stops can be added at any time. Start and end stay the same unless the driver changes them. After all stops are made, that is the end of the trip: start first, then those stops, then end.

The day trip keeps start first and end last. Routing uses those stops. Named-route start and end fields stay empty. Adding these stops does not create a route.

## Saved routes

**Create route** still creates a named route with its own start and end. Daily trip stops are not copied onto that route. Existing routes, stops, vehicles and downloaded packs are retained.
