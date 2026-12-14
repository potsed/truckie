package com.truckie1.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Source / docs contracts for Android Studio inspection cleanup (ATNA-168).
 * Gherkin: features/lint_inspection_cleanup.feature
 *
 * Behaviour is unchanged — these guard Compose Modifier ordering, configuration-aware
 * resources, frequently-changing offset reads, primitive state, and Play FGS notes.
 */
class LintInspectionCleanupTest {

    @Test
    fun modifierIsFirstOptionalOnMapHomeSheetApis() {
        assertModifierFirstOptional(
            relativePath = "ui/AddressPackImportIndicator.kt",
            functionName = "AddressPackImportIndicator",
        )
        assertModifierFirstOptional(
            relativePath = "ui/MapHomeScreen.kt",
            functionName = "MapHomeScreen",
        )
        assertModifierFirstOptional(
            relativePath = "ui/MapHomeScreen.kt",
            functionName = "MapHomeOverflowMenu",
        )
        assertModifierFirstOptional(
            relativePath = "ui/RouteSheetContent.kt",
            functionName = "RouteSheetBody",
        )
        assertModifierFirstOptional(
            relativePath = "ui/RouteSheetContent.kt",
            functionName = "RouteSheetBodyWithImportProgress",
        )
    }

    @Test
    fun rootNavDestinationsUsesLocalResourcesForStrings() {
        val text = readMainSource("ui/RootNavDestinations.kt")
        assertTrue(
            "RootNavDestinations must use LocalResources for configuration-aware strings",
            text.contains("LocalResources"),
        )
        assertFalse(
            "Do not query strings via LocalContext.current.getString (not configuration-aware)",
            text.contains("context.getString("),
        )
    }

    @Test
    fun mapHomeScreenReadsDragOffsetOutsideComposition() {
        val text = readMainSource("ui/MapHomeScreen.kt")
        assertFalse(
            "dragState.offset must not be read into a composition val (FrequentlyChangingValue)",
            text.contains("val rawOffset = dragState.offset"),
        )
        assertTrue(
            "dragState.offset should still drive sheet geometry in a Modifier lambda",
            text.contains("dragState.offset"),
        )
    }

    @Test
    fun mapHomeIntTicksUseMutableIntStateOf() {
        val route = readMainSource("ui/MapHomeRoute.kt")
        val screen = readMainSource("ui/MapHomeScreen.kt")
        assertTrue(route.contains("mutableIntStateOf(0)"))
        assertFalse(
            "MapHomeRoute uiTick should not use boxed mutableStateOf(0)",
            route.contains("mutableStateOf(0)"),
        )
        assertTrue(screen.contains("mutableIntStateOf(0)"))
        assertFalse(
            "MapHomeScreen recenterToken should not use boxed mutableStateOf(0)",
            screen.contains("mutableStateOf(0)"),
        )
    }

    @Test
    fun playConsoleDocumentsForegroundServiceDataSyncJustification() {
        val docs = locateRepoFile("docs/play-console.md").readText()
        assertTrue(
            "docs/play-console.md must justify WorkManager dataSync FGS for Play Console",
            docs.contains("FOREGROUND_SERVICE_DATA_SYNC") ||
                docs.contains("foregroundServiceType") ||
                docs.contains("dataSync"),
        )
        assertTrue(
            "Play Console note should name SystemForegroundService / pack import",
            docs.contains("SystemForegroundService") || docs.contains("AddressPackImport"),
        )
    }

    @Test
    fun resolveSheetTopOffsetUsesFiniteOffsetOrFallback() {
        assertTrue(resolveSheetTopOffsetPx(120f, fallbackOffsetPx = 500f) == 120f)
        assertTrue(resolveSheetTopOffsetPx(Float.NaN, fallbackOffsetPx = 500f) == 500f)
    }

    private fun assertModifierFirstOptional(relativePath: String, functionName: String) {
        val text = readMainSource(relativePath)
        val signature = extractFunctionSignature(text, functionName)
        val optionalParams = signature
            .split(",")
            .map { it.trim() }
            .filter { it.contains("=") }
        assertTrue(
            "$functionName should declare at least one optional parameter",
            optionalParams.isNotEmpty(),
        )
        val firstOptional = optionalParams.first()
        assertTrue(
            "$functionName: modifier must be the first optional parameter, was: $firstOptional",
            firstOptional.contains("modifier:") && firstOptional.contains("Modifier = Modifier"),
        )
    }

    private fun extractFunctionSignature(source: String, functionName: String): String {
        val start = source.indexOf("fun $functionName(")
        assertTrue("Missing fun $functionName(", start >= 0)
        var depth = 0
        var i = source.indexOf('(', start)
        val end = source.length
        while (i < end) {
            when (source[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) {
                        return source.substring(start, i + 1)
                            .replace('\n', ' ')
                            .replace(Regex("\\s+"), " ")
                    }
                }
            }
            i++
        }
        error("Unclosed fun $functionName(")
    }

    private fun readMainSource(relativeUnderKotlin: String): String {
        return locateRepoFile("app/src/main/kotlin/com/truckie1/app/$relativeUnderKotlin")
            .readText()
    }

    private fun locateRepoFile(relativeFromRoot: String): File {
        var dir = File(".").absoluteFile
        repeat(8) {
            val candidate = File(dir, relativeFromRoot)
            if (candidate.isFile) return candidate
            dir = dir.parentFile ?: return@repeat
        }
        val fromApp = File("../$relativeFromRoot")
        if (fromApp.isFile) return fromApp
        error("Could not locate $relativeFromRoot from ${File(".").absolutePath}")
    }
}
