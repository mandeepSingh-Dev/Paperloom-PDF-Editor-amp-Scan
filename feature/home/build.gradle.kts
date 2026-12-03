/**
 * Build file for `:feature:home`.
 *
 * The Home tab (P5.4): greeting header, continue-reading card, quick actions, recent files,
 * popular tools and the Create button.
 *
 * Everything shared (Compose, Hilt, navigation, allowed core modules, screenshot setup) comes from
 * the `paperloom.android.feature` convention plugin. Module rules: see `README.md` and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.feature)
}
