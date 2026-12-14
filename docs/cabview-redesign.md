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
- Map home: circular menu, Recenter, orientation lock, peek sheet, Vehicle pill
- Navigate: navy course chevron, “Next: {address}” chip, dismissible legal card
- Settings: Navigation app / Tolls / Appearance / Demo / Licenses — commentary
  removed; short legal line at bottom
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

## Later phase

3. Vehicles / Vehicle edit / Driver placeholder / Licenses polish / Demo pill /
   dialogs / empty states / bottom-nav decisions

## Rollback

See `docs/rollback-cabview-phase1.md` (Phase 1). Phase 2 rolls back with the same
flag or a revert of the Phase 2 PR after merge.
