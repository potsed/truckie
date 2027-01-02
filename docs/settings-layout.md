# Settings layout

**Flag:** `ff_settings_pages` defaults **on** in production and debug. Off shows the same controls on one page.

Gherkin: [`features/settings_pages.feature`](../features/settings_pages.feature), [`features/settings_layout.feature`](../features/settings_layout.feature).

## Pages

```text
Settings  (required disclaimer, once)
├─ Trip Settings
│  ├─ Default start and end
│  ├─ Clearance buffer          (read-only)
│  ├─ Toll roads
│  │  └─ Allowed toll roads     (only when Allow some is selected)
│  └─ Navigation handoff app
├─ Packs
│  ├─ Address packs             (import progress, or state packs when tiled packs are off)
│  └─ Pack update checks
├─ Advanced                     (Appearance, Demo mode, App version)
└─ Legal
   ├─ Licenses
   └─ Legal obligations
```

Each control keeps its existing flag and saved value. A row is hidden when its flag is off, and a page with no rows is hidden too. Choices save immediately. A navigation row shows the current value under its label. Last checked and Next check appear only after the first pack check.

Sub-pages use the NavHost route `settings_page/{page}`. The back arrow and system back return one page.

## Disclaimer

The disclaimer appears once, on the Settings root page. With `ff_cabview_redesign` on, it is the short low-bridge line. With CabView off and `ff_settings_disclaimer` on, it is the full safety disclaimer required for Play (see [`play-console.md`](./play-console.md)).

Helper notes and status text are omitted, including the offline maps stub, toll note, navigation note, demo note, license note, pack-update note, and route geometry status.

## Shared controls

All files are in `app/src/main/kotlin/com/truckie1/app/ui/`.

| File | Contents |
| --- | --- |
| `SettingsStyle.kt` | Measurements, colours and type |
| `SettingsLayout.kt` | `SettingsTopBar`, `SettingsPageBody`, `SettingsSection`, `SettingsGroup`, `SettingsBlock`, `SettingsNote` |
| `SettingsRows.kt` | `SettingsRow` and the value, navigation, radio, choice, switch and checkbox rows |
| `SettingsControls.kt` | `SettingsButton`, `SettingsActionRow`, `SettingsProgress`, `SettingsDocument` |
| `SettingsPages.kt` | `SettingsPage`, `SettingsItem`, the flag and NavHost registration |
| `SettingsTree.kt`, `SettingsTollItems.kt`, `SettingsAppItems.kt` | The page map and its entries |
| `SettingsTreeRenderer.kt` | Draws one page, or the whole tree when the flag is off |

Use a radio for one choice, a switch for on/off and a checkbox for several items in a list. Rows are at least 64 dp with the control on the right, and the whole row is tappable.

## Adding a setting

1. Write a function that returns a `SettingsItem`, or `null` when its flag is off.
   - `SettingsItem.Row { SettingsSwitchRow(...) }` joins the rows beside it in one card.
   - `SettingsItem.Block { ... }` draws its own cards, for example a `SettingsChoiceGroup`.
2. Add the call to the right group list in `SettingsScreen`.

To add a page, add an entry to `SettingsPage` and wrap its items in `settingsPage(page, items, summary = currentValue)`. Give the entry an icon to make it a new root group, and add that group to `SettingsTree`. Navigation, the title and back behaviour need no further wiring.

## Tests and screenshots

```bash
./gradlew :app:testDebugUnitTest --tests '*SettingsPages*'
SETTINGS_PAGES_SCREENSHOTS=/tmp/settings ./gradlew :app:testDebugUnitTest \
  -Proborazzi.test.record=true --tests '*SettingsPagesScreenshotTest'
```

Default place suggestions are verified G-NAF addresses that match the typed query. See [`daily-start-end.md`](./daily-start-end.md).
