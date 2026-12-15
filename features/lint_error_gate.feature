Feature: Android lint error gate for CI
  As a maintainer running GitHub Actions Android CI
  I want MissingPermission and NewApi lint errors cleared in code
  So that :app:lintDebug does not hide those errors behind a baseline

  # Product toggles: none — build / permission hygiene for CI (ATNA-180).
  # ATNA-181 may keep app/lint-baseline.xml for Lint *warnings* only.

  Scenario: App module enables core library desugaring for java.time on minSdk 24
    Given app minSdk remains 24
    Then compileOptions enable isCoreLibraryDesugaringEnabled
    And dependencies include coreLibraryDesugaring desugar_jdk_libs

  Scenario: MapLibreHost gates LocationComponent enable behind a runtime permission check
    Given MapLibreHost sets isLocationComponentEnabled
    Then each assignment is reached only after ContextCompat.checkSelfPermission
      for ACCESS_FINE_LOCATION or ACCESS_COARSE_LOCATION
    And any app lint baseline must not suppress MissingPermission or NewApi
