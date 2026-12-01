/**
 * Convention plugin `paperloom.hilt`: adds Hilt dependency injection to an Android module.
 *
 * Applies KSP (Kotlin Symbol Processing, which runs Hilt's annotation processor) and the Hilt
 * Gradle plugin, then adds the Hilt runtime and compiler. Apply it to `app`, every feature (the
 * feature plugin does this automatically) and any core module that provides `@Module` bindings
 * (`core:data`, `core:pdf`, `core:work`, `core:billing`, `core:analytics`).
 *
 * Pure-Kotlin modules (`core:common`, `core:model`, `core:domain`) must not apply it: they stay
 * free of Android and Hilt so the domain layer remains framework-independent (ADR-005).
 */

import com.paperloom.buildlogic.library
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class HiltConventionPlugin : Plugin<Project> {

    /**
     * Applies KSP + Hilt and adds `hilt-android` / `hilt-compiler`.
     *
     * @throws GradleException if applied before an Android plugin, because the Hilt Gradle
     *   plugin only works on Android modules and the error it throws itself is confusing.
     */
    override fun apply(target: Project) {
        with(target) {
            val isAndroid = pluginManager.hasPlugin("com.android.application") ||
                pluginManager.hasPlugin("com.android.library")
            if (!isAndroid) {
                throw GradleException(
                    "paperloom.hilt must be applied after an Android plugin " +
                        "(paperloom.android.application / .android.library) in $path",
                )
            }

            pluginManager.apply("com.google.devtools.ksp")
            pluginManager.apply("com.google.dagger.hilt.android")

            dependencies {
                add("implementation", library("hilt-android"))
                add("ksp", library("hilt-compiler"))
            }
        }
    }
}
