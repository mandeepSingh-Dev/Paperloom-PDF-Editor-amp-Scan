/**
 * Build file for the `:convention` project inside `build-logic`.
 *
 * Compiles the convention plugins in `src/main/kotlin` and registers each one under a
 * `paperloom.*` plugin id. Modules apply them through the version catalog, for example
 * `alias(libs.plugins.paperloom.android.library)`.
 *
 * The Android, Kotlin, Compose, KSP, Room and Detekt Gradle plugins are `compileOnly`: the plugins only need
 * their APIs at compile time. At runtime the real plugin versions come from the root build
 * (declared with `apply false` in the root `build.gradle.kts`), so there is a single version
 * of each plugin on the build classpath.
 */

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

group = "com.paperloom.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.room.gradlePlugin)
    compileOnly(libs.detekt.gradlePlugin)
}

tasks {
    // Fail fast if a plugin descriptor is wrong instead of at first use in a module.
    validatePlugins {
        enableStricterValidation = true
        failOnWarning = true
    }
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "paperloom.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidApplicationCompose") {
            id = "paperloom.android.application.compose"
            implementationClass = "AndroidApplicationComposeConventionPlugin"
        }
        register("androidLibrary") {
            id = "paperloom.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidLibraryCompose") {
            id = "paperloom.android.library.compose"
            implementationClass = "AndroidLibraryComposeConventionPlugin"
        }
        register("androidFeature") {
            id = "paperloom.android.feature"
            implementationClass = "AndroidFeatureConventionPlugin"
        }
        register("hilt") {
            id = "paperloom.hilt"
            implementationClass = "HiltConventionPlugin"
        }
        register("androidRoom") {
            id = "paperloom.android.room"
            implementationClass = "AndroidRoomConventionPlugin"
        }
        register("androidScreenshot") {
            id = "paperloom.android.screenshot"
            implementationClass = "AndroidScreenshotConventionPlugin"
        }
        register("jvmLibrary") {
            id = "paperloom.jvm.library"
            implementationClass = "JvmLibraryConventionPlugin"
        }
    }
}
