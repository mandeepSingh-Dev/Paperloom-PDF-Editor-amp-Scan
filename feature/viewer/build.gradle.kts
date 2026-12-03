/**
 * Build file for `:feature:viewer`.
 *
 * The PDF viewer (Phase 6, P6.1): pages in a scrolling list, pinch and double-tap zoom, page
 * indicator, fast-scroll handle, immersive bars and remembered reading position.
 *
 * Everything shared (Compose, Hilt, navigation, allowed core modules, screenshot setup) comes from
 * the `paperloom.android.feature` convention plugin. Module rules: see `README.md` and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.feature)
}
