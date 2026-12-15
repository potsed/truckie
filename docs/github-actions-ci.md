# GitHub Actions CI

Minimal hosted CI for Truckie. Workflow file: [`.github/workflows/android-ci.yml`](../.github/workflows/android-ci.yml).

## Triggers

| Event | Branches / scope |
| --- | --- |
| `pull_request` | all PRs |
| `push` | `main` only |

Concurrency cancels an in-progress run for the same PR or ref when a newer one starts.

## What runs

Single job on `ubuntu-latest` (no emulator / KVM / instrumented tests):

1. **JDK 21** (Temurin) — matches `jvmToolchain(21)` and `gradle/gradle-daemon-jvm.properties`. App `compileOptions` stay on **Java 17** bytecode (`sourceCompatibility` / `targetCompatibility`).
2. **Gradle** via `gradle/actions/setup-gradle` (Gradle User Home caching enabled by default).
3. **Android SDK** via `android-actions/setup-android`, then `sdkmanager` installs `platforms;android-37.2` and `build-tools;36.0.0` (same pins as README / CONTRIBUTING).
4. Gradle tasks (in order):
   - `./gradlew :app:assembleDebug`
   - `./gradlew :app:testDebugUnitTest`
   - `./gradlew :app:lintDebug`

On **job failure**, test HTML/XML and lint reports under `app/build/reports/` (and related paths) upload as a workflow artifact (`android-ci-reports-<run_id>`, 14-day retention).

## What does not run

- Emulator / `:app:connectedDebugAndroidTest` / Macrobenchmark / Baseline Profile generation — hosted runners lack easy KVM; leave device jobs for a machine with nested virt or a physical device.
- Signed release / Play AAB — no keystore secrets required for this workflow.
- Optional Valhalla overrides — empty BuildConfig uses the FOSSGIS public interim (see `docs/valhalla-live.md`).

## Feature flags / Gherkin

CI is **infrastructure**, not a product surface. No `:core-flags` key and no `features/*.feature` file for this workflow. Product features remain flag-gated with one Gherkin file each under `features/` (see `docs/feature-flags.md` and CONTRIBUTING).

## Action pins

Actions are pinned to full commit SHAs (with version comments) so tags cannot drift unnoticed:

| Action | Pin |
| --- | --- |
| `actions/checkout` | `v7.0.1` |
| `actions/setup-java` | `v6.3.0` |
| `gradle/actions/setup-gradle` | `v4.4.2` |
| `android-actions/setup-android` | `v4.0.4` |
| `actions/upload-artifact` | `v4.6.2` |

## Local parity

```bash
export ANDROID_HOME=~/Android/Sdk   # or your SDK path
echo "sdk.dir=$ANDROID_HOME" > local.properties   # gitignored
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

Requires JDK 17+ (21 recommended; daemon toolchain is 21) and the platform/build-tools packages above.

## Lint gate note

`:app:lintDebug` fails the job when Lint reports errors (no baseline in the app module today). Fix or baseline Lint separately if the CI job is red on Lint while unit tests are green — see `features/lint_inspection_cleanup.feature` for related Studio/Play hygiene work (ATNA-168).
