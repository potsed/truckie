# Vehicle definition fields

Flag: `ff_vehicle_definition_fields` (defaults on). Gherkin: `features/vehicle_definition_fields.feature`.

When the flag is on, the Vehicles edit form collects a vehicle definition and does not ask for **Mass (t)**.

## What the old Mass (t) field did

`Vehicle.massT` was labelled **Mass (t)** and described in code as current or planned operating mass. The driver had to type a positive number to save. The value was stored in Room column `massT`.

Routing, toll class, and payload checks do not read `massT`. On-board weight checks use the vehicle baseline plus cargo (`OnBoardMass`). The home vehicle pill uses GVM. Toll class uses GVM. Cargo items still have their own mass field on stops; that field is unchanged.

The column stays so vehicles saved before this change still load. Editing an existing vehicle keeps its stored `massT`. A new vehicle stores ready-to-work weight in that column so the existing non-null column stays valid. The driver does not type it.

## Required to save

rego, make, model, year, unladen height, width, length, kerb weight, GVM, axle count.

Units: metres and tonnes to 3 decimal places.

- Year: 1970 to current year + 1
- Unladen height: greater than 1.000 m
- Width: 1.200 to 3.500 m, excluding mirrors
- Length: 3.000 to 53.500 m
- Kerb weight: unladen vehicle with full fuel and all fluids, greater than 0.500 t
- GVM: greater than kerb weight
- Axles: 2 to 12

GVM and GCM stay the official Australian terms.

## Generic vehicle information

Flag: `ff_generic_vehicle_information` (defaults on). Gherkin: `features/generic_vehicle_information.feature`.

Every manufacturer uses the same vehicle fields. **Make** accepts a listed or custom manufacturer. **Model** is free text and includes any variant, series, or model-year code, for example `Transit Custom MY24` or `HiAce Commuter`. There is no separate MY code field.

When the flag is on, manufacturer fluid lookup recognizes variant names anywhere after the base model and recognizes a model-year code before the base model. When it is off, fluid lookup uses the previous matching rules. The migrated Model remains the single stored value in either case.

## Optional

preset, VIN (17 letters or numbers), body type, tare (optional registration reference), sundries allowance, roof accessory offset (default 0), wheelbase, rear overhang, GCM (must be at least GVM when entered), braked towing, max towball, max single axle load, network scheme (default GENERAL_ACCESS), hazmat (default no), hardware unit id.

The collapsed advanced section holds optional capacities in litres, and optional specifications, for fuel, AdBlue, window washer, brake fluid, hydraulic fluid, power steering fluid, engine oil, coolant, and transmission oil.

Sundries allowance covers the driver, water, tie-downs, tools, and personal items. When left blank, the default is:

- GCM greater than 32 t: 0.460 t
- otherwise GVM greater than 16 t: 0.310 t
- otherwise GVM greater than 4.5 t: 0.230 t
- otherwise: 0.160 t

GCM is passed into that default when the driver entered it. Kerb weight already includes full fuel and fluids, so no fuel volume is added.

Nickname, vehicle type, and the electronic toll tag serial stay on the form so the vehicle list and toll rates keep working.

## Calculated, never typed

- Total unladen height = unladen height + roof accessory offset
- Ready-to-work weight = kerb weight + sundries allowance
- Max legal cargo = GVM − ready-to-work weight. A negative value is shown. It is not clamped to 0. The form warns when ready-to-work weight is above GVM
- Heavy vehicle = GVM greater than 4.500 t
- Estimated max axle weight = saved single-axle load, otherwise GVM / axle count
- Max legal rear overhang = min(wheelbase × 0.60, 3.700 m) when wheelbase is set
- Required licence class: C at or below 4.5 t GVM, LR above 4.5 t and at or below 8.0 t, MR above 8.0 t with 2 axles, HC when GCM is above 32 t, otherwise HR

Live trip values: effective height, width, length, and `effectiveMassT`, plus remaining cargo. `effectiveMassT` = ready-to-work weight + onboard cargo + trailer. Truckie has no trailer profile yet, so trailer weight is 0 until a trailer is stored. For PANEL_VAN and PANTECH, cargo height stays inside total unladen height.

