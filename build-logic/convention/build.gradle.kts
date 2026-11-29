plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("androidLibrary") {
            id = "shipit.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
    }
}
