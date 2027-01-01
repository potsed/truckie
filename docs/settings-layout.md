# Settings layout

Gherkin: [`features/settings_layout.feature`](../features/settings_layout.feature).

Settings groups related choices and uses the same row height, spacing, and alignment. Phone and the other Settings view show the same controls, including clearance buffer, toll allow and avoid, Allow some toll selection, address packs, and pack update checks.

Helper notes and status text are omitted, including the offline maps stub, toll note, navigation note, demo note, license note, pack-update note, and route geometry status.

Required legal disclaimers stay short and appear once. With `ff_settings_disclaimer` on, Settings shows the safety disclaimer. With `ff_cabview_redesign` on, Settings shows the short low-bridge legal line and hides the long disclaimer body.

Default start and end live in Settings and use the same layout. Default place suggestions are verified G-NAF addresses that match the typed query. See [`daily-start-end.md`](./daily-start-end.md).
