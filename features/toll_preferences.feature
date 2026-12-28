Feature: Toll preferences settings
  As a single-owner-operator driver
  I want Settings toll modes Avoid all / Allow some / Allow all
  So that Valhalla truck Navigate and Optimise respect my toll policy

  # ATNA-7 / Spoke gap. Flag ff_tolls stays for later flag configurations;
  # defaults ON (prod + debug). Demo mode stays off by default (unrelated).
  # Live PathRouter is Valhalla only — use_tolls (+ booth penalty / cash-only).
  # Allow some MVP: soft prefer fewer tolls + exclude cash-only tolls.
  # Settings list of pack tolls (name, vehicle price, extra km around the toll):
  # features/allow_some_toll_list.feature. Navigate / Optimise stay the soft Valhalla MVP.
  # Individual road choices: features/individual_toll_selection.feature.

  @ff_tolls
  Scenario: Toll preferences are feature-flagged and default on
    Given a fresh production start
    Then ff_tolls is on by default
    And Settings shows the Toll roads section
    When ff_tolls is turned off
    Then the Toll roads section is hidden from Settings
    And routing uses allow-all toll costing as passthrough

  @ff_tolls
  Scenario: Default toll preference is Allow some
    Given feature flag "ff_tolls" is enabled
    And the driver has not chosen a toll mode
    When I open toll preferences
    Then the preference mode is "ALLOW_SOME"
    And Valhalla truck costing uses a soft use_tolls below neutral

  @ff_tolls
  Scenario: Driver can choose Avoid all, Allow some, or Allow all
    Given feature flag "ff_tolls" is enabled
    And the Settings screen is open
    When the driver selects "Avoid all"
    Then the preference mode is "AVOID_ALL"
    And the preference survives process restart
    When the driver selects "Allow all"
    Then the preference mode is "ALLOW_ALL"
    When the driver selects "Allow some"
    Then the preference mode is "ALLOW_SOME"

  @ff_tolls
  Scenario: Live Valhalla route and Optimise apply the stored mode
    Given feature flag "ff_tolls" is enabled
    And live Valhalla PathRouter is active
    And the toll preference is "AVOID_ALL"
    When Navigate or Optimise requests a truck route
    Then costing_options.truck includes use_tolls 0
    And a toll booth penalty strengthens avoidance
    When the toll preference is "ALLOW_SOME"
    Then costing_options.truck uses a soft use_tolls and excludes cash-only tolls
    When the toll preference is "ALLOW_ALL"
    Then costing_options.truck uses neutral use_tolls without cash-only exclusion
