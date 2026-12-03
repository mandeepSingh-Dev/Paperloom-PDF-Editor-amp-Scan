/**
 * The app's navigation graph and tab-switching rules (`:app`, navigation, P2.3).
 *
 * Home shows `HomeScreen` (P5.4) and Files shows `FilesScreen` (P5.1); the other tabs show
 * placeholders until their features arrive (Tools: Phase 7, Settings: Phase 13). Tapping a PDF in
 * Files or Home pushes the viewer (`feature:viewer`, P6.1) through the screens' `onOpenPdf`
 * callbacks. Transitions come from `PaperloomTransitions` (core:ui, P3.1b): tabs crossfade;
 * pushed screens (viewer, later tools) slide in, via the per-destination overrides.
 * The tool framework (P7.3–P7.7, `feature:tools`) adds the file picker, the generic configure
 * screen, Processing and Result; `:app` chains them: picker → configure → Processing (P7.5) →
 * Result (P7.6, with the Save as sheet of P7.7). Debug builds also get the
 * component gallery (P3.5) through `DebugMenuEntries` /
 * `debugDestinations` from `src/debug`; their `src/release` twins are empty.
 *
 * Back-stack rules:
 * - Switching tabs keeps one entry per tab and restores each tab's own back stack and scroll
 *   position (`saveState` / `restoreState`), like most Android apps.
 * - System back inside a tab pops that tab's stack; from a tab's root it goes to Home, and from
 *   Home it leaves the app.
 * - Sheets and dialogs close before the screen behind them (Material 3 sheets and dialogs handle
 *   back themselves; custom overlays must add a `BackHandler`).
 */
package com.paperloom.pdf.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.paperloom.pdf.R
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.debug.DebugMenuEntries
import com.paperloom.pdf.debug.debugDestinations
import com.paperloom.pdf.feature.files.FilesScreen
import com.paperloom.pdf.feature.home.HomeScreen
import com.paperloom.pdf.feature.tools.hub.ToolsHubRoute
import com.paperloom.pdf.feature.tools.navigateToToolConfigure
import com.paperloom.pdf.feature.tools.navigateToToolPicker
import com.paperloom.pdf.feature.tools.navigateToToolProcessing
import com.paperloom.pdf.feature.tools.navigateToToolResult
import com.paperloom.pdf.feature.tools.popToolFlow
import com.paperloom.pdf.feature.tools.returnToToolPicker
import com.paperloom.pdf.feature.tools.toolConfigureScreen
import com.paperloom.pdf.feature.tools.toolPickerScreen
import com.paperloom.pdf.feature.tools.toolProcessingScreen
import com.paperloom.pdf.feature.tools.toolResultScreen
import com.paperloom.pdf.feature.viewer.navigateToViewer
import com.paperloom.pdf.feature.viewer.viewerScreen

/**
 * Hosts every destination. Home is the start destination.
 *
 * Each destination applies [contentPadding] itself instead of the NavHost padding everything:
 * the viewer draws edge to edge (behind the status bar, no bottom bar), and per-destination
 * padding keeps the screen sliding out from jumping when the viewer comes in.
 *
 * @param navController the app's single controller, created in `PaperloomApp`.
 * @param contentPadding the Scaffold's insets + bottom-bar padding, for the tab screens.
 * @param modifier applied to the NavHost.
 */
