# Play Console — high-level requirements (Truckie)

Primary store artifact: **Android App Bundle (`.aab`)**, not APK.

## Build & upload

```bash
export ANDROID_HOME=~/Android/Sdk
./scripts/build-aab.sh
# → app/build/outputs/bundle/release/app-release.aab
```

Local dogfood can still use a debug APK (`./scripts/build-apk.sh`). Play accepts **AAB** for new apps / updates.

## Signing

1. Create an **upload keystore** locally or in CI secrets (never commit `*.jks` / `*.keystore`).
2. Enable **Play App Signing** in Play Console — Google holds the app signing key; you sign uploads with the upload key.
3. Configure `signingConfigs` in Gradle for release (CI injects store passwords). Unsigned `bundleRelease` is fine for scaffold verification only.

## Target / compile SDK

- `compileSdk` is **37.2** (`platforms;android-37.2`) so AndroidX AAR metadata checks pass; raise it when dependencies require a newer platform.
- `minSdk` is **24** (Compose Material3 1.5 / BOM 2026.11 floor); `targetSdk` stays at **35** until you intentionally opt into newer runtime behavior.
- Bump `targetSdk` when Play raises the floor; track in release notes.

## Privacy & declarations

- Complete Data safety form (what is collected, why, sharing).
- Privacy policy URL when the app has network accounts, location, or analytics.
- Permissions must match declared use (location for navigation, etc.).
- In-app disclaimer (`ff_settings_disclaimer`, defaults **on**): Truckie is **not a permit**; physical roadside signs override digital packs; verify with NHVR / road authorities; on-board weight is **guidance only** (not a hard lock). Settings copy: `settings_disclaimer_body`, shown once on the Settings root page. Gherkin: `features/play_hardening_backup_disclaimer.feature`.

## Foreground service types (Android 14+ / Play Console)

Play requires every foreground service to declare `android:foregroundServiceType` and the matching `FOREGROUND_SERVICE_*` permission, plus a Console justification.

| Service | Type | Permission | Why Truckie needs it |
| --- | --- | --- | --- |
| `androidx.work.impl.foreground.SystemForegroundService` (merged in app manifest) | `dataSync` | `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_DATA_SYNC` | Expedited G-NAF / owned address-pack import (`AddressPackImportWorker`) keeps a user-visible progress notification while streaming SQLite packs after cold start. Without the type, targetSdk 34+ throws `MissingForegroundServiceTypeException` (ATNA-166). |

**Play Console text (paste into FGS declaration):**  
Truckie uses a short-lived `dataSync` foreground service via WorkManager so Australian address pack import can finish after the user leaves the app or the process is backgrounded. The service only syncs local map/address datasets into on-device SQLite; it does not track location, play media, or run a persistent navigation foreground session. In-app map location uses the fused provider while the activity is visible — there is no separate location/navigation FGS in this build.

`TruckieCarAppService` is an Android Auto `CarAppService` (nav category for a later milestone); it is **not** declared as a Play foreground-service type today.

Gherkin / tests: `features/lint_inspection_cleanup.feature`, `AddressPackImportWorkerForegroundTest`.

## Backup / data extraction (vehicle PII)

- `android:allowBackup="true"` with **excludes** — not an open cloud dump of the sandbox.
- `android:dataExtractionRules` → `@xml/data_extraction_rules` (API 31+).
- `android:fullBackupContent` → `@xml/backup_rules` (legacy).
- Excluded from cloud backup **and** device transfer: Room DB `truckie_vehicles.db` (rego, dims, routes) and shared prefs `truckie_settings.xml`.
- Policy object: `PlayBackupPolicy` (ATNA-96).

## Android Auto (later)

- Auto shipping is **Phase 2+** / **ATNA-10**, gated by `ff_android_auto` and API 23+.
- Navigation category apps need Cars app quality review (NF-* checks, `NavigationTemplate`, intent handling).
- Budget a dedicated Auto compliance milestone before requesting Auto listing.
- **Next destination (ATNA-83 → Auto):** Truckie is for human drivers. When Auto
  navigation lands, the **upcoming stop / destination address must show clearly**
  on the car screen alongside turn-by-turn (first-class — drivers may know a better
  route). Phone map-home keeps a **compact** optional chip (`ff_next_destination_display`);
  do not treat Auto as optional chrome. See `features/next_destination_display.feature`
  and `NextDestinationDisplayCatalog.androidAutoMustShowClearly`.

## Source-only repo

`*.aab`, `*.apk`, and Gradle `build/` outputs stay **gitignored**. Distribute binaries via Play (or CI artifacts), not git.
