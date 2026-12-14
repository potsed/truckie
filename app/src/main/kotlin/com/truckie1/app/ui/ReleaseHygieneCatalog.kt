package com.truckie1.app.ui

/**
 * Project Butter release hygiene contracts (R8 minify + Compose metrics).
 *
 * Mirrors `app/build.gradle.kts` release buildType + `composeCompiler` reports.
 * Catalog/unit tests assert these so minify does not silently regress to false.
 *
 * Docs: [docs/project-butter.md]
 */
object ReleaseHygieneCatalog {
    /** Release `isMinifyEnabled` must stay true (Butter PR6). */
    const val releaseMinifyEnabled: Boolean = true

    /** Release `isShrinkResources` accompanies minify. */
    const val releaseShrinkResources: Boolean = true

    /** App ProGuard/R8 rules relative to repo root. */
    const val proguardRulesPath: String = "app/proguard-rules.pro"

    /**
     * Compose compiler metrics + reports directory relative to the `:app`
     * module build dir (`app/build/reports/compose/`). CI can upload this tree.
     */
    const val composeReportsRelativePath: String = "reports/compose"

    /** Repo-relative path for CI artifact docs / upload globs. */
    const val composeReportsCiArtifactPath: String = "app/build/reports/compose"

    /** Gradle property to disable Compose metrics (`-Ptruckie.composeMetrics=false`). */
    const val composeMetricsGradleProperty: String = "truckie.composeMetrics"
}
