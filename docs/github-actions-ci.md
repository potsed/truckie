# GitHub Actions CI

Hosted CI for Truckie. Workflows:

| Workflow | File |
| --- | --- |
| Android CI (assemble, unit tests, Lint, detekt, Spotless) | [`.github/workflows/android-ci.yml`](../.github/workflows/android-ci.yml) |
| OSV-Scanner | [`.github/workflows/osv-scanner.yml`](../.github/workflows/osv-scanner.yml) |
| CodeQL | [`.github/workflows/codeql.yml`](../.github/workflows/codeql.yml) |

Static analysis details and local commands: [`docs/static-analysis.md`](static-analysis.md).

## Triggers

| Event | Branches / scope |
| --- | --- |
| `pull_request` | all PRs (all three workflows) |
| `push` | `main` |
| `schedule` | OSV (weekly), CodeQL (weekly) |
| `workflow_dispatch` | OSV, CodeQL |

Concurrency cancels an in-progress run for the same PR or ref when a newer one starts.

## Android CI job

Single job on `ubuntu-latest` (no emulator / KVM / instrumented tests):

1. **Checkout** with `fetch-depth: 0` (Spotless `ratchetFrom('origin/main')`).
2. **JDK 21** (Temurin) — matches `jvmToolchain(21)` and `gradle/gradle-daemon-jvm.properties`. App `compileOptions` stay on **Java 17** bytecode.
3. **Gradle** via `gradle/actions/setup-gradle` (dependency + build caches). Same-repo PRs may **write** the cache; fork PRs stay read-only.
4. **Android SDK** via `android-actions/setup-android`, then `sdkmanager` installs `platforms;android-37.2` and `build-tools;36.0.0`.
5. Gradle / analysis steps (in order):
   - `./gradlew :app:assembleDebug`
   - Kotlin compile (warnings captured into the job summary; not a hard fail)
   - `./gradlew :app:testDebugUnitTest`
   - `./gradlew spotlessCheck`
   - `./gradlew detekt`
   - `./gradlew :app:lintDebug` (all modules via `checkDependencies` + `app/lint-baseline.xml`)

On **job failure**, test HTML/XML, lint, and detekt reports upload as a workflow artifact (`android-ci-reports-<run_id>`, 14-day retention).

## Maven Central rate limits (HTTP 429)

Hosted runners share egress IPs. Maven Central (`repo.maven.apache.org`) can answer **429 Too Many Requests** during dependency resolution (verified once on PR #137 / Guava `33.7.2-android`, job `152223657436`). A scan of recent Android CI failures found that event **rare** (most reds were unit tests / Spotless / Lint), so Truckie uses **cheap hardening** only — no Maven Central mirror:

| Layer | Where | Role |
| --- | --- | --- |
| `gradle/actions/setup-gradle` cache | `android-ci.yml` | Already present; same-repo PRs may **write** so lockfile bumps refresh the dependency cache |
| Content filter on `google()` | `settings.gradle.kts` | Android/Google groups only — avoids probing Google for Central-only coords (e.g. Guava) |
| Repository HTTP retries | `gradle.properties` | `max.tentatives=6`, `initial.backoff=2000` (+ longer HTTP timeouts) |

Contract tests: `app/src/test/kotlin/com/truckie1/app/ci/MavenCentralCiResilienceTest.kt`.

## What does not run on hosted CI

- Emulator / `:app:connectedDebugAndroidTest` / Macrobenchmark / Baseline Profile generation — hosted runners lack easy KVM.
- Signed release / Play AAB — no keystore secrets required for these workflows.
- Optional Valhalla overrides — empty BuildConfig uses the FOSSGIS public interim (see `docs/valhalla-live.md`).

## Feature flags / Gherkin

CI is **infrastructure**, not a product surface. No `:core-flags` key and no `features/*.feature` file for these workflows. Product features remain flag-gated with one Gherkin file each under `features/` (see `docs/feature-flags.md` and CONTRIBUTING).

## Action pins

Actions are pinned to full commit SHAs (with version comments) so tags cannot drift unnoticed:

| Action | Pin |
| --- | --- |
| `actions/checkout` | `v7.0.1` |
| `actions/setup-java` | `v6.3.0` |
| `gradle/actions/setup-gradle` | `v4.4.2` |
| `android-actions/setup-android` | `v4.0.4` |
| `actions/upload-artifact` | `v4.6.2` |
| `google/osv-scanner-action` reusable workflows | `v2.7.1` |
| `github/codeql-action` (`init` / `analyze`) | `v4` |

## Local parity

```bash
export ANDROID_HOME=~/Android/Sdk   # or your SDK path
echo "sdk.dir=$ANDROID_HOME" > local.properties   # gitignored
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew spotlessCheck detekt :app:lintDebug
# or:
./gradlew staticAnalysis
```

Requires JDK 17+ (21 recommended; daemon toolchain is 21) and the platform/build-tools packages above.

## Lint gate note

`:app:lintDebug` uses `app/lint-baseline.xml` so **existing** Lint errors/warnings do not fail CI; **new** issues fail the job. A sibling PR is expected to clear the baselined 16 errors (ATNA-168); after that, regenerate or shrink the baseline. See `docs/static-analysis.md`.
