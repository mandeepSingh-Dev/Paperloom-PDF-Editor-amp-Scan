/**
 * Navigation entries of the tool framework (`feature:tools`, P7.3–P7.7; conventions from P2.3).
 *
 * The four-step flow is pick → configure → process → result:
 * - [ToolPickerRoute]: the file picker, driven by the tool's rules (P7.3).
 * - [ToolConfigureRoute]: the generic configure screen on `ToolScaffold` (P7.4), used by tools
 *   without options and as the stand-in until a tool's own screen exists.
 * - [ToolProcessingRoute]: progress of the background job and the failure path (P7.5 / P7.8).
 * - [ToolResultRoute]: the outputs with Open / Share / Save as / Print / Delete, rename and
 *   "Continue with" (P7.6; the Save as sheet, P7.7, is part of that screen).
 *
 * `:app` adds the destinations and decides where each step leads (features never navigate to each
 * other, ADR-005): picker → `onFilesPicked` → configure (the generic one, or a tool feature's
 * own configure route such as Merge in `feature:tools-pages`, chosen by `ToolId` in `:app`);
 * configure → `onStart` → Processing (P7.5), carrying the tool's settings as encoded
 * `ToolOptions`; Processing → `onFinished` → Result (P7.6),
 * after removing the finished flow from the back stack ([popToolFlow]).
 * Only tool keys and URI strings travel in routes, never bytes (CLAUDE.md).
 */
package com.paperloom.pdf.feature.tools

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.feature.tools.configure.ToolConfigureScreen
import com.paperloom.pdf.feature.tools.picker.FilePickerScreen
import com.paperloom.pdf.feature.tools.processing.ProcessingScreen
import com.paperloom.pdf.feature.tools.result.ResultScreen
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
 * @property options the tool's settings from its own configure screen, encoded with
 *   `ToolOptions.encode` (session 8A); "" for tools without settings.
 */
@Serializable
data class ToolProcessingRoute(val toolKey: String, val documentUris: List<String>, val options: String = "") {
    /** Hides the URIs (ADR-007). */
    override fun toString(): String = "ToolProcessingRoute($toolKey, ${documentUris.size} files)"
}

/**
 * The Result screen of one finished run (P7.6).
 *
 * @property toolKey `ToolId.key` of the tool that ran.
 * @property inputUris the files it started from, in order (for "Replace original" and the size
 *   line). Never logged.
 * @property outputUris its outputs (`file://` refs in the app's output folder), in order. Never logged.
 */
@Serializable
data class ToolResultRoute(val toolKey: String, val inputUris: List<String>, val outputUris: List<String>) {
    /** Hides the URIs (ADR-007). */
    override fun toString(): String = "ToolResultRoute($toolKey, ${inputUris.size} in, ${outputUris.size} out)"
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
 * Pushes the Processing screen, which starts [tool] on [files] in the background (P7.5), with the
 * settings from the tool's configure screen ([options], session 8A).
 */
fun NavController.navigateToToolProcessing(
    tool: ToolId,
    files: List<PdfDocumentRef>,
    options: ToolOptions = ToolOptions.None
) {
    navigate(ToolProcessingRoute(tool.key, files.map { it.uri }, ToolOptions.encode(options))) {
        launchSingleTop = true
    }
}

/**
 * Pushes the Result screen for a finished run of [tool] (P7.6). Call [popToolFlow] first so Back
 * from the result returns to where the tool was opened, not to Processing.
 */
fun NavController.navigateToToolResult(tool: ToolId, inputs: List<PdfDocumentRef>, outputs: List<PdfDocumentRef>) {
    navigate(ToolResultRoute(tool.key, inputs.map { it.uri }, outputs.map { it.uri })) { launchSingleTop = true }
}

/**
 * Removes the whole tool flow (picker, configure, Processing) from the back stack, e.g. before
 * showing a finished result, so Back from there returns to where the tool was opened. A flow
 * opened without the picker is removed from its generic configure screen.
 *
 * @return true if something was removed; false when the flow had neither a picker nor the generic
 *   configure screen (a tool feature's own configure route, session 8A): `:app` then removes that
 *   route itself.
 */
fun NavController.popToolFlow(): Boolean =
    popBackStack<ToolPickerRoute>(inclusive = true) || popBackStack<ToolConfigureRoute>(inclusive = true)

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
 * @param onFinished the job succeeded: `:app` shows the result (P7.6). Gets the tool, the run's
 *   inputs (from the route) and its outputs.
 * @param onLeave cancelled, or closed after a failure: normally back to configure.
 * @param onChangeFiles "Choose another file" on a failure: back to the picker.
 */
fun NavGraphBuilder.toolProcessingScreen(
    motion: PaperloomMotion,
    onFinished: (tool: ToolId, inputs: List<PdfDocumentRef>, outputs: List<PdfDocumentRef>, options: String?) -> Unit,
    onLeave: () -> Unit,
    onChangeFiles: (ToolId, List<PdfDocumentRef>) -> Unit
) {
    composable<ToolProcessingRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) { entry ->
        // The inputs come from the route itself, so ProcessingScreen's own callback stays as it was.
        val route = entry.toRoute<ToolProcessingRoute>()
        val inputs = route.documentUris.map(::PdfDocumentRef)
        ProcessingScreen(
            onFinished = { tool, outputs -> onFinished(tool, inputs, outputs, route.options) },
            onLeave = onLeave,
            onChangeFiles = onChangeFiles
        )
    }
}

/**
 * Adds the Result destination (P7.6, with the Save as sheet of P7.7): slides like every stack
 * screen, edge to edge.
 *
 * @param motion the theme's motion values.
 * @param onClose explicit close action.
 * @param onNoOutputs leaves automatically when there are no accessible outputs.
 * @param onBackToHome "Back to home": `:app` switches to the Home tab.
 * @param onOpen "Open": `:app` pushes the viewer.
 * @param onContinueWith a "Continue with" chip: `:app` opens that tool with these files (its
 *   configure step for one file, its picker with them preselected for multi-select tools).
 * @param resultAd app-owned placement after a successful tool run.
 */
fun NavGraphBuilder.toolResultScreen(
    motion: PaperloomMotion,
    onClose: () -> Unit,
    onBackToHome: () -> Unit,
    onOpen: (PdfDocumentRef) -> Unit,
    onContinueWith: (ToolId, List<PdfDocumentRef>) -> Unit,
    resultAd: @Composable () -> Unit = {},
    onNoOutputs: () -> Unit = onClose
) {
    composable<ToolResultRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        ResultScreen(
            onClose = onClose,
            onBackToHome = onBackToHome,
            onOpen = onOpen,
            onContinueWith = onContinueWith,
            resultAd = resultAd,
            onNoOutputs = onNoOutputs
        )
    }
}
