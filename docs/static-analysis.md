# Static analysis

Static analysis for Truckie (Kotlin / Android multi-module). Findings from the initial audit live in the Project store report (ATNA-181); this page documents **tools, Gradle tasks, and CI**.

Official references used when wiring these tools:

| Tool | Docs |
| --- | --- |
| Android Lint | [Improve your code with lint checks](https://developer.android.com/studio/write/lint), [Lint user guide](https://googlesamples.github.io/android-custom-lint-rules/user-guide.html) |
| detekt | [Gradle plugin](https://detekt.dev/docs/gettingstarted/gradle/), [Baselines](https://detekt.dev/docs/introduction/baseline/), [Compatibility](https://detekt.dev/docs/introduction/compatibility/) |
| Spotless + ktlint | [Spotless Gradle plugin](https://github.com/diffplug/spotless/blob/main/plugin-gradle/README.md), [ktlint integrations](https://github.com/pinterest/ktlint) |
| OSV-Scanner | [GitHub Action](https://google.github.io/osv-scanner/github-action/), [Supported lockfiles](https://google.github.io/osv-scanner/supported-languages-and-lockfiles/) |
| CodeQL | [Advanced setup](https://docs.github.com/en/code-security/code-scanning/creating-an-advanced-setup-for-code-scanning/configuring-advanced-setup-for-code-scanning), [Java/Kotlin](https://codeql.github.com/docs/codeql-language-guides/codeql-for-java/) |
| Gradle locking | [Dependency locking](https://docs.gradle.org/current/userguide/dependency_locking.html) |

## What runs where

| Gate | Local command | CI workflow |
| --- | --- | --- |
| Assemble | `./gradlew :app:assembleDebug` | `android-ci.yml` |
| Unit tests | `./gradlew :app:testDebugUnitTest` | `android-ci.yml` |
| Kotlin warnings (report) | compile tasks; see log | `android-ci.yml` (step summary; **not** a hard fail) |
| Spotless / ktlint | `./gradlew spotlessCheck` | `android-ci.yml` |
| detekt | `./gradlew detekt` | `android-ci.yml` |
| Android Lint (all modules) | `./gradlew :app:lintDebug` | `android-ci.yml` |
| Aggregate | `./gradlew staticAnalysis` | (compose of above) |
| OSV vulnerabilities | `osv-scanner scan source -r .` | `osv-scanner.yml` |
| CodeQL | (GitHub Actions only) | `codeql.yml` |

## Baselines (existing debt vs new findings)

| Tool | Baseline mechanism | New findings |
| --- | --- | --- |
| Android Lint | `app/lint-baseline.xml` | Fail `:app:lintDebug` |
| detekt | `config/detekt/baseline-<module>.xml` | Fail `detekt` |
| Spotless | `ratchetFrom("origin/main")` — only files changed since `origin/main` | Fail `spotlessCheck` |
| OSV | PR reusable workflow diffs vs base branch | Fail PR job on **new** vulns only |
| Kotlin warnings | **None** (no official warning baseline) | Captured in CI logs; not failing yet |
| CodeQL | GitHub code scanning alert baseline / dismissals | Alerts on PRs once analysis succeeds |

Regenerate Lint baseline (after fixing or accepting current issues):

```bash
rm app/lint-baseline.xml
./gradlew :app:lintDebug -Dlint.baselines.continue=true
```

Regenerate detekt baselines:

```bash
./gradlew detektBaseline
```

## Android Lint (all modules)

- `:app` sets `lint { checkDependencies = true; baseline = file("lint-baseline.xml") }`.
- Pure JVM modules (`:core-*`) apply the standalone `com.android.lint` plugin so Lint can analyse their sources when the app runs with `checkDependencies` (per Android Lint user guide).
- `#133` cleared the 16 Lint **errors** (MissingPermission / NewApi). `app/lint-baseline.xml` now holds **warnings only**; `LintErrorGateTest` asserts the baseline never re-suppresses those errors while still guarding the MapLibre permission checks.

## detekt

- Plugin: `dev.detekt` **2.0.0-alpha.7** (matches Kotlin **2.4.21** / AGP **9.5.x** per [compatibility table](https://detekt.dev/docs/introduction/compatibility/); alpha.8 targets Kotlin 2.5).
- Config: `config/detekt/detekt.yml` (`buildUponDefaultConfig = true`).
- Per-module baselines under `config/detekt/` so parallel `detektBaseline` tasks do not overwrite each other.

## Spotless + ktlint

- Spotless **8.12.0** with `ktlint()` on `*.kt` and `*.gradle.kts`.
- Kotlin sources ignore `function-naming` when annotated with `@Composable` (Compose PascalCase factories).
- `ratchetFrom("origin/main")` so legacy formatting is not forced in one mega-commit.
- CI checkout uses `fetch-depth: 0` so `origin/main` exists for the ratchet.

Format changed files:

```bash
./gradlew spotlessApply
```

## Dependency locking + OSV

Compile/runtime classpaths are locked (not AGP `*ForLint*` configs). Lockfiles: `<module>/gradle.lockfile`.

### Guava constraint (honest OSV fix)

`androidx.car.app:app` transitively pins `com.google.guava:guava:31.1-android`, which is flagged by:

| Advisory | Severity | Fixed in |
| --- | --- | --- |
| [GHSA-xxph-c9ww-hj94](https://github.com/google/guava/security/advisories/GHSA-xxph-c9ww-hj94) | High | `33.7.2-android` |
| [GHSA-7g45-4rm6-3mm3](https://github.com/advisories/GHSA-7g45-4rm6-3mm3) | Moderate | `32.0.0-android` |
| [GHSA-5mg8-w23w-74h3](https://github.com/advisories/GHSA-5mg8-w23w-74h3) | Low | `32.0.0-android` |

The root `build.gradle.kts` forces Guava to **`33.7.2-android`** (`libs.versions.guava`) via `resolutionStrategy.eachDependency` — **not** by weakening the OSV PR gate (`fail-on-vuln: true` stays). After changing the pin, refresh lockfiles so `app/gradle.lockfile` records the patched version.

Refresh locks after dependency changes:

```bash
./gradlew :app:dependencies :core-flags:dependencies :core-maps:dependencies \
  :core-profiles:dependencies :core-trips:dependencies :core-routing:dependencies \
  :macrobenchmark:dependencies :baselineprofile:dependencies --write-locks
```

Local OSV scan (requires [OSV-Scanner](https://google.github.io/osv-scanner/) CLI):

```bash
osv-scanner scan source -r .
```

## CodeQL

Workflow: `.github/workflows/codeql.yml` — language `java-kotlin`, `build-mode: manual`, build `./gradlew :app:assembleDebug`. First successful Actions run uploads results to the repo Security tab. Local CodeQL CLI is optional and not required for CI.

## Feature flags / Gherkin

Static analysis and CI workflows are **infrastructure**, not product surfaces. No `:core-flags` key and no `features/*.feature` file for these gates. Product features remain flag-gated with one Gherkin file each (see `docs/feature-flags.md`).
