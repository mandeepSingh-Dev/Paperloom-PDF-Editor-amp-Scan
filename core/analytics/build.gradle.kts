/**
 * Build file for `:core:analytics`.
 *
 * Crash reporting and privacy-safe analytics behind an `Analytics` interface; no-op in debug and tests (ADR-007, ADR-008).
 *
 * Shared configuration (SDK levels, Java 17, namespace, test setup) comes from the
 * `paperloom.android.library` convention plugin in `build-logic`; this file only lists dependencies.
 * Module rules: see `README.md` in this folder and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.library)
    alias(libs.plugins.paperloom.hilt)
}

dependencies {
    implementation(projects.core.common)
    api(projects.core.model)
    // Crash reporting SDK is added once the Firebase project exists (needs google-services.json).
}
