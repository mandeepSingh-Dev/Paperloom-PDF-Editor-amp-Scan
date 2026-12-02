/**
 * Full-screen error state rendering a `UiMessage` (`core:ui`, component, P3.4, ADR-006, ADR-009).
 *
 * The whole-screen surface for errors (ADR-006 rule 5): title, body, "Code Exx" for support, and
 * the message's actions as buttons (primary → `PrimaryButton`, secondary → `SecondaryButton`).
 * The ViewModel decides what each `UiAction` does. When the message changes, the content
 * crossfades; incrementing [shakeTrigger] shakes it (e.g. "Retry" failed again), per ADR-009.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.motion.PaperloomCrossfade
import com.paperloom.pdf.core.ui.motion.shake
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Error view, centred in the space it gets.
 *
 * @param message from `AppError.toUiMessage()`; never raw exception text.
 * @param onAction called with the tapped action (debounced through the buttons).
 * @param modifier size and position.
 * @param shakeTrigger change it to shake the content once.
 */
@Composable
fun ErrorView(message: UiMessage, onAction: (UiAction) -> Unit, modifier: Modifier = Modifier, shakeTrigger: Int = 0) {
    PaperloomCrossfade(
        targetState = message,
        modifier = modifier.shake(shakeTrigger),
        label = "errorView"
    ) { shown ->
        ErrorContent(message = shown, onAction = onAction)
    }
}

/** Static layout of one message. */
@Composable
private fun ErrorContent(message: UiMessage, onAction: (UiAction) -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterVertically)
    ) {
        StateIllustration(icon = painterResource(R.drawable.ic_error_outline), tint = colors.error)
        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = message.title.asString(),
            // Polite live region: TalkBack announces the title when an error replaces content.
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            style = PaperloomTheme.typography.titleLarge,
            color = colors.content,
            textAlign = TextAlign.Center
        )
        Text(
            text = message.body.asString(),
            style = PaperloomTheme.typography.bodyMedium,
            color = colors.contentMuted,
            textAlign = TextAlign.Center
        )
        Text(
            text = message.codeLabel.asString(),
            style = PaperloomTheme.typography.labelSmall,
            color = colors.contentMuted
        )
        val primary = message.primaryAction
        val secondary = message.secondaryAction
        if (primary != null || secondary != null) Spacer(modifier = Modifier.height(spacing.sm))
        if (primary != null) {
            PrimaryButton(
                text = stringResource(primary.label),
                onClick = { onAction(primary) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (secondary != null) {
            SecondaryButton(
                text = stringResource(secondary.label),
                onClick = { onAction(secondary) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ErrorViewPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            ErrorView(message = AppError.StorageFull(requiredBytes = 42_000_000).toUiMessage(), onAction = {})
        }
    }
}
