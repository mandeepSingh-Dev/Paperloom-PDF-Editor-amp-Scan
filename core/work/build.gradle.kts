/**
 * Build file for `:core:work`.
 *
 * Background processing for tools: `ToolWorker` on WorkManager, progress reporting and foreground notifications (P7.5).
 *
 * Shared configuration (SDK levels, Java 17, namespace, test setup) comes from the
 * `paperloom.android.library` convention plugin in `build-logic`; this file only lists dependencies.
 * Module rules: see `README.md` in this folder and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.library)
}

dependencies {
    implementation(projects.core.domain)
}
