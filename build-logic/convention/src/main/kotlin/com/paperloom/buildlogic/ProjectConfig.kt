/**
 * Single source of truth for project-wide build constants.
 *
 * Every convention plugin reads SDK levels and the Java/Kotlin bytecode target from here, so
 * changing a value (for example raising `MIN_SDK`) is a one-line edit. Decisions behind these
 * values are recorded in `docs/decisions/ADR-003-sdk-and-toolchain.md`.
 */
package com.paperloom.buildlogic

import org.gradle.api.JavaVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/** Build constants shared by all Paperloom modules. */
object ProjectConfig {

    /** Android API level the app and libraries compile against. */
    const val COMPILE_SDK = 37

    /** Oldest Android version supported (28 = Android 9). See ADR-003. */
    const val MIN_SDK = 28

    /** Android API level whose behaviour changes the app opts in to. */
    const val TARGET_SDK = 37

    /** Java language level and bytecode target for Java sources and AGP's compile options. */
    val JAVA_VERSION: JavaVersion = JavaVersion.VERSION_17

    /** Kotlin bytecode target; must match [JAVA_VERSION] or Gradle reports a JVM-target mismatch. */
    val KOTLIN_JVM_TARGET: JvmTarget = JvmTarget.JVM_17

    /** Base package; library namespaces are derived from it (e.g. `com.paperloom.pdf.core.ui`). */
    const val BASE_NAMESPACE = "com.paperloom.pdf"

    /** Instrumentation test runner used by every Android module. */
    const val TEST_RUNNER = "androidx.test.runner.AndroidJUnitRunner"
}
