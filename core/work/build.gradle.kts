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
    alias(libs.plugins.paperloom.hilt)
}

dependencies {
    implementation(projects.core.domain)
    implementation(libs.androidx.work.runtime.ktx)
    // Lets workers receive @Inject dependencies (@HiltWorker); configured in P7.5.
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
}
