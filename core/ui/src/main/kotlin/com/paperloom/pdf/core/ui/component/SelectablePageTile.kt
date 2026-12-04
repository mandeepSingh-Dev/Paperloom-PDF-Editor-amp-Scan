/**
 * One page in a selectable page grid (`core:ui`, component, session 8B; canvas `Extract`).
 *
 * A page (real image through Coil, drawn placeholder until then) with a check circle in its
 * top-right corner and the page number underneath. Selected pages get a brand outline, a soft
 * shadow, a filled check and a brand-coloured number. Used by Extract pages (P8.4) now and by the
 * Page organizer (P8.2, session 8C) next, so it lives in the kit (ADR-009 "reuse first").
 * Stateless: the screen's ViewModel owns the selection.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Selectable page tile.
 *
 * @param model image model of the page (a `PdfPageRequest`), or null for the placeholder only.
 * @param pageNumber 1-based page number, shown under the page.
 * @param pageCount pages in the document, for TalkBack ("Page 3 of 12").
 * @param selected whether the page is chosen.
 * @param onClick toggles the page; debounced.
 * @param modifier width and position; the page keeps a portrait sheet shape, the number sits below.
 * @param tintKey picks the placeholder's accent colour (e.g. the page number).
 */
@Composable
fun SelectablePageTile(
    model: Any?,
    pageNumber: Int,
    pageCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tintKey: Any? = pageNumber
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.sm)
    val interaction = remember { MutableInteractionSource() }
    val description = stringResource(R.string.page_tile_description, pageNumber, pageCount)
    Column(
        modifier = modifier
            .pressScale(interaction)
            .debouncedClickable(role = Role.Checkbox, interactionSource = interaction, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                toggleableState = ToggleableState(selected)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xxs)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(PageTile.ASPECT_RATIO)
                .shadow(if (selected) PaperloomTheme.elevation.floating else PaperloomTheme.elevation.card, shape)
                .then(
                    // Canvas: a 2.5 dp outline 2 dp outside the page; the kit's selected border is 2 dp.
                    if (selected) Modifier.border(sizes.borderSelected, colors.primary, shape) else Modifier
                )
        ) {
            PdfThumbnail(
                model = model,
                tintKey = tintKey,
                showPdfTag = false,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            CheckCircle(
                selected = selected,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(spacing.xxs)
            )
        }
        Text(
            text = pageNumber.toString(),
            style = PaperloomTheme.typography.labelSmall,
            color = if (selected) colors.primaryStrong else colors.contentMuted
        )
    }
}

/** Filled brand circle with a check when selected; a pale ring otherwise. */
@Composable
private fun CheckCircle(selected: Boolean, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val base = modifier.size(sizes.pageTileCheck)
    val styled = if (selected) {
        base.background(colors.primary, CircleShape)
    } else {
        base
            .background(colors.surface.copy(alpha = PageTile.UNSELECTED_CHECK_ALPHA), CircleShape)
            .border(sizes.border + sizes.border / 2, colors.outline, CircleShape)
    }
    Box(modifier = styled, contentAlignment = Alignment.Center) {
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(sizes.pageTileCheckGlyph)
            )
        }
    }
}

/** Proportions from the canvas. */
private object PageTile {
    /** Portrait sheet: close to A4 / Letter, so most pages fill the tile. */
    const val ASPECT_RATIO = 0.75f

    /** The unselected check circle is 90 % opaque white on the page (canvas). */
    const val UNSELECTED_CHECK_ALPHA = 0.9f
}

@PreviewLightDark
@Composable
private fun SelectablePageTilePreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Row(
                modifier = Modifier.padding(PaperloomTheme.spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
            ) {
                listOf(1 to true, 2 to false, 3 to true).forEach { (page, selected) ->
                    SelectablePageTile(
                        model = null,
                        pageNumber = page,
                        pageCount = 12,
                        selected = selected,
                        onClick = {},
                        modifier = Modifier.width(PaperloomTheme.sizes.heroPageWidth)
                    )
                }
            }
        }
    }
}
