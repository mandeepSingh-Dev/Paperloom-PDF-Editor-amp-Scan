/**
 * Build file for `:core:common`.
 *
 * Pure-Kotlin building blocks shared by every layer: `AppResult`, `AppError`, `ErrorCode`, `UiText`, `DispatcherProvider` and the `Logger` facade (P2.1, P2.2, P1.7).
 *
 * Shared configuration (Java 17 bytecode, JUnit) comes from the
 * `paperloom.jvm.library` convention plugin in `build-logic`; this file only lists dependencies.
 * Module rules: see `README.md` in this folder and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.jvm.library)
}

dependencies {
    // Exposed as api: Flow and suspend types appear in every layer's public signatures.
    api(libs.kotlinx.coroutines.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
