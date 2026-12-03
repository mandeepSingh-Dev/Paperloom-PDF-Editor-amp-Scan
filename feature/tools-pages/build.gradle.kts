/**
 * Build file for `:feature:tools-pages`.
 *
 * The page-structure tools of Phase 8: Merge (P8.1, session 8A), Extract pages and Split (8B) and
 * the Page organizer (8C). Each tool's own configure screen lives here; the shared steps (file
 * picker, Processing, Result, Save as) stay in `:feature:tools`, and `:app` chains them (features
 * never depend on each other, ADR-005). The actual PDF work runs in the tools' `ToolProcessor`s
 * in `:core:pdf`, started through `ToolJobRepository` with the screen's `ToolOptions`.
 *
 * Everything shared (Compose, Hilt, navigation, allowed core modules, screenshot setup) comes from
 * the `paperloom.android.feature` convention plugin. Module rules: see `README.md` and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.feature)
}
