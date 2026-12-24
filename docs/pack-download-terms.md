# Pack download terms notice

**Flag:** `ff_pack_download_terms` — defaults **on**.

**Gherkin:** `features/pack_download_terms.feature`

When any data pack downloads (AU low-bridges, AU toll-roads, or G-NAF address), Truckie shows a dismissible notice on map home. The notice names that pack's source or sources, states that the data is for the driver's personal use, and lists the other requirements of those sources' terms.

Each notice is limited to the sources in that pack:

- Low-bridges: TMR, Brisbane City Council, Queensland Rail, Transport for NSW, VicRoads / DTP
- Toll-roads: Transport and Main Roads toll roads page, Linkt / Transurban, OpenStreetMap, Wikipedia
- Address: G-NAF

Background downloads persist the notice until the driver taps **I understand**. If more than one pack is waiting, notices appear one pack at a time.

The Settings → Licenses page stays attribution-only. Download terms are not added to that inventory.
