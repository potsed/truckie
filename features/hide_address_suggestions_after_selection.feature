Feature: Hide address suggestions after selection
  As a driver
  I want address suggestions to close after I select an address
  So that I can see my chosen address and continue

  # Product toggle: ff_hide_address_suggestions_after_selection (defaults on)

  Scenario Outline: Selecting an address hides its suggestions
    Given ff_hide_address_suggestions_after_selection is enabled
    And the driver sees suggestions in the <field> address field
    When the driver selects a verified address
    Then the suggestions for that field are hidden
    And the selected verified address is retained
    When the driver edits that field
    Then suggestions for the edited text are shown

    Examples:
      | field            |
      | route start      |
      | route end        |
      | home add stop    |
      | add stop         |
      | edit stop        |

  Scenario: A pending lookup does not reopen suggestions after selection
    Given ff_hide_address_suggestions_after_selection is enabled
    And the driver sees address suggestions
    And another lookup is pending
    When the driver selects a verified address
    And the pending lookup finishes
    Then the suggestions remain hidden
    And the selected verified address is retained

  Scenario: Round trip retains the selected address
    Given ff_hide_address_suggestions_after_selection is enabled
    And the driver has selected a verified route start address
    When the driver enables and then disables round trip
    Then the route end retains the selected verified address
    And the route end suggestions are hidden

  Scenario: Opening an existing verified stop
    Given ff_hide_address_suggestions_after_selection is enabled
    When the driver opens a stop with a verified address for editing
    Then the saved address is retained
    And the suggestions are hidden until the driver edits the address

  Scenario: Disabling the feature restores previous behaviour
    Given ff_hide_address_suggestions_after_selection is disabled
    When the driver selects a verified address in a route endpoint or stop editor
    Then the selected address is retained
    And the suggestions remain visible
