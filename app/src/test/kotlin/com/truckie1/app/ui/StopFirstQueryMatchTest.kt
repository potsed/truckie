package com.truckie1.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gherkin: features/settings_layout.feature — suggestions match the typed query. */
class StopFirstQueryMatchTest {
    @Test
    fun boroniaMatchesOnlyAddressesThatContainBoronia() {
        assertTrue(
            StopFirstCatalog.matchesQuery(
                "DHL Boronia Road, Brisbane Airport QLD 4008",
                "Boronia",
            ),
        )
        assertFalse(StopFirstCatalog.matchesQuery("28 Quarry Road, Stapylton QLD 4207", "Boronia"))
        assertFalse(StopFirstCatalog.matchesQuery("79 Elderslie Road, Yatala QLD 4207", "Boronia"))
    }

    @Test
    fun streetTypeAloneStillMatchesRoadLabels() {
        assertTrue(StopFirstCatalog.matchesQuery("28 Quarry Road, Stapylton QLD 4207", "Road"))
        assertTrue(StopFirstCatalog.matchesQuery("DHL Boronia Road, Brisbane Airport QLD 4008", "Boronia Rd"))
    }
}
