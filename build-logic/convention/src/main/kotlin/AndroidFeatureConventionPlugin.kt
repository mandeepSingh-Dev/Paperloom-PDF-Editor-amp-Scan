/**
 * Convention plugin `paperloom.android.feature`, applied by every `feature:*` module.
 *
 * A feature is a Compose library module that may depend only on the shared core layers
 * (ADR-005): `core:ui`, `core:domain`, `core:model` and `core:common`. This plugin adds exactly
 * those dependencies, so feature build files never need to list them and never reach into
 * `core:data`, `core:pdf` or another feature by accident.
 *
 * Hilt, ViewModel and Navigation dependencies are added to this plugin in P1.2.
 */

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.project

class AndroidFeatureConventionPlugin : Plugin<Project> {

    /** Configures a feature module: Compose library + the allowed core dependencies. */
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("paperloom.android.library.compose")

            dependencies {
                add("implementation", project(":core:ui"))
                add("implementation", project(":core:domain"))
                add("implementation", project(":core:model"))
                add("implementation", project(":core:common"))
                add("testImplementation", project(":core:testing"))
            }
        }
    }
}
