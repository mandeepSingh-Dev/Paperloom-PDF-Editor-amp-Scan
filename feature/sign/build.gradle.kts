/**
 * Build file for `:feature:sign`.
 *
 * Fill & Sign of Phase 12 (canvas `Sign`): P12.1 signature pad — draw a signature with a
 * velocity-based pen in one of three inks, save it (transparent PNG + vector strokes in
 * app-private storage, through `core:domain`'s `SignatureRepository`), keep several and pick a
 * default. Later steps add placement on a page (P12.2). `:app` opens it from the Tools hub and
 * Home's popular tools (features never depend on each other, ADR-005).
 * P12.2 (session 12B): placement — drop a saved signature on a document's page, drag, pinch or
 * corner-resize it (ratio locked), apply it to all pages, then save (flattened by default).
 *
 * Everything shared (Compose, Hilt, navigation, allowed core modules, screenshot setup) comes from
 * the `paperloom.android.feature` convention plugin. Module rules: see `README.md` and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.feature)
}
