/**
 * Convention plugin `paperloom.android.application.compose`, applied by `:app` together with
 * `paperloom.android.application`.
 *
 * Turns on Jetpack Compose for the app module: applies the Kotlin Compose compiler plugin and
 * enables the `compose` build feature. Compose library dependencies are declared in
 * `app/build.gradle.kts` so the app keeps explicit control over what it ships.
 */

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationComposeConventionPlugin : Plugin<Project> {

    /** Applies the Compose compiler plugin and enables Compose for the application module. */
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            extensions.configure<ApplicationExtension> {
                buildFeatures {
                    compose = true
                }
            }
        }
    }
}
