package com.truckie1.app.ui

import android.util.Log
import android.view.Window
import androidx.metrics.performance.JankStats
import com.truckie1.flags.FeatureFlags

/**
 * Lightweight JankStats attach behind [com.truckie1.flags.FlagKeys.JANK_STATS].
 *
 * No UI chrome — when enabled, frame metrics land in Logcat for dogfood /
 * Perfetto correlation. Safe no-op when the flag is off.
 */
object JankStatsHook {
    private const val TAG = "TruckieJankStats"

    fun maybeAttach(window: Window, flags: FeatureFlags): JankStats? {
        if (!JankStatsCatalog.isEnabled(flags)) return null
        return JankStats.createAndTrack(window) { frameData ->
            if (frameData.isJank) {
                Log.d(
                    TAG,
                    "jank frameDurationUiNanos=${frameData.frameDurationUiNanos}",
                )
            }
        }
    }
}
