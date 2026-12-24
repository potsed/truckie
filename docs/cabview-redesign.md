# CabView redesign (`ff_cabview_redesign`)

Stitch design system **CabView** (navy `#0F1E36` / amber `#F59E0B`) for Truckie
owner-operator cab-mount UI. Unique to Truckie — **not** a Spoke clone.

## Flag

| Key | Default |
| --- | --- |
| `ff_cabview_redesign` | **off** in production until approved; **on in debug** via `seedIfAbsent` |

Catalog: `CabViewCatalog`. Gherkin: `features/cabview_redesign.feature`.

When the flag is **off**, the previous Material Truckie look is restored.

## Phase 1 (this milestone)

- Light + dark Material3 schemes from CabView tokens
- Bundled **Plus Jakarta Sans** (headlines) + **Inter** (body/labels) — OFL-1.1
  (`res/font/*`, licences in `assets/licenses/OFL-*.txt` + Licenses inventory)
- Shared components: primary/secondary buttons, floating map controls, Vehicle
  profile pill, legal bridge notice card
- Dark Appearance: filled primary labels use on-primary-container (white) on
  navy containers; outlined secondary labels use on-surface (white). Amber
  CTAs keep navy labels. Light Appearance is unchanged.
- Map home: circular menu, Recenter, orientation lock, peek sheet, Vehicle pill
- Navigate: navy course chevron, “Next: {address}” chip, dismissible legal card
- Settings: Navigation app / Tolls / Appearance / Demo / Licenses — commentary
  removed; short legal line at bottom. Allow some lists pack tolls (name, vehicle
  price, extra km around the toll) on matching CabView row height; no extra commentary
- Appearance: System / Light / Dark (`ThemeAppearanceStore`)

## Legal notice

Required (Daniel override vs Stitch “no disclaimers”):

> Low bridge and restriction data comes from several sources and may be
> incomplete or inaccurate. Always watch for low bridges and signs.

Shown once before driving starts with **I understand**; persisted in
`SharedLegalBridgeNoticeStore`. Settings keeps a short muted line.

## Rules

1. Say **Vehicle**, never **Truck** (except product name Truckie).
2. No stub/status/explanatory commentary when CabView is on.
3. Polish only — do not change routing, Valhalla, G-NAF, Optimise, Maps handoff,
   Demo isolation, or data behaviour.
4. Keep every existing feature reachable.

## Phase 2

- Create route sheet: CabView headline
- Active route: amber Navigate CTA; short Pickup / Drop-off chips; no verified-hint commentary
- Trip / Optimise: checkboxes + amber Optimize; no lead-in / order-summary commentary
- Blocked route: CabView title + primary/secondary CTAs
- List Home fallback: brand title; no Auto status line
- Empty stop copy shortened

## Phase 3

- Vehicles list: Active badge, Add Vehicle, short empty state; no tap-row hint
- Vehicle edit: Identity / Dimensions / Mass ratings / Toll tag sections; no
  e-TAG help commentary
- Driver placeholder: Checks + Notes entry points (overflow only); empty-state
  “No licence on file” (no future-tense commentary)
- Licenses: inventory without intro paragraph
- DEMO MODE pill: restrained amber (secondaryContainer)
- Map-first chrome: no bottom tab bar when CabView is on; overflow adds Driver;
  Up navigation from Trip / Vehicles / Settings / Driver back to the map
- Stop view/edit short Pickup / Drop-off; Trip Up/Down/Delete (no emoji);
  create-route “Route name” without “(optional)”
- `CabViewCopyAudit` scans CabView-visible `R.string` resources + forbidden
  legacy snippets kept for flag-off rollback

## Finish leftovers (Complete with flag on)

- List-home brand-first layout (`CabViewListHome`) when map-home is off
- Trip clearance strip hidden under CabView
- Add-stop cargo form collapsed by default (expand toggle)
- XML `cabview_*` colors + `Theme.Truckie.CabView` when flag on (legacy
  `truckie_*` / `Theme.Truckie` kept for flag-off)
- Roborazzi light/dark snapshot suite for redesigned surfaces
  (`app/src/test/snapshots/cabview/`)
  - Record: `./gradlew :app:recordRoborazziDebug`
  - Verify: `./gradlew :app:verifyRoborazziDebug`

## Rollback

See `docs/rollback-cabview-phase1.md` (Phase 1). Phases 2–3 roll back with the
same flag or a revert of the corresponding PR after merge. Flag-off legacy
strings, themes, and bottom-bar paths are intentionally retained.
