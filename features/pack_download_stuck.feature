Feature: Pack download stuck recovery
  As a driver whose AU address packs appear stuck on the floating badge
  I want import heartbeats and faster SQLite import — not a false stall kill —
  So that "0 of 8 Packs · 21% of 773 MB" keeps moving through QLD import

  # ATNA-173 — stuck "Downloading Data Packs" badge after PR #124.
  # Daniel screenshot 16:37: "0 of 8 Packs · 21% of 773 MB".
  # Daniel screenshot 16:43: advanced to "1 of 8 Packs · 52% of 773 MB" after ~6 min.
  # So the first plateau was legitimately slow QLD gunzip/SQLite(+FTS) import with
  # no UI progress — not a hard hang. Pack count increments only after each state's
  # full refresh. MB% uses real streamed bytes vs catalog expectedCompressedBytes
  # (QLD 163 MiB ≈ 21% of 773 MiB). SQLite checkpoints every 5,000 rows must emit
  # badge heartbeats. Stall→Failed only when heartbeats stop for a generous window
  # (well above 6 minutes). Defer B-tree indexes during bulk insert; rebuild after
  # each completed state. PR #126 should bulk-rebuild FTS at state end (not per-row).
  # Gherkin pairs: features/pack_download_badge.feature,
  # features/owned_au_address_pack.feature.

  Scenario: Badge can show byte progress before any pack completes
    Given ff_owned_address_pack is enabled
    And address pack import is Running with 0 of 8 packs complete
    And about 163 MiB of 773 MiB have streamed for the first nearest-first pack
    Then the badge formats as Downloading Data Packs with "0 of 8 Packs" and "21% of 773 MB"
    And pack completion stays at 0 until that state's download gunzip and SQLite import finish

  Scenario: Import checkpoints keep the badge moving after download ends
    Given ff_owned_address_pack is enabled
    And the first nearest-first pack download has finished at about 21% of 773 MB
    And SQLite import is committing every 5,000 rows
    When a checkpoint commits
    Then AddressPackImportProgress publishes import row heartbeats
    And the badge shows the current state row counts such as "QLD 0.6M/3.6M"
    And a healthy multi-minute QLD import must not mark Failed

  Scenario: Stream stall fails only when heartbeats stop
    Given ff_owned_address_pack is enabled
    And AddressPackImportWorker is streaming or importing a state pack
    When download bytes stop advancing past the download stall timeout
    Or import checkpoints stop past the generous import heartbeat timeout
    Then the worker fails with a stall or timeout reason
    And AddressPackImportProgress becomes Failed for that state
    And Settings shows Retry
    And the floating pack pill shows Data pack download failed with Retry
    And WorkManager does not silently Result.retry in a loop

  Scenario: Deferred indexes speed up bulk import
    Given a multi-thousand-row state pack import
    When search indexes are deferred until the state completes
    Then import finishes faster than maintaining indexes during every insert batch
    And search indexes exist again after the state commits

  Scenario: Retry resumes from SQLite checkpoints
    Given a state pack failed after some rows were checkpointed every 5,000 rows
    When the driver taps Retry
    Then AddressPackImportWorker is enqueued with replace
    And the import planner skips completed states
    And the incomplete state resumes from its import_checkpoint rather than row zero