## Legal weight baseline

The legal baseline is one figure: kerb weight plus sundries. Kerb weight already includes full fuel and full liquids. Fluid capacities are reference fields and are not added again. The form does not ask for a weight at each stop. A negative max legal cargo is shown when ready-to-work weight is above GVM.

Existing cargo on trip stops is still added by the trip weight check that already existed. That check uses the ready-to-work baseline. A vehicle saved before kerb weight keeps using the stored tare until kerb weight is saved.

## Manufacturer fluid lookup

Flag: `ff_manufacturer_fluid_data` (defaults on, requires `ff_vehicle_definition_fields`). Gherkin: `features/manufacturer_fluid_data.feature`.

Truckie fills empty fluid fields offline from `app/src/main/assets/manufacturer_fluids.json` when the make and model match. If a year is entered, it must also match. The advanced fluid section shows the manufacturer source and a link to it. When variants differ, only shared values are filled; the driver can choose a variant in that section. For the Hino entries, an entered wheelbase also narrows the choice.

| Vehicle | Years | Manufacturer source |
| --- | --- | --- |
| Ford Transit Custom | 2024–2025, built from 14 October 2024 | [Ford owner's manual](https://www.fordservicecontent.com/Ford_Content/Catalog/owner_information/CG3965en-202402-20240716134705.pdf), pages 512–520 |
| Hino FM 2632 and FM 2635 | 2017 | [Hino Australia specifications](https://www.hino.com.au/uploads/pdf/new-500/hsmy17fm2632fm2635-0217-web.pdf), page 2 |
| Isuzu NPR 45/55-155 | 2022 | [Isuzu Australia specifications](https://www.isuzu.com.au/media/Isuzu_Files/Spec_Sheets/Current_spec_sheets/NPR%2045_55-155.pdf), page 2 |
| Toyota HiAce | 2026, produced from September 2026 | [Toyota Australia specifications](https://www.toyota.com.au/-/media/toyota/main-site/vehicle-hubs/hiace/files/20261208-hiace_spec_table_gto010458_fa.pdf?rev=02323cf2a0a04693af04ecfdc3682327), page 2 |

All fluid fields remain editable. Saved values and fields the driver edits or clears during editing are preserved. When a saved vehicle is opened, its empty fluid fields are filled from matching manufacturer data. Changing the vehicle or variant replaces only automatically filled values.

Unknown vehicles and unpublished capacities stay empty. The dataset covers only the listed Australian vehicles and must be updated with verified manufacturer documents. Add only individual figures and source links; do not bundle manufacturer manuals. Fluid values are reference data and do not change kerb weight, ready-to-work weight, or routing.

Turning `ff_manufacturer_fluid_data` off keeps manual entry and preserves saved fluid values.

The fluid dataset uses the same format and lookup rules for every manufacturer. Manufacturer-specific fluid specifications remain as published in the corresponding source document.

## Compatibility

Room version 7 combines each previously saved `myCode` into `model`, separated by a space. If the model already contains that code as a complete value, ignoring case, the model stays as saved. Overlapping text at the end of the model and the beginning of the code is kept once. Empty codes leave the model unchanged. The migration then removes the separate `myCode` column and copies all other vehicle data. It runs regardless of feature flags so the database schema remains consistent.

Room version 6 adds nullable definition columns. Migration copies no vehicle values away. Existing `massT`, tare, GVM, GCM, and height stay. Kerb weight is not invented for an existing vehicle: the old tare stays in `tareT`, kerb stays empty, and routing keeps using that tare plus cargo until the driver saves a kerb weight. Editing that vehicle asks for kerb weight. Downloaded packs are separate files and are not part of this migration.

The stored `tareT` column stays required. When a new vehicle leaves optional tare blank, that column stores the kerb weight only so the old non-null column remains valid. The form shows tare only when the driver entered it, or when an older vehicle still has its original tare and no kerb weight.

Flag off restores the previous form, including the Mass (t) input.

A vehicle saved with values outside the new ranges still loads and still routes. Saving that vehicle again on the definition form applies the new ranges.
