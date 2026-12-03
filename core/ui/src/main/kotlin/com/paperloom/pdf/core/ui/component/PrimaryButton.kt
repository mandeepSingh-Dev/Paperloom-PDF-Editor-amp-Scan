/**
 * The main call-to-action button (`core:ui`, component, P3.2, ADR-009 §3).
 *
 * Brand gradient, press scale and debounced click. Use one per screen for the main action
 * ("Merge", "Save", "Continue"); `StickyBottomCta` wraps it for tool screens.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Gradient button for the screen's main action.
 *
 * @param text button label.
 * @param onClick runs at most once per debounce window; never while [loading] or disabled.
 * @param modifier size and position (e.g. `fillMaxWidth()`).
 * @param enabled false shows a flat muted button that can't be pressed.
 * @param loading true shows a spinner instead of the label and blocks clicks. The label stays
 *   in the layout (invisible) so the button keeps its width, and TalkBack still reads it,
 *   followed by "Loading".
 * @param gradient fill while enabled; null = the brand gradient. Tool screens pass their group's
 *   gradient (P7.4, canvas `Merge` violet → pink, `Compress` orange → coral).
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    gradient: GradientPair? = null
) {
    val colors = PaperloomTheme.colors
    val shape = buttonShape()
    val contentColor = if (enabled) colors.onGradient else colors.contentMuted
    val background = if (enabled) {
        Modifier.background((gradient ?: PaperloomTheme.gradients.brand).horizontal(), shape)
    } else {
        Modifier.background(colors.surfaceVariant, shape)
    }
    val labelAlpha by animateFloatAsState(
        targetValue = if (loading) 0f else 1f,
        animationSpec = PaperloomTheme.motion.standard(PaperloomTheme.motion.shortMillis),
        label = "primaryButtonLabel"
    )
    val loadingDescription = stringResource(R.string.state_loading)

    ButtonContainer(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = shape,
        rippleColor = contentColor,
        minHeight = PaperloomTheme.sizes.buttonHeight,
        horizontalPadding = PaperloomTheme.spacing.lg,
        modifier = modifier.semantics { if (loading) stateDescription = loadingDescription },
        backgroundModifier = background
    ) {
        Text(
            text = text,
            modifier = Modifier.alpha(labelAlpha),
            color = contentColor,
            style = PaperloomTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(PaperloomTheme.sizes.buttonSpinner),
                color = colors.onGradient,
                strokeWidth = PaperloomTheme.sizes.spinnerStroke
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PrimaryButtonPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
            ) {
                PrimaryButton(text = "Merge PDFs", onClick = {}, modifier = Modifier.fillMaxWidth())
                PrimaryButton(text = "Merge PDFs", onClick = {}, modifier = Modifier.fillMaxWidth(), loading = true)
                PrimaryButton(text = "Merge PDFs", onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false)
            }
        }
    }
}
