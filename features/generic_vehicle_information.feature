Feature: Generic vehicle information
  As a driver
  I want the same vehicle information fields for every manufacturer
  So that I can describe any vehicle, including its variant or model year, in Model

  @ff_generic_vehicle_information
  Scenario: Generic vehicle information is enabled by default
    Given a fresh Truckie install with no persisted flag overrides
    Then ff_generic_vehicle_information is enabled

  @ff_generic_vehicle_information
  Scenario: Save a vehicle from any manufacturer
    Given ff_generic_vehicle_information and ff_vehicle_definition_fields are enabled
    When I open the vehicle form
    Then the form asks for Make, Model, and Year
    And the form has no separate MY code field
    When I enter a listed or custom manufacturer and a model including its variant
    And I save the vehicle
    Then the saved vehicle keeps the manufacturer and the complete model

  @ff_generic_vehicle_information
  Scenario: Existing saved codes become part of Model
    Given a vehicle saved with Model "Transit Custom" and a separate MY code "MY24"
    When Truckie upgrades the vehicle store
    Then the saved Model is "Transit Custom MY24"
    And all other saved vehicle information, the active vehicle, and routes are preserved

  @ff_generic_vehicle_information
  Scenario: Existing model text is not duplicated
    Given a vehicle saved with Model "Transit Custom (my24)" and a separate MY code "MY24"
    When Truckie upgrades the vehicle store
    Then the saved Model remains "Transit Custom (my24)"

  @ff_generic_vehicle_information
  Scenario: Manufacturer fluid lookup uses the complete model
    Given ff_generic_vehicle_information and ff_manufacturer_fluid_data are enabled
    When I enter a manufacturer and a model containing additional variant or model year details
    Then fluid values are filled from the matching manufacturer data
    And unknown manufacturers allow manual fluid entry

  @ff_generic_vehicle_information
  Scenario: Flag off keeps previous fluid matching
    Given ff_generic_vehicle_information is disabled
    Then manufacturer fluid lookup uses the previous model matching
    And migrated vehicles keep their combined Model
