/**
 * Build file for `:feature:annotate`.
 *
 * The Annotate screen of Phase 11 (canvas `Annotate`): P11.3 drawing layer — pages in a zoomable
 * list with a drawing canvas over each page (Pen, Highlighter, Eraser, Shapes), a colour row, a
 * thickness slider, Undo / Redo. Later steps add text markup and objects (P11.4) and the save flow
 * (P11.6). `:app` opens it from the viewer's dock, the Files actions sheet and the Tools hub
 * (features never depend on each other, ADR-005). PDF work runs in `:core:pdf` behind
 * `core:domain` repositories.
 *
 * Everything shared (Compose, Hilt, navigation, allowed core modules, screenshot setup) comes from
 * the `paperloom.android.feature` convention plugin. Module rules: see `README.md` and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.feature)
}
