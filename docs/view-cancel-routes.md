# View and cancel routes

Feature flag: `ff_view_cancel_routes` (defaults **on** in production and debug).

Gherkin: [`features/view_cancel_routes.feature`](../features/view_cancel_routes.feature).

## What ships

| Surface | Behaviour |
| --- | --- |
| **App menu → Routes** | Overflow entry ordered with product areas: Vehicles → Routes → Trip (Navigation) → Driver → Settings. Same dropdown item styling as siblings. Hidden when the flag is off. |
| **Routes list** | Saved / planned routes: name, date, start → end, stops count, vehicle (rego · nickname when known). |
| **Open** | Tap a row → that route becomes active → map home. |
| **Cancel / Delete** | Confirm dialog. Active routes use **Cancel** (clears active and removes from the list). Non-active use **Delete** (removes; active unchanged). Demo mode blocks cancel/delete. |

With `ff_stop_first_pullup` on, this screen also offers **New stops**, **Create route** and **Stop order and optimisation**. Daily stops are not listed as routes. **Create route** does not copy those daily stops. See [stop-first-pullup.md](./stop-first-pullup.md).

## Persistence

Room keeps the **saved-routes library** (not only the active pointer). Creating a new route no longer wipes prior routes. Schema **v5** adds nullable `vehicleRego` on `routes` (Migration 4→5). Active tour meta still points at the current active id.

## Related

Map-first home: [map-first-home.md](./map-first-home.md). Nav chrome: [nav-chrome.md](./nav-chrome.md). Feature flags: [feature-flags.md](./feature-flags.md).
