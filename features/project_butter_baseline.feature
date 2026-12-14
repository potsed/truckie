Feature: Project Butter measurement tooling
  As a Truckie maintainer
  I want Macrobenchmark and Baseline Profile modules wired in Gradle
  So that cold start → map-home can be measured and profiled against published budgets

  # Project Butter tooling PR — no map-home/startup product fixes here.
  # R8 minify stays off (separate PR). Emulator runs optional; JVM catalog tests required.

  @project_butter @baseline_profile
  Scenario: Measurement modules are included and documented
    Given Gradle settings include ":macrobenchmark" and ":baselineprofile"
    And ButterToolingCatalog documents generateReleaseBaselineProfile and connectedBenchmarkAndroidTest
    And profileinstaller and the baselineprofile plugin are wired on :app
    And release R8 minify remains disabled in this PR
    Then unit tests assert module build files exist
    And budget constants match docs/project-butter.md

  @project_butter @ff_jank_stats
  Scenario: Optional JankStats hook defaults off
    Given feature flag "ff_jank_stats" defaults to off
    When MainActivity starts
    Then JankStatsHook does not attach unless the flag is enabled
