/**
 * Navigation entry of form fill (`feature:sign`, P12.3 form fill, navigation conventions from P2.3).
 *
 * The feature owns its route. `:app` adds the destination with [formFillScreen] and opens it with [navigateToFormFill]
 * after the file picker (Tools hub "Form fill") — features can't navigate to each other (ADR-005). The route carries
 * the document URI and, optionally, a `ToolSecretStore` password handle (never the password, bytes or bitmaps,
 * ADR-010). Form fill lives in `feature:sign` (Fill & Sign: Phase 12's sign-and-fill screens) so it can reuse the
 * save sheet state and the page pieces of P12.2 without a new module.
 */
package com.paperloom.pdf.feature.sign.form

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import kotlinx.serialization.Serializable

/**
 * The form fill screen.
 *
 * @property documentUri the PDF to fill (`PdfDocumentRef.uri`). Never logged (ADR-007).
 * @property passwordId a `ToolSecretStore` id holding the password that opened the file, or null (unprotected, or
 *   the remembered password is tried).
 */
@Serializable
data class FormFillRoute(val documentUri: String, val passwordId: String? = null) {
    /** Hides the URI and the handle (ADR-007). */
    override fun toString(): String = "FormFillRoute(<redacted>)"
}

/**
 * Pushes form fill for [document] on top of the current stack.
 *
 * @param passwordId see [FormFillRoute.passwordId].
 */
fun NavController.navigateToFormFill(document: PdfDocumentRef, passwordId: String? = null) {
    navigate(FormFillRoute(document.uri, passwordId)) { launchSingleTop = true }
}

/**
 * Adds the form fill destination. It slides in and out like every stack screen and draws edge to edge (no bottom
 * bar).
 *
 * @param motion the theme's motion values (read in the NavHost's composition).
 * @param onClose leaves the screen (pops it).
 */
fun NavGraphBuilder.formFillScreen(motion: PaperloomMotion, onClose: () -> Unit) {
    composable<FormFillRoute>(
        enterTransition = { PaperloomTransitions.screenEnter(motion) },
        exitTransition = { PaperloomTransitions.screenExit(motion) },
        popEnterTransition = { PaperloomTransitions.screenPopEnter(motion) },
        popExitTransition = { PaperloomTransitions.screenPopExit(motion) }
    ) {
        FormFillScreen(onClose = onClose)
    }
}
