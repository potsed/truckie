package com.truckie1.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Asserts release minify + Compose metrics contracts without invoking Gradle.
 * Source of truth for flags is `app/build.gradle.kts`; catalog mirrors it.
 */
class ReleaseHygieneCatalogTest {

    @Test
    fun catalogMirrorsReleaseMinifyOn() {
        assertTrue(ReleaseHygieneCatalog.releaseMinifyEnabled)
        assertTrue(ReleaseHygieneCatalog.releaseShrinkResources)
        assertEquals("app/proguard-rules.pro", ReleaseHygieneCatalog.proguardRulesPath)
        assertEquals(
            "app/build/reports/compose",
            ReleaseHygieneCatalog.composeReportsCiArtifactPath,
        )
        assertEquals("truckie.composeMetrics", ReleaseHygieneCatalog.composeMetricsGradleProperty)
    }

    @Test
    fun buildGradleReleaseEnablesMinifyAndShrink() {
        val gradle = readRepoFile("app/build.gradle.kts")
        val releaseBlock = releaseBuildTypeBlock(gradle)
        assertTrue(
            "release buildType must set isMinifyEnabled = true",
            Regex("""isMinifyEnabled\s*=\s*true""").containsMatchIn(releaseBlock),
        )
        assertTrue(
            "release buildType must set isShrinkResources = true",
            Regex("""isShrinkResources\s*=\s*true""").containsMatchIn(releaseBlock),
        )
        assertTrue(
            "release must reference app proguard-rules.pro",
            releaseBlock.contains("\"proguard-rules.pro\""),
        )
    }

    @Test
    fun buildGradleConfiguresComposeCompilerReports() {
        val gradle = readRepoFile("app/build.gradle.kts")
        assertTrue(gradle.contains("composeCompiler"))
        assertTrue(gradle.contains("reportsDestination"))
        assertTrue(gradle.contains("metricsDestination"))
        assertTrue(gradle.contains("reports/compose"))
        assertTrue(gradle.contains(ReleaseHygieneCatalog.composeMetricsGradleProperty))
    }

    @Test
    fun proguardRulesFileExistsAndStaysLean() {
        val rules = readRepoFile(ReleaseHygieneCatalog.proguardRulesPath)
        assertTrue(rules.contains("MapLibre") || rules.contains("maplibre"))
        assertTrue(rules.contains("Room") || rules.contains("room"))
        assertTrue(rules.contains("WorkManager") || rules.contains("work.ListenableWorker"))
        // Guard against accidental over-keep of the whole app package.
        assertTrue(!rules.contains("-keep class com.truckie1.app.** { *; }"))
    }

    private fun readRepoFile(relativePath: String): String {
        val fromUserDir = File(System.getProperty("user.dir"), relativePath)
        if (fromUserDir.isFile) return fromUserDir.readText()
        // Robolectric / IDE may start under :app
        val fromParent = File(System.getProperty("user.dir"), "../$relativePath")
        if (fromParent.isFile) return fromParent.canonicalFile.readText()
        error("Missing $relativePath (cwd=${System.getProperty("user.dir")})")
    }

    private fun releaseBuildTypeBlock(gradle: String): String {
        val marker = Regex("""buildTypes\s*\{""")
        val start = marker.find(gradle)?.range?.last ?: error("buildTypes block missing")
        val releaseIdx = gradle.indexOf("release", start)
        require(releaseIdx >= 0) { "release buildType missing" }
        val braceOpen = gradle.indexOf('{', releaseIdx)
        require(braceOpen >= 0) { "release block missing '{'" }
        var depth = 0
        for (i in braceOpen until gradle.length) {
            when (gradle[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return gradle.substring(braceOpen, i + 1)
                }
            }
        }
        error("unclosed release buildType block")
    }
}
