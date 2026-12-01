/**
 * Build file for `:core:data`.
 *
 * Repository implementations for files and persistence: MediaStore / All files access and Storage Access Framework (ADR-002), Room, DataStore (Phase 4).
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
