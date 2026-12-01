/**
 * Build file for `:core:ui`.
 *
 * Design system: theme tokens, motion system (debounced clicks, press scale, animated mesh gradient, transitions), reusable components, `ErrorView`/`EmptyView` and `UiMessage` rendering (Phase 3, ADR-009).
 *
 * Shared configuration (SDK levels, Java 17, namespace, test setup) comes from the
 * `paperloom.android.library.compose` convention plugin in `build-logic`; this file only lists dependencies.
 * Module rules: see `README.md` in this folder and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.library.compose)
}

dependencies {
    api(projects.core.common)
    api(projects.core.model)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // Coil loads cached page thumbnails into Compose images (FileRow, FileCard, ToolTile).
    implementation(libs.coil.compose)
}
