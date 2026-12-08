/**
 * Pieces of the Result screen (`feature:tools`, P7.6; canvas `Result`): the output card and the
 * "Continue with" chips. Kept apart from `ResultScreen.kt` so each file stays small. Stateless;
 * used only by [ResultContent] (move a piece to `core:ui` once a second screen needs it).
 */
package com.paperloom.pdf.feature.tools.result

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.IconButtonStyle
import com.paperloom.pdf.core.ui.component.PdfThumbnail
import com.paperloom.pdf.core.ui.component.SkeletonBox
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.core.ui.tool.iconRes
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.feature.tools.R
import com.paperloom.pdf.feature.tools.saveas.SaveLocation

/**
 * One output: thumbnail, name, "24 pages · Not saved yet", Rename; Open / Share; Save to / Print /
 * Delete. Shows skeleton lines until the details are loaded. A ZIP output (Split, P8.3) shows
 * only Share and Delete: the other actions work on PDFs.
 *
 * @param file the output.
 * @param enabled false while a delete runs.
 * @param onAction every button.
 * @param modifier position.
 */
@Composable
internal fun ResultFileCard(
    file: ResultFile,
    enabled: Boolean,
    onAction: (FileAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.card)
    val ready = enabled && file.name.isNotEmpty()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(PaperloomTheme.sizes.border, colors.outlineSubtle, shape)
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        FileHeader(file = file, enabled = ready, onRename = { onAction(FileAction.Rename) })
        val pdf = !file.isZip
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            if (pdf) {
                CardButton(
                    text = stringResource(R.string.result_open),
                    icon = painterResource(R.drawable.ic_result_open),
                    background = Brush.linearGradient(listOf(colors.inverseSurface, colors.inverseSurface)),
                    contentColor = colors.onInverseSurface,
                    enabled = ready,
                    onClick = { onAction(FileAction.Open) },
                    modifier = Modifier.weight(1f)
                )
            }
            val brand = PaperloomTheme.gradients.brand
            CardButton(
                text = stringResource(R.string.result_share),
                icon = painterResource(R.drawable.ic_result_share),
                background = Brush.horizontalGradient(listOf(brand.start, brand.end)),
                contentColor = colors.onGradient,
                enabled = ready,
                onClick = { onAction(FileAction.Share) },
                modifier = Modifier.weight(1f)
            )
        }
        HorizontalDivider(color = colors.divider)
        Row(modifier = Modifier.fillMaxWidth()) {
            if (pdf) {
                SmallAction(
                    labelRes = R.string.result_save_to,
                    iconRes = R.drawable.ic_result_save,
                    tint = colors.content,
                    enabled = ready,
                    onClick = { onAction(FileAction.SaveTo) },
                    modifier = Modifier.weight(1f)
                )
                SmallAction(
                    labelRes = R.string.result_print,
                    iconRes = R.drawable.ic_result_print,
                    tint = colors.content,
                    enabled = ready,
                    onClick = { onAction(FileAction.Print) },
                    modifier = Modifier.weight(1f)
                )
            }
            SmallAction(
                labelRes = R.string.result_delete,
                iconRes = R.drawable.ic_result_delete,
                tint = colors.error,
                enabled = ready,
                onClick = { onAction(FileAction.Delete) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Thumbnail, name + details (or skeleton lines while loading) and the Rename button. */
@Composable
private fun FileHeader(file: ResultFile, enabled: Boolean, onRename: () -> Unit) {
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
        PdfThumbnail(
            model = null,
            modifier = Modifier.size(width = sizes.sheetThumbnailWidth, height = sizes.sheetThumbnailHeight),
            tintKey = file.name
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
            if (file.name.isEmpty()) {
                SkeletonBox(modifier = Modifier.fillMaxWidth().height(sizes.skeletonLine))
                SkeletonBox(modifier = Modifier.width(sizes.toolIconContainer * 2).height(sizes.skeletonLine))
            } else {
                Text(
                    text = file.name,
                    style = PaperloomTheme.typography.titleSmall,
                    color = PaperloomTheme.colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = file.details(),
                    style = PaperloomTheme.typography.bodySmall,
                    color = PaperloomTheme.colors.contentMuted
                )
            }
        }
        // Rename normalises to a ".pdf" name, so a ZIP keeps the name the tool gave it.
        if (!file.isZip) {
            AppIconButton(
                icon = painterResource(R.drawable.ic_result_rename),
                contentDescription = stringResource(R.string.result_cd_rename, file.name),
                onClick = onRename,
                enabled = enabled,
                style = IconButtonStyle.Outlined
            )
        }
    }
}

/** "24 pages · Download/Paperloom": pages (or size when unknown) and where the file is. */
@Composable
private fun ResultFile.details(): String {
    val amount = pageCount?.let { pluralStringResource(R.plurals.result_pages, it, it) }
        ?: UiText.FileSize(sizeBytes.coerceAtLeast(0)).asString()
    val where = stringResource(
        when (saved?.location) {
            null -> R.string.result_location_unsaved
            SaveLocation.Downloads -> R.string.result_location_downloads
            SaveLocation.ChosenPlace -> R.string.result_location_chosen
            SaveLocation.ReplacedOriginal -> R.string.result_location_replaced
        }
    )
    return stringResource(R.string.result_details, amount, where)
}

/** True when deleting the result also deletes its saved copy (a new copy, never the original). */
internal fun SaveLocation?.deletesSavedCopy(): Boolean =
    this == SaveLocation.Downloads || this == SaveLocation.ChosenPlace

/** Open / Share: a filled button that grows when its label wraps at larger font scales. */
@Composable
private fun CardButton(
    text: String,
    icon: Painter,
    background: Brush,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    Row(
        modifier = modifier
            .pressScale(interaction)
            .heightIn(min = PaperloomTheme.sizes.buttonHeight)
            .clip(shape)
            .background(background)
            .debouncedClickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(),
                onClick = onClick
            )
            .padding(horizontal = PaperloomTheme.spacing.sm, vertical = PaperloomTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs, Alignment.CenterHorizontally)
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(PaperloomTheme.sizes.iconSm)
        )
        Text(text = text, style = PaperloomTheme.typography.labelLarge, color = contentColor)
    }
}

