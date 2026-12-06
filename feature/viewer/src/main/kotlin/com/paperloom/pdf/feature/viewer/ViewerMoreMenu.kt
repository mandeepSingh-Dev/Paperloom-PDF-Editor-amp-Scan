/**
 * Anchored Viewer More menu and external-link confirmation (feature:viewer, P15.7).
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.motion.rememberDebouncedOnClick
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** Shows More at its anchor and sends selections through [onEvent]. */
@Composable
internal fun ViewerMoreMenu(bookmarked: Boolean, onEvent: (ViewerEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    DropdownMenu(expanded = true, onDismissRequest = { onEvent(ViewerMoreEvent.Dismiss) }, modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            MoreTile(R.string.viewer_dock_annotate, R.drawable.ic_viewer_annotate, Modifier.weight(1f)) {
                onEvent(ViewerMoreEvent.Select(MoreAction.Annotate))
            }
            MoreTile(R.string.viewer_dock_pages, R.drawable.ic_viewer_pages, Modifier.weight(1f)) {
                onEvent(ViewerMoreEvent.Select(MoreAction.Pages))
            }
            MoreTile(R.string.viewer_more_protect, R.drawable.ic_viewer_protect, Modifier.weight(1f)) {
                onEvent(ViewerMoreEvent.Select(MoreAction.Protect))
            }
        }
        HorizontalDivider(color = PaperloomTheme.colors.divider)
        val bookmarkLabel = if (bookmarked) R.string.viewer_cd_bookmark_saved else R.string.viewer_more_bookmark
        listOf(
            MoreAction.Bookmark to bookmarkLabel,
            MoreAction.Share to R.string.viewer_more_share,
            MoreAction.Print to R.string.viewer_more_print,
            MoreAction.ReadAloud to R.string.viewer_speech_start,
            MoreAction.SaveCopy to R.string.viewer_more_copy,
            MoreAction.Rotate to R.string.viewer_more_rotate,
            MoreAction.Info to R.string.viewer_more_info
        ).forEach { (action, label) ->
            DropdownMenuItem(
                text = { Text(stringResource(label)) },
                onClick = rememberDebouncedOnClick { onEvent(ViewerMoreEvent.Select(action)) }
            )
        }
    }
}

@Composable
private fun MoreTile(label: Int, icon: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(PaperloomTheme.radii.md))
            .background(PaperloomTheme.gradients.brand.linear())
            .pressScale(interaction)
            .debouncedClickable(interactionSource = interaction, onClick = onClick)
            .padding(spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = colors.onGradient)
        Text(stringResource(label), style = PaperloomTheme.typography.labelSmall, color = colors.onGradient)
    }
}

/** Shows the entire [link] and leaves opening it up to a second, explicit user action. */
@Composable
internal fun ViewerLinkConfirm(link: ViewerWebLink, onEvent: (ViewerEvent) -> Unit, modifier: Modifier = Modifier) {
    AppBottomSheet(
        title = stringResource(R.string.viewer_link_title),
        onDismissRequest = { onEvent(ViewerMoreEvent.Dismiss) },
        modifier = modifier
    ) {
        LinkDetails(link, onEvent, modifier = Modifier.verticalScroll(rememberScrollState()))
    }
}

@Composable
private fun LinkDetails(link: ViewerWebLink, onEvent: (ViewerEvent) -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Text(stringResource(R.string.viewer_link_browser), color = colors.contentMuted)
        SelectionContainer {
            Text(
                text = link.address,
                modifier = Modifier.fillMaxWidth()
                    .background(colors.surfaceVariant, RoundedCornerShape(PaperloomTheme.radii.md))
                    .padding(spacing.md),
                color = colors.content,
                style = PaperloomTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace
            )
        }
        Text(
            stringResource(R.string.viewer_link_check),
            modifier = Modifier.fillMaxWidth()
                .background(colors.proContainer, RoundedCornerShape(PaperloomTheme.radii.md))
                .padding(spacing.sm),
            color = colors.onProContainer
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AppTextButton(stringResource(R.string.viewer_link_copy), { onEvent(ViewerMoreEvent.CopyLink) })
            AppTextButton(stringResource(R.string.viewer_link_open), { onEvent(ViewerMoreEvent.OpenLink) })
        }
    }
}

@PreviewLightDark
@Composable
private fun LinkDetailsPreview(modifier: Modifier = Modifier) {
    PaperloomTheme { LinkDetails(ViewerWebLink("https://example.org/help?topic=pdf"), {}, modifier) }
}
