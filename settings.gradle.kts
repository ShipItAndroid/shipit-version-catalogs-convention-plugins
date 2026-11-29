pluginManagement {
    includeBuild("build-logic")
    includeBuild("demo-tooling")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "shipit-demo"

include(":app")

// "Before": four feature modules, each with a copy-pasted android block.
include(":before:feature-home")
include(":before:feature-search")
include(":before:feature-cart")
include(":before:feature-profile")

// "After": the same four modules on the version catalog and the
// shipit.android.library convention plugin from build-logic.
include(":after:feature-home")
include(":after:feature-search")
include(":after:feature-cart")
include(":after:feature-profile")
