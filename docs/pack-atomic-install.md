# Atomic pack install (ATNA-187)

Flag: **`ff_pack_atomic_install`** (defaults **on**).  
Gherkin: [`features/pack_atomic_install.feature`](../features/pack_atomic_install.feature).

Ideas from the Vela datapack-loading review (project store
`docs/vela-datapack-loading.md` §12) — **no Vela GPL-3.0 code copied**.

## Contract

For every on-disk address, bridge, and toll pack file:

1. Write a sibling **`.tmp`**
2. **Verify** before promote:
   - SQLite search index: magic header `SQLite format 3\0`
   - JSON packs: parse + schema/version checks (`PackFileVerifier`)
   - Tiled G-NAF bodies use `verifyAddressTileJson` (no `generatedAt`);
     whole-state address packs still use `verifyAddressPackJson`
3. **Rename** into place (`AtomicFiles.replace`); move previous aside to `.old` then delete
4. On any failure: delete staged `.tmp`, **keep the previous pack**

## Surfaces

| Pack | Paths |
| --- | --- |
| Address | `filesDir/address_packs/` manifest + addresses + state slices; streamed `.json.gz` downloads; G-NAF SQLite DB header after import |
| Bridge | `filesDir/bridge_packs/manifest.json` + `bridges.json` |
| Toll | `filesDir/toll_road_packs/manifest.json` + `pack.json` |

## Follow-ups (not this change)

- Delta/patch updates for large G-NAF packs
- Auto-update policy with Wi-Fi / metered / backoff (needs startup/lifecycle decisions)
- Splitting a separate “keeper” foreground service from download IO
