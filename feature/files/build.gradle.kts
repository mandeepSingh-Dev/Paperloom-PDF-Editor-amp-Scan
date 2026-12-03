/**
 * Build file for `:feature:files`.
 *
 * The Files tab (Phase 5): library list/grid, filter chips, pull to refresh, empty and
 * permission states (P5.1); file actions sheet with share and print (P5.2); rename and delete (P5.3).
 *
 * Everything shared (Compose, Hilt, navigation, allowed core modules, screenshot setup) comes from
 * the `paperloom.android.feature` convention plugin. Module rules: see `README.md` and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.feature)
}

dependencies {
    // String.toUri() for the share intent (P5.2).
    implementation(libs.androidx.core.ktx)
}
