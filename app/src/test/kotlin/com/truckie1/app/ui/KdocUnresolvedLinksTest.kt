package com.truckie1.app.ui

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Source contracts for Android Studio KDoc link resolution (ATNA-172).
 * Gherkin: features/kdoc_unresolved_links.feature
 *
 * Behaviour is unchanged — KDoc / comment hygiene only.
 */
class KdocUnresolvedLinksTest {

    @Test
    fun appMainSourcesDoNotUseShortFlagKeysKdocLinks() {
        val offenders = mutableListOf<String>()
        for (file in kotlinMainFilesUnder("app/src/main/kotlin")) {
            for ((lineNo, link) in kdocLinksIn(file)) {
                if (link == "FlagKeys" || link.startsWith("FlagKeys.")) {
                    offenders += "${rel(file)}:$lineNo [$link]"
                }
            }
        }
        assertTrue(
            "Short [FlagKeys.…] KDoc links do not resolve (imports are ignored). " +
                "Use [com.truckie1.flags.FlagKeys.…]. Offenders:\n" +
                offenders.joinToString("\n"),
            offenders.isEmpty(),
        )
    }

    @Test
    fun coreMapsDoesNotLinkFlagKeysWithoutDependency() {
        val offenders = mutableListOf<String>()
        for (file in kotlinMainFilesUnder("core-maps/src/main/kotlin")) {
            for ((lineNo, link) in kdocLinksIn(file)) {
                if (link.startsWith("com.truckie1.flags.")) {
                    offenders += "${rel(file)}:$lineNo [$link]"
                }
            }
        }
        assertTrue(
            ":core-maps has no :core-flags dependency — use backticks, not KDoc links. " +
                "Offenders:\n" + offenders.joinToString("\n"),
            offenders.isEmpty(),
        )
    }

    @Test
    fun coreFlagsDoesNotLinkTripsTypesWithoutDependency() {
        val offenders = mutableListOf<String>()
        for (file in kotlinMainFilesUnder("core-flags/src/main/kotlin")) {
            for ((lineNo, link) in kdocLinksIn(file)) {
                if (link.startsWith("com.truckie1.trips.")) {
                    offenders += "${rel(file)}:$lineNo [$link]"
                }
            }
        }
        assertTrue(
            ":core-flags has no :core-trips dependency — use backticks, not KDoc links. " +
                "Offenders:\n" + offenders.joinToString("\n"),
            offenders.isEmpty(),
        )
    }

    private fun kotlinMainFilesUnder(relativeDir: String): List<File> {
        val dir = locateRepoDir(relativeDir)
        return dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    private fun kdocLinksIn(file: File): List<Pair<Int, String>> {
        val links = mutableListOf<Pair<Int, String>>()
        var inKdoc = false
        val linkRe = Regex("""\[([^\]\n]+)\](?:\[([^\]\n]+)\])?""")
        file.readLines().forEachIndexed { index, line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("/**")) inKdoc = true
            if (inKdoc) {
                for (match in linkRe.findAll(line)) {
                    val label = match.groupValues[1]
                    val target = match.groupValues[2]
                    val link = target.ifEmpty { label }
                    if (link.startsWith("http") || "/" in link) continue
                    links += (index + 1) to link
                }
            }
            if ("*/" in line) inKdoc = false
        }
        return links
    }

    private fun locateRepoDir(relativeFromRoot: String): File {
        var dir = File(".").absoluteFile
        repeat(8) {
            val candidate = File(dir, relativeFromRoot)
            if (candidate.isDirectory) return candidate
            dir = dir.parentFile ?: return@repeat
        }
        val fromApp = File("../$relativeFromRoot")
        if (fromApp.isDirectory) return fromApp
        error("Could not locate $relativeFromRoot from ${File(".").absolutePath}")
    }

    private fun rel(file: File): String {
        val path = file.absolutePath.replace('\\', '/')
        val idx = path.indexOf("/truckie/")
        return if (idx >= 0) path.substring(idx + "/truckie/".length) else file.path
    }
}
