Feature: Android Studio lint inspection cleanup
  As a maintainer shipping Truckie on targetSdk 35
  I want Compose Modifier / resources / performance guidelines and FGS types clean
  So that Studio inspections and Play policy checks stay green without behaviour changes

  # Product toggles: none new — guideline / manifest hygiene only (ATNA-168).

  Scenario: Modifier is the first optional parameter on map-home sheet APIs
    Given AddressPackImportIndicator, DataPackDownloadPill, MapHomeScreen, MapHomeOverflowMenu,
      RouteSheetBody, and RouteSheetBodyWithImportProgress
    Then each declares modifier as the first optional parameter

  Scenario: Root nav destinations resolve strings configuration-aware
    Given RootNavDestinations composables that show Toast or status copy
    Then they use LocalResources (or stringResource) for getString
    And they do not query resources via LocalContext.current.getString

  Scenario: Map-home avoids composition reads of frequently changing drag offset
    Given MapHomeScreen sizes the route drag sheet from AnchoredDraggableState
    Then dragState.offset is read in a Modifier layout or offset lambda
    And not assigned to a composition-local val rawOffset

  Scenario: Autoboxing int ticks use mutableIntStateOf
    Given MapHomeRoute uiTick and MapHomeScreen recenterToken
    Then both are remembered with mutableIntStateOf

  Scenario: WorkManager foreground service declares dataSync for Play / API 34+
    Given AndroidManifest merges androidx.work SystemForegroundService
    Then android:foregroundServiceType is dataSync
    And FOREGROUND_SERVICE_DATA_SYNC is declared
    And docs/play-console.md records the Play Console FGS justification
