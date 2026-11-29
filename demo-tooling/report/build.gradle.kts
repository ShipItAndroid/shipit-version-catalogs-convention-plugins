plugins {
    `kotlin-dsl`
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("buildReport") {
            id = "shipit.build-report"
            implementationClass = "BuildReportPlugin"
        }
    }
}
