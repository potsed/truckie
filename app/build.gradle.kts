plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.roborazzi)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "com.truckie1.app"
    // AndroidX (core-ktx 1.19+, Compose BOM 2026.11+) requires compileSdk ≥ 37.1;
    // Studio recommends 37.2. Platform package: platforms;android-37.2
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.truckie1.app"
        // Compose BOM 2026.11 / Material3 1.5 declare minSdk 24 (Material 1.14+ / Cars App need 23+).
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.8.76-nearest-address-pack"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Live Valhalla endpoint (ATNA-113 / ATNA-9 / ATNA-123).
        // Empty secrets → FOSSGIS public interim (AU). Optional API key → Simple Routing.
        // Self-hosted (OCI Free Tier / compose): set VALHALLA_BASE_URL, clear API key.
        // Priority: -P gradle → env → secrets.properties → local.properties
        // See docs/valhalla-live.md, docs/oci-valhalla-runbook.md.
        fun loadPropertiesFile(file: java.io.File): Map<String, String> {
            if (!file.exists()) return emptyMap()
            return file.readLines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains("=") }
                .associate { line ->
                    val idx = line.indexOf('=')
                    line.substring(0, idx).trim() to line.substring(idx + 1).trim()
                }
        }
        val secretsMap = loadPropertiesFile(rootProject.file("secrets.properties"))
        // local.properties is gitignored (SDK path); also accepts VALHALLA_* overrides.
        val localPropsMap = loadPropertiesFile(rootProject.file("local.properties"))
        fun secretOrEnv(propKey: String, envKey: String, gradleProp: String): String {
            val fromGradle = (project.findProperty(gradleProp) as String?)?.trim().orEmpty()
            if (fromGradle.isNotEmpty()) return fromGradle
            val fromEnv = System.getenv(envKey)?.trim().orEmpty()
            if (fromEnv.isNotEmpty()) return fromEnv
            val fromSecrets = secretsMap[propKey]?.trim().orEmpty()
            if (fromSecrets.isNotEmpty()) return fromSecrets
            return localPropsMap[propKey]?.trim().orEmpty()
        }
        fun escapeBuildConfig(value: String): String =
            value.replace("\\", "\\\\").replace("\"", "\\\"")

        val valhallaBaseUrl = escapeBuildConfig(
            secretOrEnv(
                propKey = "VALHALLA_BASE_URL",
                envKey = "TRUCKIE_VALHALLA_BASE_URL",
                gradleProp = "truckie.valhalla.baseUrl",
            ),
        )
        val valhallaApiKey = escapeBuildConfig(
            secretOrEnv(
                propKey = "VALHALLA_API_KEY",
                envKey = "TRUCKIE_VALHALLA_API_KEY",
                gradleProp = "truckie.valhalla.apiKey",
            ),
        )
        buildConfigField("String", "VALHALLA_BASE_URL", "\"$valhallaBaseUrl\"")
        buildConfigField("String", "VALHALLA_API_KEY", "\"$valhallaApiKey\"")
    }

    buildTypes {
        release {
            // Project Butter: R8 minify + resource shrink for release (PR6).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // java.time (LocalDate / DateTimeFormatter) needs API 26 natively;
        // keep minSdk 24 and desugar instead (lint NewApi / ATNA-180).
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "2g"
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// Built-in Kotlin (AGP 9): jvmTarget defaults to compileOptions.targetCompatibility.
kotlin {
    jvmToolchain(21)
}

// Compose compiler stability / metrics reports (Project Butter).
// Default on so local + CI compiles write artifacts; disable with
// -Ptruckie.composeMetrics=false. Upload path: app/build/reports/compose/
// See docs/project-butter.md.
composeCompiler {
    val composeMetricsEnabled =
        (project.findProperty("truckie.composeMetrics") as String?)
            ?.equals("false", ignoreCase = true) != true
    if (composeMetricsEnabled) {
        reportsDestination.set(layout.buildDirectory.dir("reports/compose"))
        metricsDestination.set(layout.buildDirectory.dir("reports/compose"))
    }
}

// Room schema export for Migration / exportSchema = true (ATNA-89).
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":core-flags"))
    implementation(project(":core-profiles"))
    implementation(project(":core-trips"))
    implementation(project(":core-routing"))
    implementation(project(":core-maps"))

    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)

    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.maplibre.android)
    implementation(libs.play.services.location)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Android Auto (Cars App Library) — runtime gated to API 23+
    implementation(libs.androidx.car.app)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Durable feature-flag overrides (ATNA-93) — Preferences DataStore.
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.core)
    // Project Butter — background resumable G-NAF pack import.
    implementation(libs.androidx.work.runtime)

    // Project Butter: Baseline Profiles + optional JankStats (ff_jank_stats).
    // R8 minify stays off in this PR (separate butter-r8-compose-metrics).
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.metrics)
    baselineProfile(project(":baselineprofile"))

    testImplementation(libs.junit)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(libs.androidx.work.testing)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
