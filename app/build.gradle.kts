plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("shipit.build-report")
}

android {
    namespace = "dev.shipit.demo"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.shipit.versioncatalogsconventionplugi"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    flavorDimensions += "state"
    productFlavors {
        create("broken") {
            dimension = "state"
            applicationIdSuffix = ".broken"
            resValue("string", "app_name", "Catalogs (before)")
        }
        create("fixed") {
            dimension = "state"
            applicationIdSuffix = ".fixed"
            resValue("string", "app_name", "Catalogs (after)")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.activity.compose)

    "brokenImplementation"(project(":before:feature-home"))
    "brokenImplementation"(project(":before:feature-search"))
    "brokenImplementation"(project(":before:feature-cart"))
    "brokenImplementation"(project(":before:feature-profile"))

    "fixedImplementation"(project(":after:feature-home"))
    "fixedImplementation"(project(":after:feature-search"))
    "fixedImplementation"(project(":after:feature-cart"))
    "fixedImplementation"(project(":after:feature-profile"))
}
