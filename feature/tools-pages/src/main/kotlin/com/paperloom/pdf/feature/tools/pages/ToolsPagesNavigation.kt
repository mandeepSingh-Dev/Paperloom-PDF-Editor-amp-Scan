/**
 * Navigation entries of the page tools (`feature:tools-pages`, session 8A; conventions from P2.3).
 *
 * Each Phase 8 tool replaces the generic configure step of the tool framework with its own
 * screen: [MergeRoute] (P8.1), [ExtractRoute] (P8.4), [SplitRoute] (P8.3, session 8B) and
 * [OrganizeRoute] (P8.2, session 8C; the organizer is the whole configure step, Save starts it). `:app`
 * opens them through [navigateToPagesTool] when the picker hands over files (falling back to the
 * generic configure screen of `feature:tools` for other tools) and decides where each screen leads:
 * `onStart` → Processing with the screen's `ToolOptions`, "Add files" → the picker. Only tool keys
 * and URI strings travel in routes, never bytes (CLAUDE.md).
 */
package com.paperloom.pdf.feature.tools.pages

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.feature.tools.pages.extract.ExtractScreen
import com.paperloom.pdf.feature.tools.pages.merge.MergeScreen
import com.paperloom.pdf.feature.tools.pages.organize.OrganizeScreen
import com.paperloom.pdf.feature.tools.pages.split.SplitScreen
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
 * The Extract pages configure screen (P8.4).
 *
 * @property documentUri the picked PDF (`PdfDocumentRef.uri`). Never logged.
 */
@Serializable
data class ExtractRoute(val documentUri: String) {
    /** Hides the URI (ADR-007). */
    override fun toString(): String = "ExtractRoute(<redacted>)"
}

/**
 * The Split configure screen (P8.3).
 *
 * @property documentUri the picked PDF (`PdfDocumentRef.uri`). Never logged.
 */
@Serializable
data class SplitRoute(val documentUri: String) {
    /** Hides the URI (ADR-007). */
    override fun toString(): String = "SplitRoute(<redacted>)"
}

/**
 * The Page organizer (P8.2).
 *
 * @property documentUri the picked PDF (`PdfDocumentRef.uri`). Never logged.
 */
@Serializable
data class OrganizeRoute(val documentUri: String) {
    /** Hides the URI (ADR-007). */
    override fun toString(): String = "OrganizeRoute(<redacted>)"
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

    // Single-file tools take the first file (the picker hands over exactly one).
    ToolId.ExtractPages -> files.firstOrNull()?.let { navigate(ExtractRoute(it.uri)) } != null

    ToolId.Split -> files.firstOrNull()?.let { navigate(SplitRoute(it.uri)) } != null

    ToolId.Organize -> files.firstOrNull()?.let { navigate(OrganizeRoute(it.uri)) } != null

    ToolId.Crop, ToolId.Resize ->
        files.firstOrNull()?.let { navigate(PageSizingRoute(tool.key, it.uri)) } != null

    ToolId.HeaderFooter, ToolId.Metadata, ToolId.Bookmarks ->
        files.firstOrNull()?.let { navigate(DocumentEditRoute(tool.key, it.uri)) } != null

    else -> false
}

/**
 * Removes this module's configure screen of a finished or abandoned flow that wasn't opened from
 * the picker (the picker case is handled by `feature:tools` `popToolFlow`).
 *
 * @return true if a screen was removed.
 */
fun NavController.popPagesToolFlow(): Boolean =
    popBackStack<MergeRoute>(inclusive = true) ||
        popBackStack<ExtractRoute>(inclusive = true) ||
        popBackStack<SplitRoute>(inclusive = true) ||
        popBackStack<OrganizeRoute>(inclusive = true) ||
        popBackStack<PageSizingRoute>(inclusive = true) ||
        popBackStack<DocumentEditRoute>(inclusive = true)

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

/**
 * Adds the Extract pages destination (slides like every stack screen; draws edge to edge).
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool (back to the picker).
 * @param onStart the CTA: `:app` starts Processing with the file and the chosen
 *   [ToolOptions.Extract].
 */
fun NavGraphBuilder.extractScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<ExtractRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        ExtractScreen(onBack = onBack, onStart = onStart)
    }
}

/**
 * Adds the Split destination (slides like every stack screen; draws edge to edge).
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool (back to the picker).
 * @param onStart the CTA: `:app` starts Processing with the file and the chosen
 *   [ToolOptions.Split].
 */
fun NavGraphBuilder.splitScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<SplitRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        SplitScreen(onBack = onBack, onStart = onStart)
    }
}

/**
 * Adds the Page organizer destination (slides like every stack screen; draws edge to edge).
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool (back to the picker); the screen asks first if there are
 *   unsaved changes.
 * @param onStart Save: `:app` starts Processing with the file and the finished
 *   [ToolOptions.Organize] or [ToolOptions.InsertPages].
 * @param rememberScan app-provided one-page scanner launcher factory.
 */
fun NavGraphBuilder.organizeScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    rememberScan: @Composable ((List<String>?) -> Unit) -> (() -> Unit)
) {
    composable<OrganizeRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        OrganizeScreen(onBack = onBack, onStart = onStart, rememberScan = rememberScan)
    }
}
