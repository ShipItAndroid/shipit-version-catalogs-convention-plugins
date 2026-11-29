import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType

class AndroidLibraryConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            val libs = extensions
                .getByType<VersionCatalogsExtension>()
                .named("libs")
            extensions.configure<LibraryExtension> {
                configureSdk(libs)
                configureShared()
            }
            addDefaultDependencies(libs)
        }
    }

    private fun LibraryExtension.configureSdk(libs: VersionCatalog) {
        compileSdk = libs.sdkVersion("compileSdk")
        defaultConfig {
            minSdk = libs.sdkVersion("minSdk")
        }
    }

    private fun LibraryExtension.configureShared() {
        buildTypes {
            release {
                isMinifyEnabled = false
            }
        }
        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
        testOptions {
            unitTests.isReturnDefaultValues = true
        }
        lint {
            abortOnError = true
            warningsAsErrors = false
        }
    }

    private fun Project.addDefaultDependencies(libs: VersionCatalog) {
        dependencies {
            add("implementation", libs.lib("androidx-core-ktx"))
            add(
                "implementation",
                libs.lib("androidx-lifecycle-runtime-ktx"),
            )
            add("testImplementation", libs.lib("junit"))
        }
    }

    private fun VersionCatalog.sdkVersion(alias: String): Int {
        val version = findVersion(alias).get()
        return version.requiredVersion.toInt()
    }

    private fun VersionCatalog.lib(alias: String) =
        findLibrary(alias).get()
}
