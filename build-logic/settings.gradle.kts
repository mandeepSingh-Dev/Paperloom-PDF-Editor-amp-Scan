/**
 * Settings for the `build-logic` included build.
 *
 * `build-logic` holds Paperloom's Gradle **convention plugins**: small plugins that apply the
 * shared Android/Kotlin configuration (SDK levels, Java version, Compose, test setup) so each
 * module's own build file stays a few lines long. It is included from the root
 * `settings.gradle.kts` via `pluginManagement { includeBuild("build-logic") }`.
 *
 * The root project's version catalog (`gradle/libs.versions.toml`) is shared here so plugin
 * and library versions are declared in exactly one place.
 */

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"
include(":convention")
