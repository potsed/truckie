Feature: Manufacturer fluid data
  As a driver
  I want fluid capacities filled from verified manufacturer documents
  So that I can check my vehicle's fluids without entering every value

  @ff_manufacturer_fluid_data
  Scenario: Fill shared manufacturer values when make and model are entered
    Given ff_vehicle_definition_fields and ff_manufacturer_fluid_data are enabled
    When I enter a make, model, and year covered by the bundled manufacturer data
    Then empty fluid fields are filled with values shared by all matching variants
    And the advanced fluid section links to the manufacturer document

  @ff_manufacturer_fluid_data
  Scenario: Choose a variant when manufacturer values differ
    Given the entered vehicle has several variants with different fluid capacities
    Then the differing fluid fields stay empty
    When I choose a variant in the advanced fluid section
    Then the empty fluid fields are filled for that variant

  @ff_manufacturer_fluid_data
  Scenario: Driver edits are preserved
    Given I have entered, changed, or cleared a fluid field
    When I change the vehicle or choose another variant
    Then my edited fluid fields stay as I left them
    And saved fluid values are preserved when I edit a saved vehicle

  @ff_manufacturer_fluid_data
  Scenario: Unknown values stay empty
    Given the vehicle is not in the bundled data or the manufacturer does not publish a capacity
    Then those fluid capacity fields stay empty

  @ff_manufacturer_fluid_data
  Scenario: Manufacturer fluids do not change vehicle weight
    Given fluid fields were filled from manufacturer data
    Then ready-to-work weight remains kerb weight plus sundries

  @ff_manufacturer_fluid_data
  Scenario: Flag off keeps manual fluid entry
    Given ff_manufacturer_fluid_data is disabled
    When I enter a supported make and model
    Then fluid fields are not filled automatically
    And I can still enter fluid values manually