/** Save to / Print / Delete: icon over a small label, at least 48 dp tall. */
@Composable
private fun SmallAction(
    labelRes: Int,
    iconRes: Int,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScale(interaction)
            .clip(RoundedCornerShape(PaperloomTheme.radii.md))
            .debouncedClickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(),
                onClick = onClick
            )
            .padding(vertical = PaperloomTheme.spacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(PaperloomTheme.sizes.iconSm)
        )
        Text(text = stringResource(labelRes), style = PaperloomTheme.typography.labelMedium, color = tint)
    }
}

/**
 * "Continue with" and its chips (canvas: Protect, Sign, Page numbers, Merge).
 *
 * @param tools the chips, in order.
 * @param onTool a chip was tapped.
 * @param modifier position.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ContinueWithSection(tools: List<ToolId>, onTool: (ToolId) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Text(
            text = stringResource(R.string.result_continue_with),
            style = PaperloomTheme.typography.labelLarge,
            color = PaperloomTheme.colors.content
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            tools.forEach { tool -> ContinueChip(tool = tool, onClick = { onTool(tool) }) }
        }
    }
}

/** One chip: the tool's icon on its group gradient, then its name (canvas: 44 dp tall). */
@Composable
private fun ContinueChip(tool: ToolId, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.md)
    val gradient: GradientPair = ToolRegistry[tool].group.gradient
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScale(interaction)
            .clip(shape)
            .background(colors.surface)
            .border(PaperloomTheme.sizes.border, colors.outline, shape)
            .debouncedClickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(),
                onClick = onClick
            )
            .padding(start = spacing.xs, end = spacing.sm, top = spacing.xs, bottom = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        Box(
            modifier = Modifier
                .size(PaperloomTheme.sizes.resultContinueIcon)
                .background(
                    Brush.linearGradient(listOf(gradient.start, gradient.end)),
                    RoundedCornerShape(PaperloomTheme.radii.sm)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(tool.iconRes),
                contentDescription = null,
                tint = colors.onGradient,
                modifier = Modifier.size(PaperloomTheme.sizes.iconSm)
            )
        }
        Text(
            text = stringResource(tool.labelRes),
            style = PaperloomTheme.typography.labelLarge,
            color = colors.content
        )
    }
}
