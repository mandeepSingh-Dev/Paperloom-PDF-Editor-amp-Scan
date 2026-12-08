/**
 * Build file for `:core:work`.
 *
 * Background processing for tools (P7.5): `ToolWorker` on WorkManager (expedited, foreground with
 * the `dataSync` service type), progress notifications, the private outputs folder, the
 * `ToolJobRepository` implementation and the developer Copy PDF processor.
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
    implementation(projects.core.analytics)
    // Tool names (`ToolId.labelRes`) and step texts for notifications, shared with the screens.
    implementation(projects.core.ui)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    // Lets workers receive @Inject dependencies (@HiltWorker); the app supplies HiltWorkerFactory.
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
}
