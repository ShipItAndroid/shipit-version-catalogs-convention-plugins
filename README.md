# Version catalogs + convention plugins: before and after

This demo has four Android library modules (`feature-home`, `feature-search`,
`feature-cart` and `feature-profile`), built two ways:

| | Modules | How they are configured |
|---|---|---|
| **Before** (`broken` flavor) | `:before:*` | Each module has its own copy-pasted `android {}` block and hard-coded dependency versions |
| **After** (`fixed` flavor) | `:after:*` | Versions are in `gradle/libs.versions.toml`. Shared setup is in one convention plugin, `shipit.android.library`, in the `build-logic` included build |

The app shows the real build configuration of the modules it was built from.
A demo-only plugin (`demo-tooling/report`) reads each module's `minSdk`,
`compileSdk`, declared `implementation` versions and build-file line count
during the build. It also reads the versions actually resolved on the app's
runtime classpath, and writes all of it to `assets/build_report.txt`. Nothing
on screen is hard-coded per flavor.

## What breaks

Copy-pasted config drifts, and the build stays green:

- `before/feature-cart` has `minSdk = 26`, while the other modules use 29.
- `before/feature-cart` declares `core-ktx:1.15.0`, while the others declare 1.17.0.
- `before/feature-profile` declares `lifecycle-runtime-ktx:2.8.7`, while the others declare 2.9.4.

The broken app reports **3 settings that disagree across 4 modules**.

It also shows the version that actually ended up in the APK. Gradle selects the
highest requested version by default (docs.gradle.org, "Graph resolution"), so
core-ktx resolves to 1.18.0, a version no module declared. Other dependencies
pull it in.

Drift can also break the build. developer.android.com/build/manage-manifests
says a library whose `minSdk` is higher than the app's causes a manifest merge
error. To reproduce it, set `minSdk = 31` in `before/feature-cart/build.gradle.kts`
and run `./gradlew assembleBrokenDebug`:

```
Manifest merger failed : uses-sdk:minSdkVersion 29 cannot be smaller than
version 31 declared in library [:before:feature-cart] ...
```

Set it back to 26 afterwards.

## The fix

- `gradle/libs.versions.toml` holds the SDK levels and library versions. Gradle
  imports a catalog with this name in `gradle/` automatically.
- `build-logic/` is an included build (`pluginManagement { includeBuild("build-logic") }`).
  It contains `AndroidLibraryConventionPlugin`, which applies `com.android.library`,
  sets `compileSdk`, `minSdk`, Java 17, build types, test and lint options, and
  adds the shared dependencies. It reads values through `VersionCatalogsExtension`.
- Each `after/feature-*/build.gradle.kts` is 7 lines: the plugin id and a namespace.

The fixed app reports **0 settings that disagree**.

## Size, measured (see `measurements.json`)

| | Lines |
|---|---|
| Before: 4 module build files | 4 × 38 = 152 |
| After: 4 module build files | 4 × 7 = 28 |
| After: shared files (catalog + build-logic) | 153 |
| Per-file diff, before → after | +2 / −33 |

At four modules the after layout is **larger** in total (181 vs 152). The gain
is per module (38 → 7 lines) and a single place to change each value. From
five modules up, the after layout is also smaller in total. That follows from
the counts above. `bash scripts/config-size.sh` prints the counts in a terminal.

## Run it

```
./gradlew assembleBrokenDebug assembleFixedDebug
adb install -r app/build/outputs/apk/broken/debug/app-broken-debug.apk
adb install -r app/build/outputs/apk/fixed/debug/app-fixed-debug.apk
```

The app ids are `dev.shipit.versioncatalogsconventionplugi.broken` and
`dev.shipit.versioncatalogsconventionplugi.fixed`. Use the **SDK levels**,
**Libraries** and **Line count** buttons to switch views.

## Layout

```
gradle/libs.versions.toml            version catalog (shared)
build-logic/                         included build with the convention plugin
before/feature-*/build.gradle.kts    copy-pasted config (broken flavor)
after/feature-*/build.gradle.kts     plugin + namespace only (fixed flavor)
demo-tooling/                        demo-only build report, not part of the story
app/                                 Compose app that shows the report
```

Toolchain: Gradle 9.9.1 wrapper, AGP 9.5.2 with built-in Kotlin, compileSdk and
targetSdk 37.
