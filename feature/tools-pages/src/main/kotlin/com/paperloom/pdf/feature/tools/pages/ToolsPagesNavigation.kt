/**
 * Navigation entries of the page tools (`feature:tools-pages`, session 8A; conventions from P2.3).
 *
 * Each Phase 8 tool replaces the generic configure step of the tool framework with its own
 * screen: [MergeRoute] (P8.1) now; Extract, Split (8B) and the Page organizer (8C) follow. `:app`
 * opens them through [navigateToPagesTool] when the picker hands over files (falling back to the
 * generic configure screen of `feature:tools` for other tools) and decides where each screen leads:
 * `onStart` → Processing with the screen's `ToolOptions`, "Add files" → the picker. Only tool keys
 * and URI strings travel in routes, never bytes (CLAUDE.md).
 */
package com.paperloom.pdf.feature.tools.pages

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.feature.tools.pages.merge.MergeScreen
import kotlinx.serialization.Serializable

/**
 * The Merge configure screen (P8.1).
 *
 * @property documentUris the picked PDFs in the picker's order (`PdfDocumentRef.uri`). Never logged.
 */
@Serializable
data class MergeRoute(val documentUris: List<String>) {
    /** Hides the URIs (ADR-007). */
    override fun toString(): String = "MergeRoute(${documentUris.size} files)"
}

/**
 * Opens [tool]'s own configure screen with [files] (in order), if this module has one.
 *
 * @return true if a screen was opened; false for other tools (`:app` then opens the generic
 *   configure screen).
 */
fun NavController.navigateToPagesTool(tool: ToolId, files: List<PdfDocumentRef>): Boolean = when (tool) {
    ToolId.Merge -> {
        navigate(MergeRoute(files.map { it.uri }))
        true
    }

    // Extract pages, Split (8B) and Organize (8C) are added here as their screens are built.
    else -> false
}

/**
 * Removes this module's configure screen of a finished or abandoned flow that wasn't opened from
 * the picker (the picker case is handled by `feature:tools` `popToolFlow`).
 *
 * @return true if a screen was removed.
 */
fun NavController.popPagesToolFlow(): Boolean = popBackStack<MergeRoute>(inclusive = true)

/**
 * Adds the Merge destination (slides like every stack screen; draws edge to edge).
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool (back to the picker).
 * @param onAddFiles "Add files": `:app` opens the picker with the current files preselected, in
 *   the current order.
 * @param onStart the CTA: `:app` starts Processing with the files (in the merge order) and the
 *   chosen [ToolOptions.Merge].
 */
fun NavGraphBuilder.mergeScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onAddFiles: (ToolId, List<PdfDocumentRef>) -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<MergeRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        MergeScreen(onBack = onBack, onAddFiles = onAddFiles, onStart = onStart)
    }
}
