/**
 * Convention plugin `paperloom.android.feature`, applied by every `feature:*` module.
 *
 * A feature is a Compose library module that may depend only on the shared core layers
 * (ADR-005): `core:ui`, `core:domain`, `core:model` and `core:common`. This plugin adds exactly
 * those dependencies, so feature build files never need to list them and never reach into
 * `core:data`, `core:pdf` or another feature by accident.
 *
 * It also sets up everything a screen needs: Hilt (via `paperloom.hilt`) for `@HiltViewModel`,
 * lifecycle-aware state collection, type-safe Navigation Compose routes (which are
 * `@Serializable` classes, hence the serialization plugin), coroutines, and Robolectric/Roborazzi
 * screenshot tests (`paperloom.android.screenshot`, which also adds `core:testing` to tests).
 */

import com.paperloom.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.project
import org.gradle.kotlin.dsl.withType

class AndroidFeatureConventionPlugin : Plugin<Project> {

    /** Configures a feature module: Compose library + Hilt + navigation + allowed core deps. */
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("paperloom.android.library.compose")
            pluginManager.apply("paperloom.android.screenshot")
            pluginManager.apply("paperloom.hilt")
            pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

            // Owner rule (2026-12-02): no new tests. Gradle 9 fails a test task that finds no
            // tests although test inputs exist (the screenshot plugin adds them), so a feature
            // without tests must not break `./gradlew test`.
            tasks.withType<Test>().configureEach { failOnNoDiscoveredTests.set(false) }

            dependencies {
                add("implementation", project(":core:ui"))
                add("implementation", project(":core:domain"))
                add("implementation", project(":core:model"))
                add("implementation", project(":core:common"))

                add("implementation", library("androidx-lifecycle-runtime-compose"))
                add("implementation", library("androidx-lifecycle-viewmodel-compose"))
                add("implementation", library("androidx-hilt-lifecycle-viewmodel-compose"))
                add("implementation", library("androidx-hilt-navigation-compose"))
                add("implementation", library("androidx-navigation-compose"))
                add("implementation", library("kotlinx-serialization-json"))
            }
        }
    }
}
