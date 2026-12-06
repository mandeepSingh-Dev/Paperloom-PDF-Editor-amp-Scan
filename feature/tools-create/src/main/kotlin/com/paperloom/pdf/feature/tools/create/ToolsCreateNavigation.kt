/**
 * Navigation entries of the create & scan tools (`feature:tools-create`, Phase 10; conventions
 * from P2.3 and the Phase 8 / 9 tool features).
 *
 * These tools take no input PDF (`Tool.minFiles = 0`), so they skip the file picker: `:app` opens
 * them through [navigateToCreateTool] from the Tools hub, Home's quick actions and Home's Create
 * sheet. Each screen hands Processing an empty file list plus its `ToolOptions` (the pictures'
 * URIs and edits travel inside the options): [ImagesToPdfRoute] (P10.1), [BlankPdfRoute] (Create
 * sheet, P10.2) and [ScanRoute] (P10.3: opens Google's document scanner, then Scan review).
 * Only small values travel in routes, never bytes or bitmaps (CLAUDE.md).
 */
package com.paperloom.pdf.feature.tools.create

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.feature.tools.create.blank.BlankPdfScreen
import com.paperloom.pdf.feature.tools.create.images.ImagesToPdfScreen
import com.paperloom.pdf.feature.tools.create.scan.ScanScreen
import kotlinx.serialization.Serializable

/** The Images to PDF screen (P10.1). Starts empty and opens the Photo Picker. */
@Serializable
data object ImagesToPdfRoute

/** The Blank PDF screen (Create sheet, P10.2). */
@Serializable
data object BlankPdfRoute

/** The Scan flow (P10.3): Google's scanner first, then Scan review. */
@Serializable
data object ScanRoute

/**
 * Opens [tool]'s screen if this module has one.
 *
 * @return true if a screen was opened; false for other tools (`:app` then opens the picker).
 */
fun NavController.navigateToCreateTool(tool: ToolId): Boolean {
    val route: Any = when (tool) {
        ToolId.ImagesToPdf -> ImagesToPdfRoute
        ToolId.BlankPdf -> BlankPdfRoute
        ToolId.Scan -> ScanRoute
        else -> return false
    }
    navigate(route) { launchSingleTop = true }
    return true
}

/**
 * Removes this module's screen of a finished flow, so Back on the Result returns to where the tool
 * was opened.
 *
 * @return true if a screen was removed.
 */
fun NavController.popCreateToolFlow(): Boolean =
    popBackStack<ImagesToPdfRoute>(inclusive = true) ||
        popBackStack<BlankPdfRoute>(inclusive = true) ||
        popBackStack<ScanRoute>(inclusive = true)

/**
 * Adds the Images to PDF destination (slides like every stack screen; draws edge to edge).
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool.
 * @param onStart "Create PDF": `:app` starts Processing with no files and the
 *   [ToolOptions.ImagesToPdf].
 */
fun NavGraphBuilder.imagesToPdfScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<ImagesToPdfRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        ImagesToPdfScreen(onBack = onBack, onStart = onStart)
    }
}

/**
 * Adds the Blank PDF destination.
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool.
 * @param onStart "Create": `:app` starts Processing with the [ToolOptions.BlankPdf].
 */
fun NavGraphBuilder.blankPdfScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit
) {
    composable<BlankPdfRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        BlankPdfScreen(onBack = onBack, onStart = onStart)
    }
}

/**
 * Adds the Scan destination (scanner, then Scan review).
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool (scanner cancelled before any page, or a discarded scan).
 * @param onStart Done on Scan review: `:app` starts Processing with the [ToolOptions.Scan].
 * @param onOcrLocked opens Pro plans when searchable output is locked.
 * @param onOpenImagesToPdf "Use photos instead" when the scanner is unavailable (E60): `:app`
 *   replaces this screen with Images to PDF.
 */
fun NavGraphBuilder.scanScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    onOpenImagesToPdf: () -> Unit,
    onOcrLocked: () -> Unit = {}
) {
    composable<ScanRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        ScanScreen(
            onBack = onBack,
            onStart = onStart,
            onOpenImagesToPdf = onOpenImagesToPdf,
            onOcrLocked = onOcrLocked
        )
    }
}
