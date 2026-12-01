/**
 * Convention plugin `paperloom.android.application`, applied only by the `:app` module.
 *
 * Applies the Android application plugin and sets the shared defaults: compile/min/target SDK,
 * Java 17 compile options, Kotlin JVM target, the test runner, Android Lint and Detekt (P1.4). App-specific settings
 * (application id, version, build types, signing) stay in `app/build.gradle.kts`.
 */

import com.android.build.api.dsl.ApplicationExtension
import com.paperloom.buildlogic.ProjectConfig
import com.paperloom.buildlogic.configureAndroidLint
import com.paperloom.buildlogic.configureDetekt
import com.paperloom.buildlogic.configureKotlinJvmTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {

    /** Applies the Android application plugin and Paperloom's shared Android defaults. */
    override fun apply(target: Project) {
        with(target) {
            // AGP 9 compiles Kotlin itself ("built-in Kotlin"), so no separate
            // org.jetbrains.kotlin.android plugin is applied.
            pluginManager.apply("com.android.application")

            extensions.configure<ApplicationExtension> {
                compileSdk = ProjectConfig.COMPILE_SDK
                defaultConfig {
                    minSdk = ProjectConfig.MIN_SDK
                    targetSdk = ProjectConfig.TARGET_SDK
                    testInstrumentationRunner = ProjectConfig.TEST_RUNNER
                }
                compileOptions {
                    sourceCompatibility = ProjectConfig.JAVA_VERSION
                    targetCompatibility = ProjectConfig.JAVA_VERSION
                }
                // checkDependencies: `:app:lint` also analyses every module it depends on.
                lint { checkDependencies = true }
                configureAndroidLint(lint, banRawLog = true)
            }
            configureKotlinJvmTarget()
            configureDetekt()
        }
    }
}
