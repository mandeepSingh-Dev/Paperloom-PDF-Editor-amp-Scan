/**
 * Navigation entry of Fill & Sign (`feature:sign`, P12.1, navigation conventions from P2.3).
 *
 * The feature owns its route. `:app` adds the destination with [signScreen] and opens it with
 * [navigateToSign] from the Tools hub and Home's popular tools — features can't navigate to each
 * other (ADR-005). In P12.1 the screen manages saved signatures and takes no document; placing a
 * signature on a page (P12.2) will add the document URI to the route.
 */
package com.paperloom.pdf.feature.sign

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import kotlinx.serialization.Serializable

/** The Fill & Sign screen (P12.1: the signature pad and saved signatures). */
@Serializable
data object SignRoute

/** Pushes Fill & Sign on top of the current stack. */
fun NavController.navigateToSign() {
    navigate(SignRoute) { launchSingleTop = true }
}

/**
 * Adds the Fill & Sign destination. It slides in and out like every stack screen and draws edge
 * to edge (no bottom bar).
 *
 * @param motion the theme's motion values (read in the NavHost's composition).
 * @param onClose leaves the screen (pops it).
 */
fun NavGraphBuilder.signScreen(motion: PaperloomMotion, onClose: () -> Unit) {
    composable<SignRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        SignScreen(onClose = onClose)
    }
}
