/**
 * Snackbar host with Paperloom styling (`core:ui`, component, P3.3, ADR-009 §3, ADR-006).
 *
 * Put one in each screen's `Scaffold(snackbarHost = { AppSnackbarHost(state) })` and show
 * messages with `snackbarHostState.showSnackbar(...)` from a `CollectEffects` block. Snackbars
 * report a failed action that doesn't block the screen (ADR-006 rule 5), or offer "Undo".
 * The action button is an `AppTextButton`, so it's debounced like every clickable.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Hosts snackbars shown through [hostState].
 *
 * @param hostState the screen's `SnackbarHostState` (`remember { SnackbarHostState() }`).
 * @param modifier position (the Scaffold places it above the bottom bar).
 */
@Composable
fun AppSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        AppSnackbar(
            message = data.visuals.message,
            actionLabel = data.visuals.actionLabel,
            onAction = data::performAction
        )
    }
}

/**
 * One snackbar: inverse surface, message and optional action. Internal so screenshot tests can
 * render it without a host.
 */
@Composable
internal fun AppSnackbar(message: String, actionLabel: String?, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    Snackbar(
        modifier = modifier.padding(PaperloomTheme.spacing.sm),
        action = actionLabel?.let { label ->
            { AppTextButton(text = label, onClick = onAction, color = colors.inversePrimary) }
        },
        shape = RoundedCornerShape(PaperloomTheme.radii.md),
        containerColor = colors.inverseSurface,
        contentColor = colors.onInverseSurface
    ) {
        Text(text = message, style = PaperloomTheme.typography.bodyMedium)
    }
}

@PreviewLightDark
@Composable
private fun AppSnackbarPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            AppSnackbar(message = "3 files deleted", actionLabel = "Undo", onAction = {})
        }
    }
}
