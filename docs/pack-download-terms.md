# Pack download terms notice

**Flag:** `ff_pack_download_terms` — defaults **on**.

**Gherkin:** `features/pack_download_terms.feature`

When a data pack downloads (AU low-bridges, AU toll-roads, or G-NAF address, including a tile), Truckie shows one short acknowledgment on map home. The acknowledgment states that the data is for the driver's personal use and points to **Legal obligations**.

The driver accepts that acknowledgment once. Later pack or tile downloads do not show another popup.

The Legal obligations list holds every source term that previously appeared on the per-pack notices:

- Low-bridges: TMR, Brisbane City Council, Queensland Rail, Transport for NSW, VicRoads / DTP
- Toll-roads: Transport and Main Roads toll roads page, Linkt / Transurban, OpenStreetMap, Wikipedia
- Address: G-NAF, including the required Adapted Material attribution, EULA / CC BY 4.0, dataset URI, as-is disclaimer, mail-use restriction, and Australian Privacy Principles

Settings can reopen the same list. The Settings → Licenses page stays attribution-only.

Required safety disclaimers stay short and once in context: CabView Navigate still shows the low-bridge notice once, and Settings keeps the short legal line.
