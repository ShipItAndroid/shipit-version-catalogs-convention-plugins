package dev.shipit.demo

import android.content.Context

/**
 * The build configuration of the feature modules this APK was built
 * from, as recorded by the shipit.build-report plugin at build time.
 * Nothing here is hard-coded per flavor: it is read from
 * assets/build_report.txt, which Gradle generates from the real
 * module configuration.
 */
data class ModuleInfo(
    val path: String,
    val minSdk: Int,
    val compileSdk: Int,
    val buildFileLines: Int,
) {
    val shortName: String
        get() = path.substringAfterLast(':')
}

data class SharedFile(
    val path: String,
    val lines: Int,
)

data class LibraryRow(
    val library: String,
    val declaredByModule: Map<String, String>,
    val resolved: String?,
) {
    val drifted: Boolean
        get() = declaredByModule.values.toSet().size > 1
}

data class BuildReport(
    val modules: List<ModuleInfo>,
    val libraries: List<LibraryRow>,
    val sharedFiles: List<SharedFile>,
) {
    val minSdkDrifted: Boolean
        get() = modules.map { it.minSdk }.toSet().size > 1

    val compileSdkDrifted: Boolean
        get() = modules.map { it.compileSdk }.toSet().size > 1

    val driftCount: Int
        get() {
            val sdkDrift = listOf(minSdkDrifted, compileSdkDrifted)
                .count { it }
            return sdkDrift + libraries.count { it.drifted }
        }

    val moduleLines: Int
        get() = modules.sumOf { it.buildFileLines }

    val sharedLines: Int
        get() = sharedFiles.sumOf { it.lines }

    companion object {
        private const val ASSET = "build_report.txt"

        fun load(context: Context): BuildReport {
            val text = context.assets
                .open(ASSET)
                .bufferedReader()
                .use { it.readText() }
            return parse(text)
        }

        fun parse(text: String): BuildReport {
            val modules = mutableListOf<ModuleInfo>()
            val shared = mutableListOf<SharedFile>()
            val declared = linkedMapOf<String, MutableMap<String, String>>()
            val resolved = mutableMapOf<String, String>()

            text.lineSequence()
                .filter { it.isNotBlank() }
                .map { it.split('|') }
                .forEach { parts ->
                    when (parts[0]) {
                        "module" -> {
                            modules += ModuleInfo(
                                path = parts[1],
                                minSdk = parts[2].toInt(),
                                compileSdk = parts[3].toInt(),
                                buildFileLines = parts[4].toInt(),
                            )
                        }
                        "declared" -> {
                            val byModule = declared.getOrPut(parts[2]) {
                                linkedMapOf()
                            }
                            byModule[parts[1]] = parts[3]
                        }
                        "resolved" -> {
                            resolved[parts[1]] = parts[2]
                        }
                        "shared" -> {
                            shared += SharedFile(parts[1], parts[2].toInt())
                        }
                    }
                }

            val libraries = declared.map { (library, byModule) ->
                LibraryRow(library, byModule, resolved[library])
            }
            return BuildReport(modules, libraries, shared)
        }
    }
}
