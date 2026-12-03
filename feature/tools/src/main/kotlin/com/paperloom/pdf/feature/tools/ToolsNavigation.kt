/**
 * Navigation entries of the tool framework (`feature:tools`, P7.3 / P7.4; conventions from P2.3).
 *
 * The four-step flow is pick → configure → process → result. This file owns the first three:
 * - [ToolPickerRoute]: the file picker, driven by the tool's rules (P7.3).
 * - [ToolConfigureRoute]: the generic configure screen on `ToolScaffold` (P7.4), used by tools
 *   without options and as the stand-in until a tool's own screen exists.
 * - [ToolProcessingRoute]: progress of the background job and the failure path (P7.5 / P7.8).
 *
 * `:app` adds both destinations and decides where each step leads (features never navigate to each
 * other, ADR-005): picker → `onFilesPicked` → configure (later: the tool feature's own configure
 * route); configure → `onStart` → Processing (P7.5); Processing → `onFinished` → Result (P7.6).
 * Only tool keys and URI strings travel in routes, never bytes (CLAUDE.md).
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
import com.paperloom.pdf.feature.tools.processing.ProcessingScreen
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

/**
 * The Processing screen of one run. The job itself is started by the screen and its id kept in
 * saved state, so the route only says what to run.
 *
 * @property toolKey `ToolId.key` of the tool.
 * @property documentUris the input PDFs in order. Never logged.
 */
@Serializable
data class ToolProcessingRoute(val toolKey: String, val documentUris: List<String>) {
    /** Hides the URIs (ADR-007). */
    override fun toString(): String = "ToolProcessingRoute($toolKey, ${documentUris.size} files)"
}

/** Pushes the file picker for [tool], optionally with [preselected] files already ticked. */
fun NavController.navigateToToolPicker(tool: ToolId, preselected: List<PdfDocumentRef> = emptyList()) {
    navigate(ToolPickerRoute(tool.key, preselected.map { it.uri })) { launchSingleTop = true }
}

/** Pushes the generic configure screen for [tool] with [files] (in order). */
fun NavController.navigateToToolConfigure(tool: ToolId, files: List<PdfDocumentRef>) {
    navigate(ToolConfigureRoute(tool.key, files.map { it.uri }))
}

/** Pushes the Processing screen, which starts [tool] on [files] in the background (P7.5). */
fun NavController.navigateToToolProcessing(tool: ToolId, files: List<PdfDocumentRef>) {
    navigate(ToolProcessingRoute(tool.key, files.map { it.uri })) { launchSingleTop = true }
}

/**
 * Removes the whole tool flow (picker, configure, Processing) from the back stack, e.g. before
 * showing a finished result, so Back from there returns to where the tool was opened. A flow
 * opened without the picker is removed from its configure screen.
 */
fun NavController.popToolFlow() {
    if (!popBackStack<ToolPickerRoute>(inclusive = true)) popBackStack<ToolConfigureRoute>(inclusive = true)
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

/**
 * Adds the Processing destination (P7.5 / P7.8): slides like every stack screen, edge to edge.
 *
 * @param motion the theme's motion values.
 * @param onFinished the job succeeded: `:app` shows the outputs (Result, P7.6).
 * @param onLeave cancelled, or closed after a failure: normally back to configure.
 * @param onChangeFiles "Choose another file" on a failure: back to the picker.
 */
fun NavGraphBuilder.toolProcessingScreen(
    motion: PaperloomMotion,
    onFinished: (ToolId, List<PdfDocumentRef>) -> Unit,
    onLeave: () -> Unit,
    onChangeFiles: (ToolId, List<PdfDocumentRef>) -> Unit
) {
    composable<ToolProcessingRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        ProcessingScreen(onFinished = onFinished, onLeave = onLeave, onChangeFiles = onChangeFiles)
    }
}
