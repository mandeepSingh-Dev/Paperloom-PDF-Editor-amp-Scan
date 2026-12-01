/**
 * Build file for `:core:domain`.
 *
 * Repository interfaces and shared use cases. Pure Kotlin so business rules are unit-tested on the JVM. Implementations live in `core:data` and `core:pdf`.
 *
 * Shared configuration (Java 17 bytecode, JUnit) comes from the
 * `paperloom.jvm.library` convention plugin in `build-logic`; this file only lists dependencies.
 * Module rules: see `README.md` in this folder and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.jvm.library)
}

dependencies {
    api(projects.core.model)
    api(projects.core.common)
}
