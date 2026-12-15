package com.truckie1.app.ci

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Contracts for cheap Maven Central HTTP 429 hardening (ATNA-188).
 *
 * Verified once in recent Android CI (PR #137 / Actions job 152223657436):
 * `Received status code 429` from `repo.maven.apache.org` resolving
 * `com.google.guava:guava:33.7.2-android` during `:app:assembleDebug`.
 * Frequency scan of recent Android CI failures found that 429 once; other
 * failures were tests / Spotless / Lint — so prefer retries + content filter
 * + same-repo cache write over a Maven Central mirror.
 *
 * Infrastructure only — no product feature flag / Gherkin (docs/github-actions-ci.md).
 */
class MavenCentralCiResilienceTest {
    @Test
    fun settingsFilterGoogleRepoToAndroidGroupsOnly() {
        val settings = readRepoFile("settings.gradle.kts")
        assertTrue(
            "google() must use content filtering so Guava/etc. are not probed there",
            settings.contains("includeGroupByRegex") &&
                settings.contains("androidx\\\\..*") &&
                settings.contains("com\\\\.google\\\\.android.*"),
        )
        assertTrue(
            "dependencyResolutionManagement should exclusiveContent google()",
            settings.contains("exclusiveContent"),
        )
        // Guava lives on Maven Central (dl.google.com 404 verified); must not be exclusive to google().
        assertFalse(
            "Do not exclusive-filter com.google.guava onto google() — it is Maven Central only",
            Regex("""includeGroupByRegex\("com\\\\\.google\\\\\.guava.*"\)""")
                .containsMatchIn(settings),
        )
    }

    @Test
    fun gradlePropertiesRetryTransientRepositoryErrors() {
        val props = readRepoFile("gradle.properties")
        assertTrue(
            props.contains("systemProp.org.gradle.internal.repository.max.tentatives="),
        )
        assertTrue(
            props.contains("systemProp.org.gradle.internal.repository.initial.backoff="),
        )
        val tentatives =
            Regex("""systemProp\.org\.gradle\.internal\.repository\.max\.tentatives=(\d+)""")
                .find(props)
                ?.groupValues
                ?.get(1)
                ?.toIntOrNull()
        assertTrue(
            "Need more than Gradle's default 3 tentatives to ride out short Maven Central throttles",
            tentatives != null && tentatives >= 6,
        )
        val backoff =
            Regex("""systemProp\.org\.gradle\.internal\.repository\.initial\.backoff=(\d+)""")
                .find(props)
                ?.groupValues
                ?.get(1)
                ?.toIntOrNull()
        assertTrue(
            "Initial backoff should be at least 1s so 429 windows can clear",
            backoff != null && backoff >= 1000,
        )
    }

    @Test
    fun androidCiAllowsGradleCacheWriteForSameRepoPullRequests() {
        val workflow = readRepoFile(".github/workflows/android-ci.yml")
        assertTrue(workflow.contains("gradle/actions/setup-gradle@"))
        assertTrue(
            "Same-repo PRs must be able to refresh the dependency cache after lockfile bumps",
            workflow.contains("cache-read-only:") &&
                workflow.contains(
                    "github.event.pull_request.head.repo.full_name != github.repository",
                ),
        )
    }

    private fun readRepoFile(relativeFromRoot: String): String {
        val fromRoot = File(relativeFromRoot)
        if (fromRoot.isFile) return fromRoot.readText()
        val fromApp = File("../$relativeFromRoot")
        if (fromApp.isFile) return fromApp.canonicalFile.readText()
        error("Missing repo file: $relativeFromRoot")
    }
}
