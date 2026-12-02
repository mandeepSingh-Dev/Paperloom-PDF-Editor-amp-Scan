/**
 * Root composable: the bottom-navigation shell around the NavHost (`:app`, navigation, P2.3).
 *
 * Uses a plain Material 3 `NavigationBar` with text labels for now. The canvas-styled bottom bar
 * (icons, gradient indicator, press scale) replaces it once `core:ui` components exist (Phase 3).
 */
package com.paperloom.pdf.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

/** The app's top-level UI: bottom tabs + current destination. */
@Composable
fun PaperloomApp(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val currentDestination by navController.currentBackStackEntryAsState()

    Scaffold(
        modifier = modifier,
        bottomBar = {
            NavigationBar {
                TopLevelDestination.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentDestination?.destination.isInTab(tab),
                        onClick = { navController.navigateToTopLevel(tab) },
                        // Icons arrive with the design system (Phase 3); label-only until then.
                        icon = {},
                        label = { Text(stringResource(tab.labelRes)) }
                    )
                }
            }
        }
    ) { innerPadding ->
        PaperloomNavHost(navController = navController, modifier = Modifier.padding(innerPadding))
    }
}
