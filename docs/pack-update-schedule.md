# Pack update schedule (ATNA-187)

**Flag:** `ff_pack_update_schedule` (defaults **on**)  
**Gherkin:** `features/pack_update_schedule.feature`

One global WorkManager periodic job checks **bridge**, **toll**, and **address** packs:

| Setting | Default | Notes |
| --- | --- | --- |
| Frequency | **Monthly** | Daily / Weekly / Monthly only — **no Off** |
| Unmetered only | **On** | Maps to `NetworkType.UNMETERED` vs `CONNECTED` |
| Battery not low | Always | WorkManager constraint (not user-toggle) |

## Behaviour

- Unique work name: `pack-update-check` (`PackUpdateScheduler`)
- Enqueued from `MainActivity.onResume` via `PackUpdateScheduleGate` — **never** `Application.onCreate`
- Bridge/toll no longer start raw `Thread` refresh from `TruckieApp.onCreate`
- Checker uses existing download/install paths (atomic / verify / free-space)
- Cancel (`ff_cancel_pack_downloads`) stops remaining bridge/toll/address update downloads; finished packs stay installed
- Settings shows frequency, unmetered toggle, last checked, and next-check estimate (Australia/Brisbane display)

Unit tests use tiny fixtures only — no full packs or live downloads.
