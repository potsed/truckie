# Rollback: CabView Phase 1

Tag (after merge): `rollback/cabview-phase1-v1` — create on the merge commit of
the CabView Phase 1 PR (theme + Map home + Navigate legal notice + Settings).

## How to restore the previous UI without a code revert

1. Disable the flag: `ff_cabview_redesign` → **off** (persisted via FeatureFlagStore).
2. Cold-start the app. The previous Material Truckie look returns.

## How to roll back the branch

1. Do **not** force-push `main`.
2. Prefer revert PR of the CabView Phase 1 merge, or check out the tag parent and
   open a revert PR.
3. Pre-release / tag: `rollback/cabview-phase1-v1` (SHA filled after merge).

## Scope of Phase 1

Theme tokens, fonts, shared components, Map home chrome, Navigate legal notice,
Settings restyle. No intentional routing / pack / Demo behaviour changes.
