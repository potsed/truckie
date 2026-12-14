package com.truckie1.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope

/**
 * Critical user journey helpers for Baseline Profile collection.
 *
 * Cold start → map-home (MainActivity launcher). MapLibre style load is async;
 * we wait for idle after launch so profile samples include post-first-frame work
 * when the device settles.
 */
internal fun MacrobenchmarkScope.startMapHomeAndWait() {
    pressHome()
    startActivityAndWait()
    device.waitForIdle()
}
