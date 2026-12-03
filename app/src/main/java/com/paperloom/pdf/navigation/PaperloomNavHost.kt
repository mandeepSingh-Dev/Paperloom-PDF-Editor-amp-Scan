/**
 * The app's navigation graph and tab-switching rules (`:app`, navigation, P2.3).
 *
 * Home shows `HomeScreen` (P5.4) and Files shows `FilesScreen` (P5.1); the other tabs show
 * placeholders until their features arrive (Tools: Phase 7, Settings: Phase 13). Transitions come from `PaperloomTransitions` (core:ui, P3.1b): tabs
 * crossfade; screens pushed later (viewer, tools) slide in, via the per-destination overrides.
 * Debug builds also get the component gallery (P3.5) through `DebugMenuEntries` /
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.debug.DebugMenuEntries
import com.paperloom.pdf.debug.debugDestinations
import com.paperloom.pdf.feature.files.FilesScreen
import com.paperloom.pdf.feature.home.HomeScreen

/**
 * Hosts every destination. Home is the start destination.
 *
 * @param navController the app's single controller, created in `PaperloomApp`.
 * @param modifier applied to the NavHost (carries the Scaffold's insets padding).
 */
@Composable
fun PaperloomNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    val motion = PaperloomTheme.motion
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
            HomeScreen(onOpenFiles = { navController.navigateToTopLevel(TopLevelDestination.Files) })
        }
        composable<FilesRoute> { FilesScreen() }
        composable<ToolsRoute> { PlaceholderScreen(R.string.nav_tools) }
        composable<SettingsRoute> {
            // Debug builds add a "Component gallery" entry here (P3.5); release adds nothing.
            PlaceholderScreen(R.string.nav_settings) {
                DebugMenuEntries(onNavigate = { route -> navController.navigate(route) })
            }
        }
        // Debug-only routes (component gallery); a no-op in release builds.
        debugDestinations(navController, motion)
    }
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
