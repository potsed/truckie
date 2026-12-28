Feature: Vehicle definition fields
  As a driver
  I want to save a vehicle with kerb weight as the operating baseline
  So that Truckie can route and load the vehicle without an unclear Mass field

  # Flag ff_vehicle_definition_fields defaults ON (prod + debug).
  # Flag off keeps the previous vehicle form, including the stored Mass column.
  # Official Australian terms stay GVM and GCM.
  # Kerb weight is the unladen vehicle with full fuel and all fluids.
  # Tare is an optional Queensland registration reference and is not the routing baseline.
  # Sundries allowance covers driver, water, tie-downs, tools, and personal items.
  # No fuel volume is added on top of kerb weight.
  # The old "Mass (t)" input is removed from this form. The Room column massT
  # is kept so saved vehicles still load.

  @ff_vehicle_definition_fields
  Scenario: Feature flag defaults on
    Given a fresh Truckie install with no persisted flag overrides
    Then ff_vehicle_definition_fields is enabled by default
    And VehicleDefinitionCatalog.DEFAULT_ENABLED is true

  @ff_vehicle_definition_fields
  Scenario: Flag off keeps the previous vehicle form
    Given ff_vehicle_definition_fields is disabled
    Then the Vehicles edit form still asks for Mass (t)
    And saved vehicles still load

  @ff_vehicle_definition_fields
  Scenario: Save requires the definition fields
    Given feature flag "ff_vehicle_definition_fields" is enabled
    When I save a vehicle with:
      | rego           | 123ABC                   |
      | make           | Ford                     |
      | model          | Transit Custom Trend LWB |
      | year           | 2024                     |
      | unladenHeightM | 2.031                    |
      | widthM         | 1.999                    |
      | lengthM        | 5.450                    |
      | kerbWeightT    | 2.025                    |
      | gvmT           | 3.225                    |
      | axleCount      | 2                        |
    Then the vehicle is saved
    And the form does not ask for Mass (t)
    And GVM is labelled GVM
    And tare may be left blank
    And optional GCM may be left blank

  @ff_vehicle_definition_fields
  Scenario: Optional fields use defaults
    Given feature flag "ff_vehicle_definition_fields" is enabled
    And I save a vehicle with only the required definition fields
    Then roofAccessoryOffsetM is 0
    And the sundries allowance uses the default for that GVM and GCM
    And networkScheme is GENERAL_ACCESS
    And isHazmat is false

  @ff_vehicle_definition_fields
  Scenario: Kerb weight plus sundries is the ready-to-work baseline
    Given feature flag "ff_vehicle_definition_fields" is enabled
    Then the Vehicles edit form asks for kerb weight
    And tare is optional
    And sundries allowance is optional and editable
    And ready-to-work weight is kerb weight plus sundries allowance
    And max legal cargo is GVM minus ready-to-work weight
    And a negative max legal cargo is shown and is not clamped to zero
    And the form warns when ready-to-work weight is above GVM
    And the legal baseline is kerb weight plus sundries
    And no fuel volume is added
    And no per-stop weight input is required

  @ff_vehicle_definition_fields
  Scenario: One conservative baseline covers fuel and fluids
    Given feature flag "ff_vehicle_definition_fields" is enabled
    Then kerb weight already includes full fuel and full liquids
    And sundries are added once to that kerb weight
    And fluid capacities are not added on top of kerb weight
    And the form does not ask for a weight at each stop

  @ff_vehicle_definition_fields
  Scenario: Calculated fields are never typed
    Given a saved vehicle with kerb weight 2.025 t, GVM 3.225 t, and 2 axles
    Then total unladen height is unladen height plus roof accessory offset
    And required licence class uses 4.5 t, 8.0 t, axle count, and GCM above 32 t

  @ff_vehicle_definition_fields
  Scenario: Existing saved vehicles still load without an invented kerb weight
    Given a vehicle saved before these definition fields
    When Truckie opens the vehicle store
    Then the saved rego, dimensions, tare, GVM, GCM, and massT column still load
    And kerb weight stays empty
    And the old tare stays the tare reference
    And routing still uses height, tare, and GVM until kerb weight is saved
    And editing that vehicle asks for kerb weight

  @ff_vehicle_definition_fields
  Scenario: Optional fluid capacities stay in the collapsed advanced section
    Given feature flag "ff_vehicle_definition_fields" is enabled
    Then the Vehicles edit form has a collapsed advanced section
    And the advanced section can store optional capacities and specifications for fuel, AdBlue, window washer, brake fluid, hydraulic fluid, power steering fluid, engine oil, coolant, and transmission oil
    And fluid capacities are not added to kerb weight, ready-to-work weight, payload, or routing
    And Truckie does not fill those fields from an unverified source
    And verified manufacturer values are described in features/manufacturer_fluid_data.feature

  @ff_vehicle_definition_fields
  Scenario: Enclosed van cargo stays inside total unladen height
    Given a PANEL_VAN with total unladen height 2.031 m
    And on-board cargo height 2.400 m
    Then effective height stays 2.031 m
