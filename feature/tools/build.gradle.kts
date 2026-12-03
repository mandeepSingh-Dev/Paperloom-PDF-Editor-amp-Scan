/**
 * Build file for `:feature:tools`.
 *
 * The tool framework's shared screens (Phase 7): the file picker every tool starts with (P7.3)
 * and the generic configure screen for tools without options (built on `ToolScaffold`, P7.4).
 * The Tools hub (P7.2), Processing (P7.5), Result (P7.6) and the Save as sheet (P7.7) live here
 * too.
 *
 * Everything shared (Compose, Hilt, navigation, allowed core modules, screenshot setup) comes from
 * the `paperloom.android.feature` convention plugin. Module rules: see `README.md` and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.feature)
}

dependencies {
    // String.toUri() for local output files in Save as (P7.7).
    implementation(libs.androidx.core.ktx)
}
