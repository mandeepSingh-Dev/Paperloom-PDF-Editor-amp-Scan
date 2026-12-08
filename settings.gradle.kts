/**
 * Root Gradle settings for Paperloom.
 *
 * - `includeBuild("build-logic")` makes the `paperloom.*` convention plugins available.
 * - The typesafe project accessors preview lets modules write `projects.core.domain`
 *   instead of the string `project(":core:domain")`, so a renamed module fails at compile time.
 * - The `include(...)` list is the module graph from ADR-005. Feature modules are added in the
 *   phase that needs them.
 */

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

// Must match [a-zA-Z][A-Za-z0-9_-]* for typesafe project accessors (no spaces or "&").
rootProject.name = "Paperloom"
include(":app")
include(":benchmark")

// Core modules (ADR-005). Pure Kotlin: common, model, domain. Android: the rest.
include(":core:common")
include(":core:model")
include(":core:domain")
include(":core:ui")
include(":core:data")
include(":core:pdf")
include(":core:work")
include(":core:billing")
include(":core:analytics")
include(":core:testing")

// Feature modules (ADR-005), added in the phase that needs them.
include(":feature:files")
include(":feature:home")
include(":feature:viewer")
include(":feature:tools")
include(":feature:tools-pages")
include(":feature:tools-security")
include(":feature:tools-create")
include(":feature:annotate")
include(":feature:sign")
