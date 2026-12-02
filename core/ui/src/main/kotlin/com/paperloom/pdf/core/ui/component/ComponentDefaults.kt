/**
 * Shared internals of the `core:ui` components (P3.2): the disabled-content alpha, the text-field
 * colours used by `PasswordField` and `PageRangeField`, and the button container every button
 * builds on. Not public: screens use the components, not these pieces.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** Constants shared by components that aren't spacing/size tokens. */
internal object ComponentDefaults {
    /** Opacity of disabled icons and text (Material guidance: 38 %). */
    const val DISABLED_ALPHA = 0.38f
}

/** Outlined text-field colours from the theme tokens, shared by every input component. */
@Composable
internal fun paperloomTextFieldColors(): TextFieldColors {
    val colors = PaperloomTheme.colors
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.content,
        unfocusedTextColor = colors.content,
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
        disabledContainerColor = colors.surfaceVariant,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.outline,
        focusedLabelColor = colors.primary,
        unfocusedLabelColor = colors.contentMuted,
        cursorColor = colors.primary,
        errorBorderColor = colors.error,
        errorLabelColor = colors.error,
        errorSupportingTextColor = colors.error,
        errorCursorColor = colors.error,
        focusedSupportingTextColor = colors.contentMuted,
        unfocusedSupportingTextColor = colors.contentMuted
    )
}

/**
 * The clickable container every button uses: press scale, debounced click with a ripple in
 * [rippleColor], minimum height and the given [shape].
 *
 * @param onClick runs at most once per debounce window.
 * @param enabled false blocks clicks and announces the button as disabled.
 * @param shape clip shape; the background in [backgroundModifier] is drawn inside it.
 * @param rippleColor ripple tint, matching the content colour.
 * @param minHeight minimum height (never below the 48 dp touch target).
 * @param horizontalPadding space between the edge and the label.
 * @param modifier outer modifier from the public component.
 * @param backgroundModifier background/border drawn after clipping, e.g. a gradient.
 * @param content the label, centred.
 */
@Composable
internal fun ButtonContainer(
    onClick: () -> Unit,
    enabled: Boolean,
    shape: Shape,
    rippleColor: Color,
    minHeight: Dp,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
    backgroundModifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    // One source so the ripple and the press scale react to the same presses.
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressScale(interaction)
            .heightIn(min = maxOf(minHeight, PaperloomTheme.spacing.minTouchTarget))
            .clip(shape)
            .then(backgroundModifier)
            .debouncedClickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(color = rippleColor),
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/** Shape shared by primary and secondary buttons. */
@Composable
internal fun buttonShape(): Shape = RoundedCornerShape(PaperloomTheme.radii.lg)
