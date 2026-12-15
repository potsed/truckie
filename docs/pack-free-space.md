# Pack free-space gate (ATNA-187 PR3)

**Flag:** `ff_pack_free_space` (defaults **on**)  
**Gherkin:** `features/pack_free_space.feature`

Before a large whole pack download, require:

```text
usableBytes >= ceil(expectedBytes × 1.3)
```

(`PackFreeSpaceCatalog.ROOM_FACTOR` — same idea as Vela `AutoUpdate.ROOM_FACTOR`.)

Unit tests inject usable/expected byte counts — **no** full packs or network.
