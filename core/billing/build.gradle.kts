/**
 * Build file for `:core:billing`.
 *
 * Google Play Billing wrapper and `EntitlementRepository` (P13.4).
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
    implementation(projects.core.domain)
    // Play Billing library is added in P13.4.
}
