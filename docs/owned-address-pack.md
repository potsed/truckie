# Owned G-NAF address pack (ATNA-109 / ATNA-111 / ATNA-115)

Truckie’s stop-geocode **source of truth** is a versioned **G-NAF-only** JSON pack.
Nominatim is typeahead UI at most until a pack hit resolves — never Navigate SoT
when the owned pack covers the address.

| Flag | Role |
| --- | --- |
| `ff_owned_address_pack` | Owned pack SoT + local-first download/refresh (**defaults on**) |
| `ff_gnaf_address_geocode` | Interim #69 QLD sample path (superseded when owned pack is on) |
| `ff_address_autocomplete` | Verified suggestions required for stops |

Plan: [`docs/au-address-datasource.md`](au-address-datasource.md).
Gherkin: [`features/owned_au_address_pack.feature`](../features/owned_au_address_pack.feature).

## Scope (ATNA-115 national)

| Pack | Contents | Size strategy |
| --- | --- | --- |
| **Bootstrap (APK)** | AU **national dogfood sample** (`0.2.0-national-sample`) — Kallangur/4503 QLD cluster (incl. `GAQLD163067541`) plus a few real G-NAF premises per ACT/NSW/NT/SA/TAS/VIC/WA | Tiny (~116 premises) |
| **Remote state slices** | Full G-NAF per state via ETL → GitHub Release | Download + merge into AU cache; **not** APK-bundled |
| **Optional whole-AU** | Combined AU Release asset | Never full dump in APK / git |

QLD-first was **dogfood rollout only** (Daniel in Queensland) — product scope is Australia-wide.

## Pack schema

Envelope:

```json
{
  "manifest": {
    "region": "AU",
    "version": "0.2.0-national-sample",
    "generatedAt": "2026-12-04",
    "schemaVersion": 1,
    "recordCount": 116,
    "source": {
      "name": "Geoscape G-NAF",
      "url": "https://data.gov.au/data/dataset/19432f89-dc3a-4ef3-b943-5326ef1dbecc",
      "licence": "CC-BY 4.0 (G-NAF EULA — no bulk mail sending)",
      "retrievedAt": "2026-12-04"
    }
  },
  "addresses": []
}
```

State-slice packs use `manifest.region` = `NSW` (etc.). Refresh merges that state’s
rows into the on-device AU cache ([`AddressPackMerge`](../app/src/main/kotlin/com/truckie1/app/trips/AddressPackMerge.kt)) —
same G-NAF dataset only; **no** OpenAddresses/OSM/cadastral blends at query time.

Row: `id` = G-NAF `ADDRESS_DETAIL_PID`, `lat`/`lon`, `formatted`, `number`, `street`,
`locality`, `state`, `postcode`, `precision` (`unit`|`house`|`building`),
`source{name,url,retrievedAt}`, optional `unit` / `gnafPid`. Prefer null over inventing.

Bootstrap asset: `app/src/main/assets/addresses/au_sample_addresses.json`.
OpenAddresses-style G-NAF redistribution used to seed the sample:
`app/src/main/assets/gnaf/au_national_sample_addresses.json` (and QLD Elsie cluster
in `gnaf/qld_sample_addresses.json`).

## Run the ETL

```bash
# Self-test (CI / local) — QLD fixture + national state-slice fixture
python3 tools/gnaf-etl/gnaf_to_owned_pack.py --self-test

# Kallangur dogfood from OpenAddresses-style G-NAF JSON (still G-NAF PIDs)
python3 tools/gnaf-etl/gnaf_to_owned_pack.py \
  --input app/src/main/assets/gnaf/qld_sample_addresses.json \
  --state QLD --locality Kallangur \
  --version 0.1.0-kallangur-sample \
  --out /tmp/qld-kallangur.json

# National bootstrap sample (AU region, multi-state)
python3 tools/gnaf-etl/gnaf_to_owned_pack.py \
  --input app/src/main/assets/gnaf/au_national_sample_addresses.json \
  --version 0.2.0-national-sample \
  --out app/src/main/assets/addresses/au_sample_addresses.json

# One pack per AU state (Release assets)
python3 tools/gnaf-etl/gnaf_to_owned_pack.py \
  --gnaf-dir /path/to/G-NAF/G-NAF\ Core/ \
  --all-states \
  --version 0.2.0 \
  --out-dir tools/gnaf-etl/out/states
```

**Hard rule:** G-NAF only — do not merge OpenAddresses / OSM / cadastral as second datasets.
OpenAddresses-style JSON is accepted only as a **G-NAF redistribution** (same `ADDRESS_DETAIL_PID`).

### Size / CI

| Concern | Mitigation |
| --- | --- |
| Full state ≈ millions of rows | Stream PSV; write Release JSON; do not commit full packs to git |
| CI / APK size | Tests use national bootstrap fixture + ETL `--self-test` |
| Refresh | `CachedAddressPackRepository.refresh` only when remote newer; state slices merge |

## Publish / download path (bridges pattern)

1. Run ETL `--all-states` → `{state}-gnaf-<semver>.json` for ACT…WA
2. Create GitHub Release tag `address-pack-v<semver>` on [potsed/truckie](https://github.com/potsed/truckie)
3. Attach each `{state}-gnaf-<semver>.json` (optional: `au-gnaf-<semver>.json`)
4. Client catalog: `OwnedAddressPack.statePackSpecs()` URLs match those assets

Client:

- `loadActive` — on-device only (bundled → `filesDir/address_packs/`)
- `refresh(remoteManifest)` — HTTPS when `ff_owned_address_pack` on; AU replace or state-slice merge
- Autocomplete: `OwnedAddressAutocomplete` — pack hits are SoT; Nominatim typeahead on miss
- One search path: `AddressPackIndex` over the merged AU address list

## Dogfood

1. Debug or release build (`ff_owned_address_pack` defaults **on**)
2. Add stop → type `U21 1-31 Elsie Street Kallangur`
3. Expect verified suggestion `GAQLD163067541` at approx `-27.25532783, 152.99620218`
4. Outside QLD — bootstrap samples (expect G-NAF `GA*` placeId + premise coords):

   | State | Type | placeId |
   | --- | --- | --- |
   | ACT | `19 Westall Place Dunlop` | `GAACT714848679` |
   | NSW | `U220 1 Caroline Street Westmead` | `GANSW720423612` |
   | NT | `U13 16 Marina Boulevard Larrakeyah` | `GANT_702938987` |
   | SA | `3 Oak Avenue Tonsley` | `GASA_719399082` |
   | TAS | `82 Best Street Devonport` | `GATAS702203946` |
   | VIC | `2 Morecroft Rise Eagle Point` | `GAVIC720983630` |
   | WA | `LOT 112 Homestead Loop Jurien Bay` | `GAWA_162789977` |

5. After publishing Release state packs, cold start refreshes/merges newer slices when URLs resolve

## Licence

Geoscape G-NAF / G-NAF Core: **CC-BY 4.0** + G-NAF EULA (**no bulk mail sending**).
Fine for navigation geocoding. See [`docs/licenses.md`](licenses.md).
