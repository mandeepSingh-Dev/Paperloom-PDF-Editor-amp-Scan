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
    alias(libs.plugins.paperloom.android.screenshot)
}

dependencies {
    api(projects.core.common)
    api(projects.core.model)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // api: BaseViewModel extends ViewModel, so features see the ViewModel type through core:ui.
    api(libs.androidx.lifecycle.viewmodel.compose)
    // Coil loads cached page thumbnails into Compose images (FileRow, FileCard, ToolTile).
    implementation(libs.coil.compose)
}
