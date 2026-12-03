/**
 * Navigation entries of the tool framework (`feature:tools`, P7.3 / P7.4; conventions from P2.3).
 *
 * The four-step flow is pick → configure → process → result. This file owns the first two:
 * - [ToolPickerRoute]: the file picker, driven by the tool's rules (P7.3).
 * - [ToolConfigureRoute]: the generic configure screen on `ToolScaffold` (P7.4), used by tools
 *   without options and as the stand-in until a tool's own screen exists.
 *
 * `:app` adds both destinations and decides where each step leads (features never navigate to each
 * other, ADR-005): picker → `onFilesPicked` → configure (later: the tool feature's own configure
 * route); configure → `onStart` → Processing (P7.5). Only tool keys and URI strings travel in routes,
 * never bytes (CLAUDE.md).
 */
package com.paperloom.pdf.feature.tools

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.feature.tools.configure.ToolConfigureScreen
import com.paperloom.pdf.feature.tools.picker.FilePickerScreen
import kotlinx.serialization.Serializable

/**
 * The file picker for one tool.
 *
 * @property toolKey `ToolId.key` of the tool, e.g. `merge`.
 * @property preselectedUris files to start with already selected (e.g. when "Change" on a
 *   configure screen opens a fresh picker); usually empty. Never logged (ADR-007).
 */
@Serializable
data class ToolPickerRoute(val toolKey: String, val preselectedUris: List<String> = emptyList()) {
    /** Hides the URIs (ADR-007). */
    override fun toString(): String = "ToolPickerRoute($toolKey, ${preselectedUris.size} files)"
}

/**
 * The generic configure screen of one tool.
 *
 * @property toolKey `ToolId.key` of the tool.
 * @property documentUris the picked PDFs in the user's order (`PdfDocumentRef.uri`). Never logged.
 */
@Serializable
data class ToolConfigureRoute(val toolKey: String, val documentUris: List<String>) {
    /** Hides the URIs (ADR-007). */
    override fun toString(): String = "ToolConfigureRoute($toolKey, ${documentUris.size} files)"
}

/** Pushes the file picker for [tool], optionally with [preselected] files already ticked. */
fun NavController.navigateToToolPicker(tool: ToolId, preselected: List<PdfDocumentRef> = emptyList()) {
    navigate(ToolPickerRoute(tool.key, preselected.map { it.uri })) { launchSingleTop = true }
}

/** Pushes the generic configure screen for [tool] with [files] (in order). */
fun NavController.navigateToToolConfigure(tool: ToolId, files: List<PdfDocumentRef>) {
    navigate(ToolConfigureRoute(tool.key, files.map { it.uri }))
}

/**
 * "Change" on a configure screen: goes back to the picker that led here (keeping its selection),
 * or, when the screen was opened without one (e.g. a tool started from a file's actions sheet),
 * replaces the configure screen with a fresh picker that has [current] preselected.
 */
fun NavController.returnToToolPicker(tool: ToolId, current: List<PdfDocumentRef>) {
    val popped = popBackStack<ToolPickerRoute>(inclusive = false)
    if (!popped) {
        popBackStack()
        navigateToToolPicker(tool, current)
    }
}

/**
 * Adds the file picker destination (slides like every stack screen; draws edge to edge).
 *
 * @param motion the theme's motion values.
 * @param onClose the ✕ button / system back: leaves the picker.
 * @param onFilesPicked the user picked files for a tool (one tap in single select, "Next" in
 *   multi select). `:app` opens the tool's configure step.
 */
fun NavGraphBuilder.toolPickerScreen(
    motion: PaperloomMotion,
    onClose: () -> Unit,
    onFilesPicked: (ToolId, List<PdfDocumentRef>) -> Unit
) {
    composable<ToolPickerRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        FilePickerScreen(onClose = onClose, onFilesPicked = onFilesPicked)
    }
}

/**
 * Adds the generic configure destination.
 *
 * @param motion the theme's motion values.
 * @param onBack leaves the tool.
 * @param onChangeFiles "Change" on the file card; normally [returnToToolPicker].
 * @param onStart the CTA on a built tool: `:app` starts Processing (P7.5). Unbuilt tools never
 *   call it (the screen says "comes in a later update").
 */
fun NavGraphBuilder.toolConfigureScreen(
    motion: PaperloomMotion,
    onBack: () -> Unit,
    onChangeFiles: (ToolId, List<PdfDocumentRef>) -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>) -> Unit
) {
    composable<ToolConfigureRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        ToolConfigureScreen(onBack = onBack, onChangeFiles = onChangeFiles, onStart = onStart)
    }
}
