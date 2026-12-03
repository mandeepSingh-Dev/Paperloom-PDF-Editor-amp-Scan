/**
 * Build file for `:core:data`.
 *
 * Repository implementations for files and persistence: MediaStore / All files access and Storage Access Framework (ADR-002), Room, DataStore (Phase 4).
 *
 * Shared configuration (SDK levels, Java 17, namespace, test setup) comes from the
 * `paperloom.android.library` convention plugin in `build-logic`; this file only lists dependencies.
 * Hilt provides repository bindings; Room stores recents/favourites (schemas exported to `schemas/`).
 * Module rules: see `README.md` in this folder and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.library)
    alias(libs.plugins.paperloom.hilt)
    alias(libs.plugins.paperloom.android.room)
}

dependencies {
    implementation(projects.core.domain)
    implementation(libs.androidx.datastore.preferences)
    // Remembered PDF passwords are encrypted with a Keystore-held Tink key (P6.3, ADR-007).
    implementation(libs.tink.android)
    implementation(libs.kotlinx.coroutines.android)
    // FileProvider, ContextCompat, String.toUri (P4.4).
    implementation(libs.androidx.core.ktx)
}
