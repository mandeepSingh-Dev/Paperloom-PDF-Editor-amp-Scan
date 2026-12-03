/**
 * Release twin of the debug menu (`:app`, release source set, P3.5).
 *
 * Same signatures as `src/debug/.../DebugMenu.kt` so the main navigation code compiles in both
 * build types, but empty: release builds show no debug entry and register no debug routes.
 */
package com.paperloom.pdf.debug

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import com.paperloom.pdf.core.ui.theme.PaperloomMotion

/** No debug entries in release. Parameters match the debug version. */
@Suppress("UnusedParameter", "ktlint:compose:modifier-not-used-at-root")
@Composable
fun DebugMenuEntries(onNavigate: (Any) -> Unit, modifier: Modifier = Modifier) {
    // Intentionally empty: release builds have no debug menu.
}

/** No debug routes in release. Parameters match the debug version. */
@Suppress("UnusedParameter", "UnusedReceiverParameter")
fun NavGraphBuilder.debugDestinations(
    navController: NavController,
    motion: PaperloomMotion,
    contentPadding: PaddingValues = PaddingValues()
) {
    // Intentionally empty: release builds register no debug routes.
}
