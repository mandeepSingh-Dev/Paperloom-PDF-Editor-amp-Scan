/**
 * The row of saved signatures in the "Your signatures" sheet (`feature:sign`, P12.1, canvas `Sign`).
 *
 * Each saved signature is a paper-white tile with its strokes drawn to fit (vectors, no image
 * loading); the selected tile gets the primary border, the default one a check badge. In Manage
 * mode each tile shows a Delete button instead of the badge. The dashed Add tile starts a new
 * signature on an empty pad.
 */
package com.paperloom.pdf.feature.sign

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.paperloom.pdf.core.model.signature.StoredSignature
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.IconButtonStyle
import com.paperloom.pdf.core.ui.component.PhotoView
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Saved tiles plus the Add tile, scrolling sideways.
 *
 * @param signatures saved signatures, default first.
 * @param selectedId the highlighted one, or null.
 * @param isManaging true in Manage mode (Delete buttons).
 * @param onEvent receives `TileTapped`, `DeleteRequested` and `NewSignature`.
 * @param modifier width and position.
 */
@Composable
internal fun SignatureTileRow(
    signatures: List<StoredSignature>,
    selectedId: Long?,
    isManaging: Boolean,
    onEvent: (SignEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
    ) {
        items(signatures, key = { it.id }) { signature ->
            SignatureTile(
                signature = signature,
                selected = signature.id == selectedId,
                isManaging = isManaging,
                onTap = { onEvent(SignEvent.TileTapped(signature.id)) },
                onDelete = { onEvent(SignEvent.DeleteRequested(signature.id)) }
            )
        }
        item(key = ADD_TILE_KEY) { AddTile(onClick = { onEvent(SignEvent.NewSignature) }) }
    }
}

/** One saved signature (canvas: 70 dp tall, radius 16, 2 dp primary border when selected). */
@Composable
private fun SignatureTile(
    signature: StoredSignature,
    selected: Boolean,
    isManaging: Boolean,
    onTap: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    val name = stringResource(if (signature.isDefault) R.string.sign_tile_default else R.string.sign_tile_saved)
    val selectedText = stringResource(R.string.sign_tile_selected)
    val padding = PaperloomTheme.spacing.xs
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(width = sizes.signatureTileWidth, height = sizes.signatureTile)
            .pressScale(interaction)
            .clip(shape)
            .background(PaperloomTheme.inks.paper)
            .border(
                width = if (selected) sizes.borderSelected else sizes.border,
                color = if (selected) colors.primary else colors.outlineSubtle,
                shape = shape
            )
            .debouncedClickable(
                onClickLabel = name,
                role = Role.Button,
                interactionSource = interaction,
                onClick = onTap
            )
            .semantics {
                contentDescription = name
                this.selected = selected
                if (selected) stateDescription = selectedText
            }
    ) {
        if (signature.drawing.typed != null) {
            PhotoView(
                model = signature.imageUri,
                contentDescription = null,
                modifier = Modifier.align(Alignment.Center).padding(padding)
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) { drawSignatureFitted(signature.drawing, padding.toPx()) }
        }
        if (isManaging) {
            AppIconButton(
                icon = painterResource(UiR.drawable.ic_close),
                contentDescription = stringResource(R.string.sign_delete),
                onClick = onDelete,
                modifier = Modifier.align(Alignment.TopEnd),
                tint = colors.error,
                style = IconButtonStyle.Plain
            )
        } else if (signature.isDefault) {
            DefaultBadge(modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

/** The round check badge on the default signature (canvas: 18 dp, brand violet). */
@Composable
private fun DefaultBadge(modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    Box(
        modifier = modifier
            .padding(spacing.xxs)
            .size(PaperloomTheme.sizes.signatureBadge)
            .clip(CircleShape)
            .background(PaperloomTheme.colors.primary),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(UiR.drawable.ic_check),
            contentDescription = null,
            tint = PaperloomTheme.colors.onPrimary,
            modifier = Modifier.padding(spacing.xxs / 2)
        )
    }
}

/** The dashed Add tile (canvas: 70 dp square, dashed border, plus icon). */
@Composable
private fun AddTile(onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val radius = PaperloomTheme.radii.lg
    val label = stringResource(R.string.sign_add)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(sizes.signatureTile)
            .pressScale(interaction)
            .drawBehind {
                val dash = sizes.signatureBaseline.toPx() * DASH_FACTOR
                drawRoundRect(
                    color = colors.outline,
                    cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(
                        width = sizes.signatureBaseline.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))
                    )
                )
            }
            .clip(RoundedCornerShape(radius))
            .debouncedClickable(
                onClickLabel = label,
                role = Role.Button,
                interactionSource = interaction,
                onClick = onClick
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(UiR.drawable.ic_add),
            contentDescription = null,
            tint = colors.contentMuted,
            modifier = Modifier.size(sizes.icon)
        )
    }
}

/** LazyRow key of the Add tile (saved tiles use their Long ids, so a String can't clash). */
private const val ADD_TILE_KEY = "add"

/** Dash and gap length of the Add tile's border, in multiples of its width. */
private const val DASH_FACTOR = 3f
