package com.truckie1.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Source / Gradle contracts for the CI lint error gate (ATNA-180).
 * Gherkin: features/lint_error_gate.feature
 *
 * Guards the former `:app:lintDebug` errors: MissingPermission on
 * MapLibre LocationComponent enable, and NewApi on java.time without desugaring.
 * ATNA-181 may keep `app/lint-baseline.xml` for Lint **warnings** only — that file
 * must not suppress MissingPermission or NewApi.
 */
class LintErrorGateTest {
    @Test
    fun appBuildEnablesCoreLibraryDesugaring() {
        val gradle = readRepoFile("app/build.gradle.kts")
        assertTrue(
            "minSdk 24 requires core library desugaring for java.time (NewApi)",
            Regex("""isCoreLibraryDesugaringEnabled\s*=\s*true""")
                .containsMatchIn(gradle),
        )
        assertTrue(
            "coreLibraryDesugaring dependency must pull desugar_jdk_libs",
            gradle.contains("coreLibraryDesugaring") &&
                (
                    gradle.contains("desugar_jdk_libs") ||
                        gradle.contains("libs.desugar.jdk.libs")
                ),
        )
        assertTrue(
            "Keep minSdk 24 — desugar instead of bumping API floor for java.time",
            Regex("""minSdk\s*=\s*24""").containsMatchIn(gradle),
        )
    }

    @Test
    fun libsCatalogDeclaresDesugarJdkLibs() {
        val toml = readRepoFile("gradle/libs.versions.toml")
        assertTrue(
            "versions catalog must declare desugar_jdk_libs",
            toml.contains("desugar") && toml.contains("desugar_jdk_libs"),
        )
    }

    @Test
    fun mapLibreHostChecksPermissionBeforeLocationComponentEnabled() {
        val source =
            readRepoFile(
                "app/src/main/kotlin/com/truckie1/app/ui/MapLibreHost.kt",
            )
        assertTrue(
            "MapLibreHost must call ContextCompat.checkSelfPermission before " +
                "isLocationComponentEnabled (MissingPermission)",
            source.contains("ContextCompat.checkSelfPermission"),
        )
        assertTrue(
            "Permission check must cover fine location",
            source.contains("ACCESS_FINE_LOCATION"),
        )
        assertTrue(
            "Permission check must cover coarse location",
            source.contains("ACCESS_COARSE_LOCATION"),
        )
        assertLintBaselineDoesNotSuppressErrors()
        // Every isLocationComponentEnabled write must go through the helper
        // that performs the runtime permission check.
        assertTrue(
            "Centralise LocationComponent enable behind setLocationComponentEnabled",
            source.contains("fun setLocationComponentEnabled("),
        )
        val assignMatches =
            Regex(
                """(?m)^\s*(?:mapRef\?\.locationComponent\?\.|component\.)isLocationComponentEnabled\s*=""",
            ).findAll(source).toList()
        assertTrue(
            "Exactly one isLocationComponentEnabled assignment (inside the helper)",
            assignMatches.size == 1,
        )
        val helperStart = source.indexOf("fun setLocationComponentEnabled(")
        assertTrue(helperStart >= 0)
        val onlyAssign = assignMatches.single().range.first
        assertTrue(
            "The sole isLocationComponentEnabled assignment must live inside " +
                "setLocationComponentEnabled after checkSelfPermission",
            onlyAssign > helperStart,
        )
        // Call sites use the helper — not a second direct write.
        assertTrue(source.contains("setLocationComponentEnabled(component, enabled = false)"))
        assertTrue(source.contains("setLocationComponentEnabled(component, enabled = true)"))
    }

    /**
     * Warnings-only baseline is intentional (ATNA-181). A baseline that still
     * lists MissingPermission / NewApi would hide the errors this gate fixed.
     */
    private fun assertLintBaselineDoesNotSuppressErrors() {
        val baseline = File(repoRoot(), "app/lint-baseline.xml")
        if (!baseline.isFile) {
            // No baseline is also fine — errors must remain fixed in code either way.
            return
        }
        val text = baseline.readText()
        assertFalse(
            "app/lint-baseline.xml must not suppress MissingPermission " +
                "(fix remains in MapLibreHost permission checks)",
            Regex("""id\s*=\s*"MissingPermission"""").containsMatchIn(text),
        )
        assertFalse(
            "app/lint-baseline.xml must not suppress NewApi " +
                "(java.time remains covered by core library desugaring)",
            Regex("""id\s*=\s*"NewApi"""").containsMatchIn(text),
        )
    }

    private fun repoRoot(): File {
        val userDir = File(System.getProperty("user.dir")!!)
        val fromUser = File(userDir, "app/build.gradle.kts")
        if (fromUser.isFile) return userDir
        val fromParent = File(userDir, "../app/build.gradle.kts")
        if (fromParent.isFile) {
            return requireNotNull(userDir.parentFile) {
                "Cannot locate repo root from cwd=$userDir"
            }
        }
        error("Cannot locate repo root from cwd=$userDir")
    }

    private fun readRepoFile(relativePath: String): String {
        val fromRoot = File(repoRoot(), relativePath)
        if (fromRoot.isFile) return fromRoot.readText()
        error("Missing $relativePath (cwd=${System.getProperty("user.dir")})")
    }
}
