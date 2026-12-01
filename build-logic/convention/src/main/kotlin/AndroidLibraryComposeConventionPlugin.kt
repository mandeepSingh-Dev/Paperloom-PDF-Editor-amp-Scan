/**
 * Convention plugin `paperloom.android.library.compose`, for Android library modules that
 * contain Compose UI (`core:ui` and, through the feature plugin, every `feature:*` module).
 *
 * Applies `paperloom.android.library`, the Compose compiler plugin, enables the `compose` build
 * feature and adds the baseline Compose dependencies (BOM, UI, Material 3, previews), so every
 * UI module uses the same Compose versions.
 */

import com.android.build.api.dsl.LibraryExtension
import com.paperloom.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryComposeConventionPlugin : Plugin<Project> {

    /** Enables Compose for a library module and adds the shared Compose dependencies. */
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("paperloom.android.library")
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            extensions.configure<LibraryExtension> {
                buildFeatures {
                    compose = true
                }
            }

            dependencies {
                // The BOM pins all androidx.compose artifact versions, so the entries below
                // carry no versions of their own.
                val bom = library("androidx-compose-bom")
                add("implementation", platform(bom))
                add("implementation", library("androidx-compose-ui"))
                add("implementation", library("androidx-compose-ui-graphics"))
                add("implementation", library("androidx-compose-material3"))
                add("implementation", library("androidx-compose-ui-tooling-preview"))
                add("debugImplementation", library("androidx-compose-ui-tooling"))

                add("androidTestImplementation", platform(bom))
                add("androidTestImplementation", library("androidx-compose-ui-test-junit4"))
                add("debugImplementation", library("androidx-compose-ui-test-manifest"))
            }
        }
    }
}
