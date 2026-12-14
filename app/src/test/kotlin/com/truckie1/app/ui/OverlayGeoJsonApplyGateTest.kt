package com.truckie1.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayGeoJsonApplyGateTest {

    @Test
    fun identicalPayloadSkipped_differentApplied() {
        val gate = OverlayGeoJsonApplyGate()
        assertTrue(gate.shouldApply("bridges", """{"type":"FeatureCollection","features":[]}"""))
        assertFalse(gate.shouldApply("bridges", """{"type":"FeatureCollection","features":[]}"""))
        assertTrue(gate.shouldApply("bridges", """{"type":"FeatureCollection","features":[1]}"""))
        assertEquals(2, gate.applyCount("bridges"))
        assertEquals(1, gate.skipCount("bridges"))
    }

    @Test
    fun tenUnchangedRebindsSkipAllAfterFirst() {
        val gate = OverlayGeoJsonApplyGate()
        val payload = """{"type":"FeatureCollection","features":[{"id":1}]}"""
        repeat(10) { gate.shouldApply("route", payload) }
        assertEquals(1, gate.applyCount("route"))
        assertEquals(9, gate.skipCount("route"))
    }
}
