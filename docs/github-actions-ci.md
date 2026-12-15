# GitHub Actions CI

Hosted CI for Truckie. Workflows:

| Workflow | File |
| --- | --- |
| Android CI (parallel assemble, unit tests, static analysis) | [`.github/workflows/android-ci.yml`](../.github/workflows/android-ci.yml) |
| OSV-Scanner | [`.github/workflows/osv-scanner.yml`](../.github/workflows/osv-scanner.yml) |
| CodeQL | [`.github/workflows/codeql.yml`](../.github/workflows/codeql.yml) |

Static analysis details and local commands: [`docs/static-analysis.md`](static-analysis.md).

## Triggers

| Event | Android CI | OSV | CodeQL |
| --- | --- | --- | --- |
| `pull_request` | yes (Gradle jobs skipped for docs/non-code — see below) | yes (`paths-ignore` docs/features markdown) | **no** — not on the PR critical path |
| `push` to `main` | yes | yes (same path filter) | yes |
| `schedule` | — | weekly | weekly |
| `workflow_dispatch` | — | yes | yes |

Concurrency cancels an in-progress run for the same PR or ref when a newer one starts (all three workflows).

### Why CodeQL is not on pull_request

Measured on 2026-12-15 (Australia/Brisbane): CodeQL PR jobs spent **88–276 s** on a second `:app:assembleDebug` while Android CI already assembled. Warm PR Android serial wall was **~4.4–5.4 min**; OSV **~25–35 s**. Moving CodeQL off PRs removes duplicate assemble/Maven pressure from the merge wait; CodeQL still runs on **`main`**, **weekly schedule**, and **manual dispatch**. Trade-off: a PR can merge before CodeQL has analysed that exact head — first catch is post-merge on `main` (or the next schedule). Re-enable a non-required PR CodeQL job later if PR annotations are wanted without blocking.

The CodeQL build step uses `--no-build-cache --rerun-tasks`. After #141, a cache-hit assemble on `main` finished in **~26 s** and CodeQL failed with “didn't build any of it” — the tracer needs a real compile.

## Android CI jobs (parallel)

| Job | When | What |
| --- | --- | --- |
| `changes` | always | Diff vs base; sets `android=true` if Kotlin/Gradle/XML/workflow/lockfile/detekt/lint-baseline paths change |
| `assemble` | `android=true` | `./gradlew :app:assembleDebug` |
| `unit-test` | `android=true` | `./gradlew :app:testDebugUnitTest` (tiny-fixture JVM/Robolectric only) |
| `static-analysis` | `android=true` | `spotlessCheck`, `detekt`, `:app:lintDebug` |
| `ci-ok` | always | Succeeds when docs-only skip **or** all three Gradle jobs succeeded — preferred single required check |

Each Gradle job: JDK 21 (Temurin), `gradle/actions/setup-gradle` (same-repo PRs may write cache; forks read-only), Android SDK + `platforms;android-37.2` / `build-tools;36.0.0`.

**Removed from the default path:** Kotlin warning capture with `--rerun-tasks` (measured **17–23 s** forced rebuild after assemble; warnings were never a hard fail).

On **job failure**, unit-test / static-analysis upload reports as artifacts (`android-ci-*-reports-<run_id>`, 14-day retention).

## What does not run on hosted CI

- Emulator / `:app:connectedDebugAndroidTest` / Macrobenchmark / Baseline Profile generation — hosted runners lack easy KVM.
- Signed release / Play AAB — no keystore secrets required for these workflows.
- Optional Valhalla overrides — empty BuildConfig uses the FOSSGIS public interim (see `docs/valhalla-live.md`).
- CodeQL on pull requests (see above).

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

`:app:lintDebug` uses `app/lint-baseline.xml` so **existing** Lint warnings do not fail CI; **new** issues fail the job. See `docs/static-analysis.md`.

## Branch protection note

After merging the fast-CI change, point required checks at **`ci-ok`** (and OSV if still required). Do **not** require the old serial job name `assemble + unit test + static analysis` or CodeQL on PRs unless you intentionally re-add a PR CodeQL workflow. Confirm names in repo Settings — the protection API was not readable from the agent token (403 / empty rulesets).
