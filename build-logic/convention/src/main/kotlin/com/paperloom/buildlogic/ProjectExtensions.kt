/**
 * Small helpers used by the convention plugins.
 *
 * - [libs] gives typed-by-name access to the shared version catalog from inside a plugin
 *   (the generated `libs` accessor only exists in build scripts, not in plugin classes).
 * - [configureKotlinJvmTarget] keeps the Kotlin bytecode target in line with Java.
 * - [namespaceFromPath] turns a Gradle path like `:core:ui` into `com.paperloom.pdf.core.ui`.
 */
package com.paperloom.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmCompilerOptions

/** The `libs` version catalog declared in `gradle/libs.versions.toml`. */
internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

/**
 * Looks up a library alias in the catalog.
 *
 * @param alias catalog alias using dashes or dots, e.g. `"androidx-compose-bom"`.
 * @return a lazy provider of the dependency.
 * @throws NoSuchElementException if the alias isn't in the catalog, so typos fail the build
 *   immediately with a clear message instead of silently skipping a dependency.
 */
internal fun Project.library(alias: String): Provider<MinimalExternalModuleDependency> =
    libs.findLibrary(alias).orElseThrow {
        NoSuchElementException("Library alias '$alias' not found in gradle/libs.versions.toml")
    }

/**
 * Sets the Kotlin JVM bytecode target on every Kotlin compile task of this project.
 *
 * Configured on the tasks (rather than through a specific `kotlin {}` extension type) because it
 * works the same for AGP 9's built-in Kotlin support and for the plain `kotlin("jvm")` plugin.
 */
internal fun Project.configureKotlinJvmTarget() {
    tasks.withType<KotlinCompilationTask<*>>().configureEach {
        val options = compilerOptions
        if (options is KotlinJvmCompilerOptions) {
            options.jvmTarget.set(ProjectConfig.KOTLIN_JVM_TARGET)
        }
    }
}

/**
 * Derives an Android namespace from the module's Gradle path.
 *
 * Example: `:core:ui` → `com.paperloom.pdf.core.ui`, `:feature:tools-pages` →
 * `com.paperloom.pdf.feature.tools.pages`. Dashes become dots because they aren't legal in
 * package names.
 */
internal fun Project.namespaceFromPath(): String {
    val suffix = path
        .removePrefix(":")
        .replace(':', '.')
        .replace('-', '.')
    return "${ProjectConfig.BASE_NAMESPACE}.$suffix"
}
