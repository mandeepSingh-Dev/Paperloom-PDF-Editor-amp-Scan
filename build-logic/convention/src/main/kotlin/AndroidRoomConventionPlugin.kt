/**
 * Convention plugin `paperloom.android.room`: adds the Room database library to a module.
 *
 * Applies KSP and the Room Gradle plugin, adds the Room runtime, Kotlin extensions and
 * compiler, and exports the database schema as JSON into `<module>/schemas/`.
 *
 * Why export schemas: every released database version is kept in git, so P4.5's migration
 * tests can open the exact old schema and prove each migration works. Without them a broken
 * migration would only show up as a crash on users' phones after an update.
 *
 * Used by `core:data` (recent files, favourites, last page, signatures index, tool history).
 */

import androidx.room.gradle.RoomExtension
import com.paperloom.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidRoomConventionPlugin : Plugin<Project> {

    /** Applies KSP + Room, sets the schema export folder and adds Room dependencies. */
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.google.devtools.ksp")
            pluginManager.apply("androidx.room")

            extensions.configure<RoomExtension> {
                // Committed to git; one JSON file per database version.
                schemaDirectory("$projectDir/schemas")
            }

            dependencies {
                add("implementation", library("androidx-room-runtime"))
                add("implementation", library("androidx-room-ktx"))
                add("ksp", library("androidx-room-compiler"))
                add("testImplementation", library("androidx-room-testing"))
            }
        }
    }
}
