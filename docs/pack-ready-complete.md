# Pack ready-only-when-complete (ATNA-187)

**Flag:** `ff_pack_ready_complete` (defaults **on**)  
**Gherkin:** `features/pack_ready_complete.feature`

## Rules

1. **Ready / Installed / Done** for address packs requires every *planned* state’s SQLite `state_meta` version to match the target (all AU, or nearest-only subset).
2. **Unreadable on-disk manifest ≠ missing** — corrupt JSON is `PackManifestRead.Unreadable`, never soft-empty “seed bootstrap as nothing to do.”
3. **Small-slice SQLite import failure** → `AddressPackRefreshResult.Failed` (keep previous); do not stamp Installed.
4. **Bridge / toll** — empty or unparseable remote body, or unreadable local manifest on refresh → `Failed`; keep previous pack.

## Tests

Unit tests use **tiny fixtures / fakes only** — no full G-NAF, bridge, toll, or network downloads.
