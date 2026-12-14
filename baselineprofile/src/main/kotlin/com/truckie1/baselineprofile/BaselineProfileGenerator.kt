package com.truckie1.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates a Baseline Profile for cold startup → map-home.
 *
 * Run (device/emulator required):
 * `./gradlew :app:generateReleaseBaselineProfile`
 *
 * Docs: docs/project-butter.md
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun coldStartupToMapHome() {
        baselineProfileRule.collect(
            packageName = TargetApp.PACKAGE_NAME,
            includeInStartupProfile = true,
            profileBlock = {
                startMapHomeAndWait()
            },
        )
    }
}
