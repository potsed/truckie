# Rollback: CabView Phase 3

Use this if Vehicles / Driver / Licenses / Demo pill / map-first chrome from
the CabView Phase 3 PR need to be backed out without force-pushing `main`.

## Prefer flag off

1. Set `ff_cabview_redesign` to **false** (Settings dogfood or DataStore).
2. Restart the app. Previous Material Truckie look returns for all surfaces.

## Prefer revert PR

1. Revert the CabView Phase 3 merge commit on `main`.
2. Keep Phase 1 / Phase 2 merges if those surfaces should remain.

## Do not

- Force-push `main`
- Delete the feature flag key from `FlagKeys` while older builds may still write it
