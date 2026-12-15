package com.truckie1.app.ci

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Contracts for faster PR CI (ATNA-190).
 *
 * These tests only assert workflow YAML / docs shape checked into the repo.
 * They do **not** measure GitHub Actions wall time, cache hit rates, or
 * branch-protection required-check configuration (Settings API was 403).
 *
 * Measured baseline (Actions Jobs API, 2026-12-15 Australia/Brisbane): warm
 * serial Android CI ~4.4–5.4 min; cold ~6.6–8.2 min; OSV ~25–35 s; CodeQL
 * PR ~3.1–4.3 min with a duplicate assemble. Proposal:
 * docs/fast-ci-proposal.md in the Project store (not this git tree).
 *
 * Infrastructure only — no product feature flag / Gherkin.
 */
class FastCiWorkflowContractTest {
    @Test
    fun androidCiSplitsAssembleUnitTestAndStaticAnalysisIntoParallelJobs() {
        val workflow = readRepoFile(".github/workflows/android-ci.yml")
        assertFalse(
            "Serial mega-job must be gone — it forced assemble+tests+lint onto one critical path",
            workflow.contains("assemble + unit test + static analysis"),
        )
        assertTrue(workflow.contains("name: assemble"))
        assertTrue(workflow.contains("name: unit-test") || workflow.contains("name: unit test"))
        assertTrue(workflow.contains("name: static-analysis") || workflow.contains("name: static analysis"))
        assertTrue(workflow.contains("./gradlew :app:assembleDebug"))
        assertTrue(workflow.contains("./gradlew :app:testDebugUnitTest"))
        assertTrue(workflow.contains("./gradlew spotlessCheck"))
        assertTrue(workflow.contains("./gradlew detekt"))
        assertTrue(workflow.contains("./gradlew :app:lintDebug"))
        // Parallel jobs: each gate is its own job id (not one build-test-lint job).
        assertTrue(workflow.contains("\n  assemble:"))
        assertTrue(workflow.contains("\n  unit-test:"))
        assertTrue(workflow.contains("\n  static-analysis:"))
    }

    @Test
    fun androidCiKeepsCancelInProgressAndSameRepoCacheWrite() {
        val workflow = readRepoFile(".github/workflows/android-ci.yml")
        assertTrue(workflow.contains("cancel-in-progress: true"))
        assertTrue(workflow.contains("gradle/actions/setup-gradle@"))
        assertTrue(
            workflow.contains("cache-read-only:") &&
                workflow.contains(
                    "github.event.pull_request.head.repo.full_name != github.repository",
                ),
        )
    }

    @Test
    fun androidCiSkipsGradleJobsForDocsOnlyChanges() {
        val workflow = readRepoFile(".github/workflows/android-ci.yml")
        // Either paths-ignore or an explicit changes job that sets android=false for docs-only.
        val pathsIgnore =
            workflow.contains("paths-ignore:") &&
                (workflow.contains("**/*.md") || workflow.contains("docs/**"))
        val changesJob =
            workflow.contains("\n  changes:") &&
                workflow.contains("android=") &&
                (workflow.contains("docs/") || workflow.contains("*.md") || workflow.contains("*.kt"))
        assertTrue(
            "Docs-only PRs must not run the full Android Gradle suite",
            pathsIgnore || changesJob,
        )
    }

    @Test
    fun androidCiDoesNotForceRerunTasksOnPullRequestPath() {
        val workflow = readRepoFile(".github/workflows/android-ci.yml")
        // Forced-rebuild warning capture cost 17–23s measured and discarded compile caches.
        val nonComment =
            workflow.lineSequence().filterNot { it.trimStart().startsWith("#") }.joinToString("\n")
        assertFalse(
            "Do not pass --rerun-tasks on the Android CI path",
            nonComment.contains("--rerun-tasks"),
        )
    }

    @Test
    fun androidCiAggregatorJobRequiresAllParallelGates() {
        val workflow = readRepoFile(".github/workflows/android-ci.yml")
        assertTrue(
            "ci-ok aggregator keeps a single required-check name for branch protection",
            workflow.contains("\n  ci-ok:") || workflow.contains("name: ci-ok"),
        )
        assertTrue(workflow.contains("needs:"))
        assertTrue(workflow.contains("assemble"))
        assertTrue(workflow.contains("unit-test"))
        assertTrue(workflow.contains("static-analysis"))
    }

    @Test
    fun codeqlIsOffPullRequestCriticalPath() {
        val workflow = readRepoFile(".github/workflows/codeql.yml")
        // Still enforced on main + schedule (+ dispatch). Removing pull_request avoids a
        // second assemble on every PR (measured 88–276s) while keeping gates on main.
        assertFalse(
            "CodeQL must not trigger on pull_request (PR critical path)",
            Regex("""(?m)^on:\n(?:.*\n)*?\s+pull_request\s*:""")
                .containsMatchIn(workflow) ||
                workflow.lines().any {
                    it.trim() == "pull_request:" || it.trim() == "pull_request"
                },
        )
        assertTrue(workflow.contains("schedule:"))
        assertTrue(workflow.contains("workflow_dispatch:"))
        assertTrue(
            "CodeQL must still run on main pushes",
            workflow.contains("branches:") && workflow.contains("- main"),
        )
    }

    @Test
    fun codeqlBuildForcesTracedCompileNotCacheHit() {
        val workflow = readRepoFile(".github/workflows/codeql.yml")
        val nonComment =
            workflow.lineSequence().filterNot { it.trimStart().startsWith("#") }.joinToString("\n")
        assertTrue(
            "CodeQL assemble must disable build cache so the tracer sees Kotlin/Java",
            nonComment.contains(":app:assembleDebug") && nonComment.contains("--no-build-cache"),
        )
        assertTrue(
            "CodeQL assemble must rerun tasks; UP-TO-DATE cache hits skip extraction",
            nonComment.contains("--rerun-tasks"),
        )
    }

    @Test
    fun osvKeepsPrScanButSkipsDocsOnlyWhenPossible() {
        val workflow = readRepoFile(".github/workflows/osv-scanner.yml")
        assertTrue(
            "OSV PR new-vuln gate stays (measured ~30s; cheap)",
            workflow.contains("pull_request") && workflow.contains("scan-pr"),
        )
        assertTrue(
            "Docs-only / non-lockfile PRs should skip OSV when paths-ignore is set",
            workflow.contains("paths-ignore:") || workflow.contains("paths:"),
        )
    }

    @Test
    fun githubActionsCiDocsDescribeParallelJobsAndCodeqlTradeoff() {
        val docs = readRepoFile("docs/github-actions-ci.md")
        assertTrue(docs.contains("parallel") || docs.contains("assemble") && docs.contains("unit-test"))
        assertTrue(
            "Docs must state CodeQL is not on the PR critical path",
            docs.contains("CodeQL") &&
                (docs.contains("not on the PR") || docs.contains("main") && docs.contains("schedule")),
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