@Composable
fun PaperloomNavHost(
    navController: NavHostController,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = { navController.popBackStack() }
) {
    val motion = PaperloomTheme.motion
    val padded = Modifier.padding(contentPadding)
    val openPdf: (PdfDocumentRef) -> Unit = { ref -> navController.navigateToViewer(ref) }
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = modifier,
        // Default = tab crossfade. Stack screens added later pass screenEnter/screenExit etc. to
        // their own composable<Route>(enterTransition = …) so pushes slide and tabs don't.
        enterTransition = { PaperloomTransitions.tabEnter(motion) },
        exitTransition = { PaperloomTransitions.tabExit(motion) },
        popEnterTransition = { PaperloomTransitions.tabEnter(motion) },
        popExitTransition = { PaperloomTransitions.tabExit(motion) }
    ) {
        composable<HomeRoute> {
            // "See all" / "Browse files" switch tabs with the usual tab back-stack rules.
            HomeScreen(
                onOpenFiles = { navController.navigateToTopLevel(TopLevelDestination.Files) },
                onOpenPdf = openPdf,
                modifier = padded
            )
        }
        composable<FilesRoute> { FilesScreen(onOpenPdf = openPdf, modifier = padded) }
        composable<ToolsRoute> { ToolsHubRoute(onOpenTool = { navController.navigateToToolPicker(it) }, modifier = padded) }
        composable<SettingsRoute> {
            // Debug builds add a "Component gallery" entry here (P3.5); release adds nothing.
            PlaceholderScreen(R.string.nav_settings, modifier = padded) {
                DebugMenuEntries(onNavigate = { route -> navController.navigate(route) })
            }
        }
        // The viewer (P6.1), pushed on top of the tab that opened it; draws edge to edge.
        viewerScreen(motion = motion, onBack = onBack)
        // Tool framework (P7.3–P7.7): pushed, edge to edge, no bottom bar.
        toolDestinations(navController, motion)
        // Debug-only routes (component gallery); a no-op in release builds.
        debugDestinations(navController, motion, contentPadding)
    }
}

/**
 * The tool flow, chained: picker → configure → Processing → Result.
 *
 * When a run finishes, the picker / configure / Processing entries are removed first
 * (`popToolFlow`), so ✕ or Back on the Result returns to where the tool was opened. "Continue with"
 * starts the next tool on top of the Result with its outputs: multi-select tools (Merge) open their
 * picker with the files preselected, the others go straight to configure.
 *
 * Hook for later steps: when a tool gets its own configure screen (Phases 8–18), choose its route
 * here by `ToolId` instead of the generic one (in `onFilesPicked` and in `onContinueWith` below).
 */
private fun NavGraphBuilder.toolDestinations(navController: NavHostController, motion: PaperloomMotion) {
    toolPickerScreen(
        motion = motion,
        onClose = { navController.popBackStack() },
        onFilesPicked = { tool, files -> navController.navigateToToolConfigure(tool, files) }
    )
    toolConfigureScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onChangeFiles = { tool, files -> navController.returnToToolPicker(tool, files) },
        onStart = { tool, files -> navController.navigateToToolProcessing(tool, files) }
    )
    toolProcessingScreen(
        motion = motion,
        onFinished = { tool, inputs, outputs ->
            navController.popToolFlow()
            navController.navigateToToolResult(tool, inputs, outputs)
        },
        onLeave = { navController.popBackStack() },
        onChangeFiles = { tool, files ->
            navController.popBackStack()
            navController.returnToToolPicker(tool, files)
        }
    )
    toolResultScreen(
        motion = motion,
        onClose = { navController.popBackStack() },
        onBackToHome = {
            navController.popBackStack()
            navController.navigateToTopLevel(TopLevelDestination.Home)
        },
        onOpen = { ref -> navController.navigateToViewer(ref) },
        onContinueWith = { tool, files ->
            if (ToolRegistry[tool].isMultiSelect) {
                navController.navigateToToolPicker(tool, files)
            } else {
                navController.navigateToToolConfigure(tool, files)
            }
        }
    )
}

/**
 * Switches to [destination] following the tab back-stack rules above. Re-selecting the current
 * tab does nothing (`launchSingleTop`).
 */
fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        // Pop to the graph's start so tabs don't pile up; save the popped tab's state.
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** True if this destination belongs to [tab] (checks nested destinations too). */
fun NavDestination?.isInTab(tab: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(tab.route::class) } == true

/**
 * Temporary tab content until the feature exists. Text only; replaced, not reused.
 *
 * @param extra optional content under the text (the debug menu on the Settings tab).
 */
@Composable
private fun PlaceholderScreen(titleRes: Int, modifier: Modifier = Modifier, extra: @Composable () -> Unit = {}) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = stringResource(R.string.placeholder_coming_soon, stringResource(titleRes)))
        extra()
    }
}
