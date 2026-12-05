/**
 * The floating dock of the placement screen (`feature:sign`, P12.2, canvas `SignPlacement`).
 *
 * A dark rounded bar at the bottom (theme `inverseSurface`, like Annotate's selection bar) with,
 * from the canvas: the **Signatures** button with an ink dot (the canvas "Ink" button: here it
 * reopens the "Your signatures" sheet, since a saved signature keeps the ink it was drawn in), the
 * **Apply to all pages** toggle for the selected signature (meant for initials), and the gradient
 * **Done** button, which opens the save options sheet.
 */
package com.paperloom.pdf.feature.sign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * The dock.
 *
 * @param doc the document state (selection, whether anything is placed).
 * @param inkColor the ink dot's colour (the signature the sheet has selected), or null for none.
 * @param onEvent receives the three buttons' events.
 * @param modifier width and position (the screen floats it above the navigation bar).
 */
@Composable
internal fun SignDock(
    doc: SignDocumentState,
    inkColor: Color?,
    onEvent: (SignEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.hero)
    val buttonFill = SolidColor(colors.onInverseSurface.copy(alpha = BUTTON_FILL_ALPHA))
    val allPages = doc.selected?.allPages == true
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(PaperloomTheme.elevation.floating, shape)
            .background(colors.inverseSurface, shape)
            .padding(spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DockButton(
            label = stringResource(R.string.sign_dock_signatures),
            fill = buttonFill,
            onClick = { onEvent(SignEvent.OpenSheet) },
            dotColor = inkColor ?: colors.onInverseSurface
        )
        DockButton(
            label = stringResource(R.string.sign_dock_all_pages),
            fill = if (allPages) PaperloomTheme.gradients.brand.linear() else buttonFill,
            onClick = { onEvent(SignPlaceEvent.AllPagesToggled) },
            onGradient = allPages,
            modifier = Modifier
                .weight(1f)
                .semantics { selected = allPages },
            enabled = doc.selected != null
        )
        DockButton(
            label = stringResource(R.string.sign_dock_done),
            fill = PaperloomTheme.gradients.brand.linear(),
            onClick = { onEvent(SignSaveEvent.DoneTapped) },
            onGradient = true,
            enabled = doc.hasUnsaved && !doc.isWriting
        )
    }
}

/**
 * One dock button: 48 dp tall, rounded, pressed scale, debounced; dimmed when disabled.
 *
 * @param fill its background (translucent white, or the brand gradient).
 * @param onGradient true when [fill] is the gradient (the label then uses `onGradient`).
 * @param dotColor an ink dot before the label, or null.
 */
@Composable
private fun DockButton(
    label: String,
    fill: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onGradient: Boolean = false,
    enabled: Boolean = true,
    dotColor: Color? = null
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.md)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .defaultMinSize(minWidth = spacing.minTouchTarget, minHeight = spacing.minTouchTarget)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .pressScale(interaction)
            .clip(shape)
            .background(fill, shape)
            .debouncedClickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                onClick = onClick
            )
            .padding(horizontal = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        dotColor?.let { dot ->
            Box(
                modifier = Modifier
                    .size(PaperloomTheme.sizes.signatureDockDot)
                    .background(dot, CircleShape)
                    .border(PaperloomTheme.sizes.signatureBaseline, colors.onInverseSurface, CircleShape)
            )
        }
        Text(
            text = label,
            style = PaperloomTheme.typography.labelLarge,
            color = if (onGradient) colors.onGradient else colors.onInverseSurface,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/** The canvas's translucent white button fill (rgba(255, 255, 255, 0.1)) on the dark dock. */
private const val BUTTON_FILL_ALPHA = 0.1f

/** Disabled buttons fade to this (the kit's disabled alpha, which is internal to `core:ui`). */
private const val DISABLED_ALPHA = 0.38f
