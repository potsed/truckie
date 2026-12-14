package com.truckie1.app.trips

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager

/**
 * Battery + power-save snapshot for [AddressPackImportThrottlePolicy].
 *
 * Pure [fromStickyBattery] for unit tests; [read] uses sticky ACTION_BATTERY_CHANGED.
 */
data class BatteryImportSnapshot(
    val powerSaveMode: Boolean,
    val charging: Boolean,
    val batteryPercent: Int?,
)

object BatteryImportReader {
    fun read(context: Context): BatteryImportSnapshot {
        val powerSave = context.getSystemService(PowerManager::class.java)
            ?.isPowerSaveMode == true
        val sticky = if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                Context.RECEIVER_NOT_EXPORTED,
            )
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }
        return fromStickyBattery(sticky, powerSaveMode = powerSave)
    }

    fun fromStickyBattery(
        intent: Intent?,
        powerSaveMode: Boolean,
    ): BatteryImportSnapshot {
        if (intent == null) {
            return BatteryImportSnapshot(
                powerSaveMode = powerSaveMode,
                charging = false,
                batteryPercent = null,
            )
        }
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val percent = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).toInt().coerceIn(0, 100)
        } else {
            null
        }
        return BatteryImportSnapshot(
            powerSaveMode = powerSaveMode,
            charging = charging,
            batteryPercent = percent,
        )
    }
}
