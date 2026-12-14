package com.truckie1.app.trips

import android.content.Intent
import android.os.BatteryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class BatteryImportReaderTest {

    @Test
    fun fromStickyBatteryDetectsChargingAndPercent() {
        val intent = Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
            putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_USB)
            putExtra(BatteryManager.EXTRA_LEVEL, 40)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
        }
        val snap = BatteryImportReader.fromStickyBattery(intent, powerSaveMode = true)
        assertTrue(snap.charging)
        assertTrue(snap.powerSaveMode)
        assertEquals(40, snap.batteryPercent)
    }

    @Test
    fun fromStickyBatteryNotPluggedIsNotCharging() {
        val intent = Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_DISCHARGING)
            putExtra(BatteryManager.EXTRA_PLUGGED, 0)
            putExtra(BatteryManager.EXTRA_LEVEL, 12)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
        }
        val snap = BatteryImportReader.fromStickyBattery(intent, powerSaveMode = false)
        assertFalse(snap.charging)
        assertEquals(12, snap.batteryPercent)
    }
}
