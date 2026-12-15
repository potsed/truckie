import com.diffplug.gradle.spotless.SpotlessExtension
import dev.detekt.gradle.Detekt
import dev.detekt.gradle.DetektCreateBaselineTask
import dev.detekt.gradle.extensions.DetektExtension

// AGP 9 ships built-in Kotlin (bundled KGP). Override to the catalog Kotlin pin so the
// Android app and JVM modules share one compiler version. Version catalogs are not visible
// inside buildscript, so keep these literals in sync with gradle/libs.versions.toml.
buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
        classpath("com.google.devtools.ksp:symbol-processing-gradle-plugin:2.3.14")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    // Standalone Lint for pure JVM/Kotlin modules (required for checkDependencies).
    // Docs: https://googlesamples.github.io/android-custom-lint-rules/user-guide.html
    alias(libs.plugins.android.lint) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.detekt)
    alias(libs.plugins.spotless)
}

val detektConfigFile = rootProject.file("config/detekt/detekt.yml")
val detektToolVersion = libs.versions.detekt.get()
// Captured at root — version catalogs are not visible inside all nested configure blocks.
val guavaFixedVersion = libs.versions.guava.get()

fun shouldLockClasspath(configurationName: String): Boolean {
    if (configurationName.contains("Lint", ignoreCase = false)) return false
    return configurationName.endsWith("CompileClasspath") ||
        configurationName.endsWith("RuntimeClasspath")
}

// Root: format Gradle Kotlin DSL with Spotless + ktlint.
// ratchetFrom: only files changed since origin/main fail the check (baseline for legacy style).
// Docs: https://github.com/diffplug/spotless/blob/main/plugin-gradle/README.md
spotless {
    ratchetFrom("origin/main")
    kotlinGradle {
        target("*.gradle.kts")
        ktlint()
    }
}

// Root detekt covers only root scripts; module sources are analysed in subprojects.
detekt {
    toolVersion = detektToolVersion
    buildUponDefaultConfig = true
    parallel = true
    ignoreFailures = false
    config.setFrom(detektConfigFile)
    baseline.set(file("config/detekt/baseline-root.xml"))
    basePath.set(rootProject.projectDir)
    source.setFrom(
        files(
            "build.gradle.kts",
            "settings.gradle.kts",
        ),
    )
}

subprojects {
    apply(plugin = "dev.detekt")
    apply(plugin = "com.diffplug.spotless")

    // Dependency locking so OSV-Scanner can scan gradle.lockfile (official Gradle + OSV path).
    // Docs: https://docs.gradle.org/current/userguide/dependency_locking.html
    //        https://google.github.io/osv-scanner/supported-languages-and-lockfiles/
    // Lock only compile/runtime classpaths — AGP Lint synthesises *ForLint configurations that
    // churn and break lockAllConfigurations() during :app:lintDebug with checkDependencies.
    configurations.configureEach {
        if (shouldLockClasspath(name)) {
            resolutionStrategy.activateDependencyLocking()
        }
    }

    // androidx.car.app:app pins com.google.guava:guava:31.1-android (OSV: GHSA-xxph-c9ww-hj94,
    // GHSA-7g45-4rm6-3mm3, GHSA-5mg8-w23w-74h3). Constrain to a patched android flavour rather
    // than silencing the OSV gate. Catalog pin: libs.versions.guava (33.7.2-android).
    // Docs: https://github.com/google/guava/security/advisories/GHSA-xxph-c9ww-hj94
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "com.google.guava" && requested.name == "guava") {
                useVersion(guavaFixedVersion)
                because(
                    "OSV GHSA-xxph-c9ww-hj94 / GHSA-7g45-4rm6-3mm3 / GHSA-5mg8-w23w-74h3; " +
                        "override androidx.car.app transitive 31.1-android",
                )
            }
        }
    }

    val moduleBaseline = rootProject.file("config/detekt/baseline-${project.name}.xml")

    extensions.configure<DetektExtension>("detekt") {
        toolVersion = detektToolVersion
        buildUponDefaultConfig = true
        parallel = true
        ignoreFailures = false
        config.setFrom(detektConfigFile)
        // Per-module baselines so parallel detektBaseline tasks do not clobber each other.
        baseline.set(moduleBaseline)
        basePath.set(rootProject.projectDir)
    }

    tasks.withType<Detekt>().configureEach {
        jvmTarget.set("17")
        exclude("**/build/**")
        exclude("**/generated/**")
        reports {
            html.required.set(true)
            sarif.required.set(true)
            markdown.required.set(true)
            checkstyle.required.set(true)
        }
    }
    tasks.withType<DetektCreateBaselineTask>().configureEach {
        jvmTarget.set("17")
        exclude("**/build/**")
        exclude("**/generated/**")
    }

    // Spotless + ktlint on Kotlin sources. Android modules need an explicit target.
    // Docs: Spotless README "Kotlin" / "How can I enforce formatting gradually?"
    extensions.configure<SpotlessExtension>("spotless") {
        ratchetFrom("origin/main")
        kotlin {
            target("src/**/*.kt")
            targetExclude("**/build/**", "**/generated/**")
            // Compose @Composable factories use PascalCase by convention.
            ktlint().editorConfigOverride(
                mapOf(
                    "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
                ),
            )
        }
        kotlinGradle {
            target("*.gradle.kts")
            ktlint()
        }
    }

    // Surface Kotlin compiler warnings clearly in logs (CI captures them as findings).
    // Not treated as errors yet — no official warning baseline; see docs/static-analysis.md.
    pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
        // Enable Android Lint analysis of JVM library sources via :app checkDependencies.
        apply(plugin = "com.android.lint")
        tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
            compilerOptions {
                allWarningsAsErrors.set(false)
            }
        }
    }
    // AGP 9 built-in Kotlin uses the same KotlinCompile task type once the Android plugin is applied.
    pluginManager.withPlugin("com.android.application") {
        tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
            compilerOptions {
                allWarningsAsErrors.set(false)
            }
        }
    }
    pluginManager.withPlugin("com.android.test") {
        tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
            compilerOptions {
                allWarningsAsErrors.set(false)
            }
        }
    }
}

// Aggregate static-analysis entrypoint used by CI and docs.
tasks.register("staticAnalysis") {
    group = "verification"
    description =
        "Runs Spotless check, detekt, and :app lintDebug (with checkDependencies / baseline)."
    dependsOn(
        "spotlessCheck",
        "detekt",
    )
    subprojects.forEach { sub ->
        dependsOn(sub.tasks.matching { it.name == "spotlessCheck" || it.name == "detekt" })
    }
    dependsOn(":app:lintDebug")
}

// Resolve every locked configuration so --write-locks can refresh all module lockfiles.
// Docs: https://docs.gradle.org/current/userguide/dependency_locking.html
tasks.register("resolveAndLockAll") {
    group = "verification"
    description = "Resolves all project configurations (use with --write-locks)."
    notCompatibleWithConfigurationCache("Filters configurations at execution time")
    doFirst {
        require(gradle.startParameter.isWriteDependencyLocks) {
            "Run with --write-locks (e.g. ./gradlew resolveAndLockAll --write-locks)"
        }
    }
    doLast {
        allprojects.forEach { proj ->
            proj.configurations
                .filter { it.isCanBeResolved }
                .forEach { configuration ->
                    try {
                        configuration.resolve()
                    } catch (_: Exception) {
                        // Some Android test/lint configurations need a device or full AGP graph.
                    }
                }
        }
    }
}
