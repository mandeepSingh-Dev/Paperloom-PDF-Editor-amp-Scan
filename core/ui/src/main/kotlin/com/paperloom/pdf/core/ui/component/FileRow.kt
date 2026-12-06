/**
 * One PDF in a list (`core:ui`, component, P3.4, ADR-009 §3).
 *
 * Library, recents, search results and file pickers. Thumbnail, name, a details line the caller
 * formats ("2.4 MB · 12 pages · Today"), optional overflow button, and a selected state for
 * multi-select. The row is a debounced touch target; the overflow button is its own target.
 *
 * Canvas look (P4K.3, `Files`, `Main`, `MultiSelect`): page thumbnail with "PDF" tag, semibold
 * name, muted details, muted ⋮; in selection mode a rounded-square check box leads the row.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * File list row.
 *
 * @param name file name as the user sees it (never logged, ADR-007).
 * @param details secondary line formatted by the caller.
 * @param onClick opens (or, in selection mode, toggles) the file; debounced.
 * @param modifier position; fills the width.
 * @param thumbnail Coil model for the cached first-page thumbnail (a content URI), or null for
 *   the drawn placeholder page.
 * @param selected whether the row is checked (multi-select).
 * @param onMoreClick shows a "More options" button calling this when set (hidden in selection mode).
 * @param annotatedName optional styled file name, for highlighted search terms.
 * @param selectionMode shows the leading check box (checked or not); defaults to on when the row
 *   is [selected], so existing callers keep a visible selection.
 */
@Composable
fun FileRow(
    name: String,
    details: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    thumbnail: Any? = null,
    selected: Boolean = false,
    onMoreClick: (() -> Unit)? = null,
    selectionMode: Boolean = selected,
    annotatedName: AnnotatedString? = null
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    Row(
        modifier = modifier
            .fillMaxWidth()
            .debouncedClickable(
                role = if (selectionMode) Role.Checkbox else Role.Button,
                onClick = onClick
            )
            .semantics { this.selected = selected }
            .heightIn(min = spacing.minTouchTarget)
            .padding(start = spacing.screenHorizontal, end = spacing.xxs, top = spacing.sm, bottom = spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            SelectionBox(checked = selected)
            Spacer(modifier = Modifier.width(spacing.sm))
        }
        PdfThumbnail(
            model = thumbnail,
            tintKey = name,
            modifier = Modifier.size(sizes.rowThumbnailWidth, sizes.rowThumbnailHeight)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xxs / 2)
        ) {
            Text(
                text = annotatedName ?: AnnotatedString(name),
                style = PaperloomTheme.typography.labelLarge,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = details,
                style = PaperloomTheme.typography.bodySmall,
                color = colors.contentMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onMoreClick != null && !selectionMode) {
            AppIconButton(
                icon = painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.cd_more_options),
                onClick = onMoreClick,
                tint = colors.contentMuted
            )
        }
    }
}

/** Rounded-square check box of selection mode: filled brand colour with a check, or an empty outline. */
@Composable
private fun SelectionBox(checked: Boolean) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.sm)
    val box = Modifier.size(sizes.checkbox)
    if (checked) {
        Box(modifier = box.background(colors.primary, shape), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(sizes.iconSm - PaperloomTheme.spacing.xxs),
                tint = colors.onPrimary
            )
        }
    } else {
        Box(modifier = box.border(sizes.borderSelected, colors.contentSubtle, shape))
    }
}

@PreviewLightDark
@Composable
private fun FileRowPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column {
                FileRow(name = "Invoice-March.pdf", details = "2.4 MB · 12 pages · Today", onClick = {
                }, onMoreClick = {})
                FileRow(name = "Lease agreement.pdf", details = "880 KB · 4 pages", onClick = {}, selected = true)
                FileRow(name = "Aadhaar_Scan.pdf", details = "1.1 MB · 2 pages", onClick = {}, selectionMode = true)
            }
        }
    }
}
