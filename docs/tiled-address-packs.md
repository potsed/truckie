# Tiled G-NAF address packs (ATNA-196)

Whole-state packs on Release `address-pack-v1.0.0` stay published. When
`ff_tiled_address_packs` is on **and** `tile-manifest.json` downloads, cold
start installs only the ~50 km tiles that intersect a **250 km radius**
(500 km diameter) around the driver (Brisbane default if there is no fix).
Missing tiles download later for route corridors (30 km), a nearby map pan,
travel into a new 250 km disk, and verified addresses outside installed tiles.
When `ff_bounded_viewport_address_tiles` is on, zooming out or panning a view
wider than 250 km does not request tiles.
When `ff_cancel_pack_downloads` is on, Cancel stops an in-progress tile download
and leaves finished tiles installed.

One G-NAF search path: tiles upsert into the same `gnaf_address_packs.db`.
Tile import writes `tile_meta` (not `state_meta`). Autocomplete treats imported
tiles as G-NAF coverage so a miss stays Nominatim typeahead only until G-NAF
resolves. No invented addresses. No ABS, electorate, or region names. G-NAF
attribution stays on the catalog and in-app Licenses.
Gherkin: `features/tiled_address_search.feature`.

## Flag

| Flag | Role |
| --- | --- |
| `ff_tiled_address_packs` | Tiled distribution. **Defaults on.** Flag off or catalog miss → existing whole-state packs. |
| `ff_bounded_viewport_address_tiles` | Wide map views (span over 250 km) do not request address tiles. **Defaults on.** Nearby pan, route, travel, and missing-address tiles stay on demand. |
| `ff_cancel_pack_downloads` | One Cancel control stops an in-progress pack download. Finished packs stay installed. **Defaults on.** |

Gherkin: `features/tiled_address_pack_catalog.feature`,
`features/tiled_address_pack_selection.feature`,
`features/tiled_address_pack_import.feature`,
`features/tiled_address_pack_ondemand.feature`,
`features/bounded_viewport_address_tiles.feature`,
`features/cancel_pack_downloads.feature`.

## Grid

- Origin: lat `-44.0`, lon `112.0`
- Cell: `50 km` (`AddressTileGrid` / `tools/gnaf-etl/gnaf_to_tiles.py`)
- Tile id: `g50_<latIndex>_<lonIndex>`

## Publish

Do **not** commit tile binaries.

```bash
python3 tools/gnaf-etl/gnaf_to_tiles.py --self-test

# After downloading address-pack-v1.0.0 state assets:
python3 tools/gnaf-etl/gnaf_to_tiles.py \
  --state-dir /path/to/state-packs \
  --out-dir /path/to/tiles \
  --version 1.0.0
```

GitHub Releases allow 1000 assets, so 1.0.0 tiles are split:

- `address-tiles-v1.0.0`: `tile-manifest.json` + first 999 tiles
- `address-tiles-v1.0.0-2`: next 1000 tiles
- `address-tiles-v1.0.0-3`: remaining tiles

Each catalog row carries its own download URL. Whole-state packs on
`address-pack-v1.0.0` stay published.

Client catalog URL:
`https://github.com/potsed/truckie/releases/download/address-tiles-v1.0.0/tile-manifest.json`

## Client

1. Download catalog (cache under `filesDir/address_packs/tile-manifest.json`)
2. Select first-run tiles
3. Download each `.json.gz` → verify sha256 → inflate. When
   `ff_pack_atomic_install` is on, tiles at or under 2 MiB inflated are checked
   by `PackFileVerifier.verifyAddressTileJson` (version, schemaVersion,
   `addresses` array). Published tile envelopes omit `generatedAt`; that field
   stays required only for whole-state address packs. Then upsert by `tile_id`
4. Ready only when every planned tile has matching `tile_meta.version`
5. Route create / nearby map pan / travel / missing-tile prompt request additional tiles. A wide viewport does not.

Licence: CC-BY 4.0 + G-NAF EULA (no bulk mail sending).

G-NAF source, personal use, and the required G-NAF terms stay on the one Legal
obligations list (`ff_pack_download_terms`, `ff_address_pack_download_notice`).
Address tile downloads do not show their own notice card.
