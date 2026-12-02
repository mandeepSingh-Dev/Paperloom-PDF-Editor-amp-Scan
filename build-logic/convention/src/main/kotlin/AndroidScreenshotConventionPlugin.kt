/**
 * Convention plugin `paperloom.android.screenshot`: Robolectric + Roborazzi screenshot tests for a
 * Compose library module (P2.4). Applied by `core:ui` and, through the feature plugin, every
 * `feature:*` module.
 *
 * Screenshot tests are plain local unit tests (`src/test`) that render composables on the JVM
 * with Robolectric's native graphics and save PNGs with Roborazzi; no emulator needed.
 * Tasks: `recordRoborazziDebug` writes baselines to `src/test/screenshots/`, `verifyRoborazziDebug`
 * compares against them. A plain `test` only renders (catches crashes), it doesn't compare.
 * Write tests with `captureVariants` from `core:testing`, which renders light/dark at font
 * scales 1.0 and 2.0 (CLAUDE.md). The Robolectric SDK is pinned in `core:testing`'s
 * `robolectric.properties`.
 */

import com.android.build.api.dsl.LibraryExtension
import com.paperloom.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

class AndroidScreenshotConventionPlugin : Plugin<Project> {

    /** Applies Roborazzi and adds Robolectric/Roborazzi test dependencies. */
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("paperloom.android.library.compose")
            pluginManager.apply("io.github.takahirom.roborazzi")

            extensions.configure<LibraryExtension> {
                // Robolectric needs merged resources/assets to inflate strings, fonts and themes.
                testOptions.unitTests.isIncludeAndroidResources = true
            }

            tasks.withType<Test>().configureEach {
                // Robolectric native graphics (needed for real pixels, not blank images).
                systemProperty("robolectric.graphicsMode", "NATIVE")
            }

            dependencies {
                add("testImplementation", project(":core:testing"))
                add("testImplementation", library("robolectric"))
                add("testImplementation", library("roborazzi"))
                add("testImplementation", library("roborazzi-compose"))
                add("testImplementation", library("roborazzi-junit-rule"))
                add("testImplementation", library("androidx-compose-ui-test-junit4"))
            }
        }
    }
}
