/**
 * Convention plugin `paperloom.jvm.library`, for pure-Kotlin modules with no Android code:
 * `core:common`, `core:model` and `core:domain` (ADR-005).
 *
 * Keeping these modules free of Android means their unit tests run on the plain JVM in
 * milliseconds and the domain layer can't accidentally depend on `Context`, files or PdfBox.
 */

import com.paperloom.buildlogic.ProjectConfig
import com.paperloom.buildlogic.configureDetekt
import com.paperloom.buildlogic.configureKotlinJvmTarget
import com.paperloom.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class JvmLibraryConventionPlugin : Plugin<Project> {

    /** Applies Kotlin/JVM with Java 17 bytecode and JUnit for tests. */
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")

            // Bytecode level only; no toolchain download, so the build uses whatever JDK runs
            // Gradle (must be 17 or newer).
            extensions.configure<JavaPluginExtension> {
                sourceCompatibility = ProjectConfig.JAVA_VERSION
                targetCompatibility = ProjectConfig.JAVA_VERSION
            }
            configureKotlinJvmTarget()
            configureDetekt()

            dependencies {
                add("testImplementation", library("junit"))
            }
        }
    }
}
