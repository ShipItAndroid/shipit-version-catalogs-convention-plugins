import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalModuleDependency
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.io.File

/**
 * Reads the real configuration of the :before:* or :after:* feature
 * modules (whichever the flavor depends on) and writes it into the
 * APK as assets/build_report.txt, so the app can show what the build
 * actually did. Applied to :app only.
 *
 * Line format (pipe-separated):
 *   module|<path>|<minSdk>|<compileSdk>|<buildFileLines>
 *   declared|<path>|<group:name>|<version>
 *   resolved|<group:name>|<version>
 *   shared|<relative file path>|<lines>
 */
class BuildReportPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        val groups = mapOf("broken" to "before", "fixed" to "after")
        val root = project.rootProject
        val modules = root.subprojects.filter { sub ->
            groups.values.any { sub.path.startsWith(":$it:") }
        }
        modules.forEach { project.evaluationDependsOn(it.path) }

        val reports = groups.mapValues { (_, group) ->
            val lines = mutableListOf<String>()
            modules.filter { it.path.startsWith(":$group:") }
                .forEach { lines += describeModule(it) }
            sharedFiles(group).forEach { relative ->
                val file = root.file(relative)
                lines += "shared|$relative|${countLines(file)}"
            }
            lines.toList()
        }

        val components = project.extensions
            .getByType(ApplicationAndroidComponentsExtension::class.java)
        components.onVariants { variant ->
            val flavor = variant.flavorName ?: return@onVariants
            val moduleLines = reports[flavor] ?: return@onVariants
            val name = "generate${variant.name.replaceFirstChar {
                it.uppercase()
            }}BuildReport"
            val task = project.tasks.register(
                name,
                BuildReportTask::class.java,
            ) {
                staticLines.set(moduleLines)
                rootComponent.set(
                    variant.runtimeConfiguration
                        .incoming
                        .resolutionResult
                        .rootComponent,
                )
            }
            variant.sources.assets?.addGeneratedSourceDirectory(
                task,
                BuildReportTask::outputDir,
            )
        }
    }

    private fun describeModule(module: Project): List<String> {
        val android = module.extensions.getByType(LibraryExtension::class.java)
        val minSdk = android.defaultConfig.minSdk
        val compileSdk = android.compileSdk
        val buildFile = module.file("build.gradle.kts")
        val lines = mutableListOf(
            "module|${module.path}|$minSdk|$compileSdk|${countLines(buildFile)}",
        )
        module.configurations.getByName("implementation")
            .dependencies
            .filterIsInstance<ExternalModuleDependency>()
            .forEach { dep ->
                lines += "declared|${module.path}|${dep.group}:${dep.name}|${dep.version}"
            }
        return lines
    }

    private fun sharedFiles(group: String): List<String> =
        if (group == "after") {
            listOf(
                "gradle/libs.versions.toml",
                "build-logic/settings.gradle.kts",
                "build-logic/convention/build.gradle.kts",
                "build-logic/convention/src/main/kotlin/" +
                    "AndroidLibraryConventionPlugin.kt",
            )
        } else {
            emptyList()
        }

    private fun countLines(file: File): Int = file.readLines().size
}

abstract class BuildReportTask : DefaultTask() {

    @get:Input
    abstract val staticLines: ListProperty<String>

    @get:Input
    abstract val rootComponent: Property<ResolvedComponentResult>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun write() {
        val resolved = sortedSetOf<String>()
        val seen = mutableSetOf<ResolvedComponentResult>()
        val queue = ArrayDeque(listOf(rootComponent.get()))
        while (queue.isNotEmpty()) {
            val component = queue.removeFirst()
            if (!seen.add(component)) continue
            val id = component.id
            if (id is ModuleComponentIdentifier) {
                resolved += "resolved|${id.group}:${id.module}|${id.version}"
            }
            component.dependencies
                .filterIsInstance<ResolvedDependencyResult>()
                .forEach { queue.addLast(it.selected) }
        }
        val out = outputDir.get().asFile
        out.mkdirs()
        val text = (staticLines.get() + resolved).joinToString("\n")
        File(out, "build_report.txt").writeText(text + "\n")
    }
}
