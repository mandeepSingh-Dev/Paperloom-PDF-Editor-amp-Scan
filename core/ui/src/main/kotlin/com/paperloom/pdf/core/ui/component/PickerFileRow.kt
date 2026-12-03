/**
 * One file in a tool's file picker (`core:ui`, component, P7.3, ADR-009; canvas `FilePicker`).
 *
 * Thumbnail, name and a details line, plus what the picker needs on top of a plain `FileRow`:
 * - an **order badge** at the end in multi select: a gradient circle with the pick number, or an
 *   empty ring when not picked (canvas: Merge order 1, 2, 3);
 * - a **disabled** look with the reason in place of the details ("Not password-protected"), not
 *   clickable, so users see why a file can't be used.
 *
 * Also meant for later order-picking lists (Images to PDF arrange, multi-select merge).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory

/**
 * File picker row.
 *
 * @param name file name (never logged, ADR-007).
 * @param details "2.4 MB · Today"; replaced by [disabledReason] when the row is disabled.
 * @param onClick picks or toggles the file; debounced; not called while disabled.
 * @param modifier position; fills the width.
 * @param thumbnail Coil model for the first page, or null for the drawn placeholder.
 * @param showOrderBadge true in multi select: shows the badge / empty ring at the end.
 * @param order 1-based pick order, or null when not picked.
 * @param disabledReason why the file can't be used; non-null disables the row.
 * @param badgeGradient fill of the order badge (the tool group's gradient); brand when null.
 * @param stateLabel TalkBack state ("Selected, number 2" / "Not selected") for multi select.
 */
@Composable
fun PickerFileRow(
    name: String,
    details: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    thumbnail: Any? = null,
    showOrderBadge: Boolean = false,
    order: Int? = null,
    disabledReason: String? = null,
    badgeGradient: GradientPair? = null,
    stateLabel: String? = null
) {
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    val enabled = disabledReason == null
    Row(
        modifier = modifier
            .fillMaxWidth()
            .debouncedClickable(
                enabled = enabled,
                role = if (showOrderBadge) Role.Checkbox else Role.Button,
                onClick = onClick
            )
            .semantics {
                selected = order != null
                if (!enabled) disabled()
                stateLabel?.let { stateDescription = it }
            }
            .heightIn(min = sizes.pickerRowHeight)
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        val contentAlpha = if (enabled) 1f else ComponentDefaults.DISABLED_ALPHA
        PdfThumbnail(
            model = thumbnail,
            tintKey = name,
            modifier = Modifier
                .size(sizes.rowThumbnailWidth, sizes.rowThumbnailHeight)
                .alpha(contentAlpha)
        )
        RowTexts(
            name = name,
            secondLine = disabledReason ?: details,
            nameAlpha = contentAlpha,
            modifier = Modifier.weight(1f)
        )
        if (showOrderBadge && enabled) OrderBadge(order = order, gradient = badgeGradient)
    }
}

/** Name (faded when disabled) over the details or reason line. */
@Composable
private fun RowTexts(name: String, secondLine: String, nameAlpha: Float, modifier: Modifier) {
    val colors = PaperloomTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs / 2)) {
        Text(
            text = name,
            style = PaperloomTheme.typography.labelLarge,
            color = colors.content.copy(alpha = nameAlpha),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = secondLine,
            style = PaperloomTheme.typography.bodySmall,
            color = colors.contentMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Gradient circle with the pick number, or an empty ring when [order] is null. */
@Composable
private fun OrderBadge(order: Int?, gradient: GradientPair?) {
    val colors = PaperloomTheme.colors
    val badge = Modifier.size(PaperloomTheme.sizes.pickerOrderBadge)
    if (order != null) {
        val fill = (gradient ?: PaperloomTheme.gradients.brand).linear()
        Box(modifier = badge.background(fill, CircleShape), contentAlignment = Alignment.Center) {
            Text(text = order.toString(), style = PaperloomTheme.typography.labelMedium, color = colors.onGradient)
        }
    } else {
        Box(modifier = badge.border(PaperloomTheme.sizes.borderSelected, colors.contentSubtle, CircleShape))
    }
}

@PreviewLightDark
@Composable
private fun PickerFileRowPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            val gradient = PaperloomTheme.gradients.forCategory(ToolCategory.MergeSplit)
            Column {
                PickerFileRow(
                    name = "Invoice_March_2026.pdf",
                    details = "2.4 MB · Today",
                    onClick = {},
                    showOrderBadge = true,
                    order = 1,
                    badgeGradient = gradient
                )
                PickerFileRow(
                    name = "Offer_Letter_Signed.pdf",
                    details = "860 KB · Yesterday",
                    onClick = {},
                    showOrderBadge = true,
                    badgeGradient = gradient
                )
                PickerFileRow(
                    name = "Electricity_Bill_Nov.pdf",
                    details = "340 KB · 25 Nov",
                    onClick = {},
                    disabledReason = "Not password-protected"
                )
            }
        }
    }
}
