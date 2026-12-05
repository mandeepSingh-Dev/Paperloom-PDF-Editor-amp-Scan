/**
 * Navigation entry of Fill & Sign (`feature:sign`, P12.1, navigation conventions from P2.3).
 *
 * The feature owns its route. `:app` adds the destination with [signScreen] and opens it with
 * [navigateToSign] from the Tools hub and Home's popular tools — features can't navigate to each
 * other (ADR-005). In P12.1 the screen manages saved signatures and takes no document; placing a
 * signature on a page (P12.2) will add the document URI to the route.
 *
 * P12.2: the route carries the document URI and, for a file opened in the viewer, a
 * `ToolSecretStore` password handle (like Annotate; never the password, bytes or bitmaps, ADR-010).
 * `:app` opens it after the file picker (Tools hub, Home), from Result's "Continue with", the Files
 * actions sheet and the viewer's Sign button. Without a document the screen still manages
 * signatures only (the P12.1 behaviour).
 */
package com.paperloom.pdf.feature.sign

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import kotlinx.serialization.Serializable

/**
 * The Fill & Sign screen (P12.1: the signature pad and saved signatures; P12.2: placement on a
 * document).
 *
 * @property documentUri the PDF to sign (`PdfDocumentRef.uri`), or null to manage signatures only.
 *   Never logged (ADR-007).
 * @property passwordId a `ToolSecretStore` id holding the password that opened the file in the
 *   viewer, or null (unprotected, or opened from Files / Tools: the remembered password is tried).
 */
@Serializable
data class SignRoute(val documentUri: String? = null, val passwordId: String? = null) {
    /** Hides the URI and the handle (ADR-007). */
    override fun toString(): String = "SignRoute(<redacted>)"
}

/** Pushes Fill & Sign without a document (signatures only) on top of the current stack. */
fun NavController.navigateToSign() {
    navigate(SignRoute()) { launchSingleTop = true }
}

/**
 * Pushes Fill & Sign for [document] (P12.2 placement) on top of the current stack.
 *
 * @param passwordId see [SignRoute.passwordId].
 */
fun NavController.navigateToSign(document: PdfDocumentRef, passwordId: String? = null) {
    navigate(SignRoute(document.uri, passwordId)) { launchSingleTop = true }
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
