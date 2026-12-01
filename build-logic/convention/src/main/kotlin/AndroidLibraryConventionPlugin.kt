/**
 * Convention plugin `paperloom.android.library`, applied by every Android library module
 * (`core:ui`, `core:data`, `core:pdf`, `core:work`, `core:billing`, `core:analytics`,
 * `core:testing`, and through the feature plugin, every `feature:*` module).
 *
 * Sets compile/min SDK, Java 17, the Kotlin JVM target, the test runner, a namespace derived
 * from the module path, and JUnit for local unit tests. A module's own build file then only
 * needs its plugins block and its dependencies.
 */

import com.android.build.api.dsl.LibraryExtension
import com.paperloom.buildlogic.ProjectConfig
import com.paperloom.buildlogic.configureKotlinJvmTarget
import com.paperloom.buildlogic.library
import com.paperloom.buildlogic.namespaceFromPath
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {

    /** Applies the Android library plugin and Paperloom's shared library defaults. */
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")

            extensions.configure<LibraryExtension> {
                // Modules may still override this in their own build file if ever needed.
                namespace = namespaceFromPath()
                compileSdk = ProjectConfig.COMPILE_SDK
                defaultConfig {
                    minSdk = ProjectConfig.MIN_SDK
                    testInstrumentationRunner = ProjectConfig.TEST_RUNNER
                }
                compileOptions {
                    sourceCompatibility = ProjectConfig.JAVA_VERSION
                    targetCompatibility = ProjectConfig.JAVA_VERSION
                }
            }
            configureKotlinJvmTarget()

            dependencies {
                add("testImplementation", library("junit"))
            }
        }
    }
}
