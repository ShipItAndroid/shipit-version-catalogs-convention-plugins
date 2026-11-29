// Demo instrumentation only, not part of the before/after story.
// Kept out of build-logic so it does not inflate the "after" line count.
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "demo-tooling"
include(":report")
