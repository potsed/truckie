Feature: Resolve KDoc links that Android Studio cannot resolve
  As a maintainer reading Truckie Kotlin sources in Android Studio
  I want KDoc `[links]` to resolve or use plain backticks when they cannot
  So that Studio stops warning "Cannot resolve link" for FlagKeys / OFFLINE_MAPS and peers

  # Product toggles: none — documentation hygiene only (ATNA-172).

  Scenario: App-module FlagKeys KDoc links use the fully qualified name
    Given KDoc in `:app` main sources that mention FlagKeys members
    Then those links use `[com.truckie1.flags.FlagKeys.…]`
    And they do not use short `[FlagKeys.…]` (KDoc ignores imports)

  Scenario: Cross-module flag references without a dependency use backticks
    Given `:core-maps` has no dependency on `:core-flags`
    Then KDoc must not link `[com.truckie1.flags.FlagKeys.OFFLINE_MAPS]`
    And it may mention the flag in plain backticks instead

  Scenario: Core-flags must not KDoc-link types outside its classpath
    Given `:core-flags` has no dependency on `:core-trips`
    Then KDoc must not link `[com.truckie1.trips.ActiveTourSession]`
    And it may mention ActiveTourSession in plain backticks instead
