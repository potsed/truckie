pluginManagement {
    repositories {
        // Content filter: do not probe google() for non-Android coords (and vice versa).
        google {
            content {
                includeGroupByRegex("""android\..*""")
                includeGroupByRegex("""androidx\..*""")
                includeGroupByRegex("""com\.android(\..*)?""")
                includeGroupByRegex("""com\.google\.firebase.*""")
                includeGroupByRegex("""com\.google\.android.*""")
                includeGroupByRegex("""com\.google\.gms.*""")
                includeGroupByRegex("""com\.google\.testing\.platform.*""")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // AndroidX / Google Android artifacts only from Google Maven — Guava and other
        // Central-only coords skip google() (dl.google.com 404s for Guava were verified).
        exclusiveContent {
            forRepository {
                google()
            }
            filter {
                includeGroupByRegex("""android\..*""")
                includeGroupByRegex("""androidx\..*""")
                includeGroupByRegex("""com\.android(\..*)?""")
                includeGroupByRegex("""com\.google\.firebase.*""")
                includeGroupByRegex("""com\.google\.android.*""")
                includeGroupByRegex("""com\.google\.gms.*""")
                includeGroupByRegex("""com\.google\.testing\.platform.*""")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "truckie"

include(
    ":app",
    ":core-routing",
    ":core-profiles",
    ":core-trips",
    ":core-maps",
    ":core-flags",
    ":macrobenchmark",
    ":baselineprofile",
)
