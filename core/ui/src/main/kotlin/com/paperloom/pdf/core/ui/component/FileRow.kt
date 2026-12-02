/**
 * One PDF in a list (`core:ui`, component, P3.4, ADR-009 §3).
 *
 * Library, recents, search results and file pickers. Thumbnail, name, a details line the caller
 * formats ("2.4 MB · 12 pages · Today"), optional overflow button, and a selected state for
 * multi-select. The row is a debounced touch target; the overflow button is its own target.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
 *   the document-icon placeholder.
 * @param selected shows the selected background and check mark (multi-select).
 * @param onMoreClick shows a "More options" button calling this when set.
 */
@Composable
fun FileRow(
    name: String,
    details: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    thumbnail: Any? = null,
    selected: Boolean = false,
    onMoreClick: (() -> Unit)? = null
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (selected) colors.surfaceVariant else colors.background)
            .debouncedClickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .heightIn(min = spacing.minTouchTarget)
            .padding(start = spacing.screenHorizontal, end = spacing.xxs, top = spacing.xs, bottom = spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FileThumbnail(model = thumbnail, modifier = Modifier.size(sizes.rowThumbnailWidth, sizes.rowThumbnailHeight))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = spacing.md)
        ) {
            Text(
                text = name,
                style = PaperloomTheme.typography.bodyLarge,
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
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier
                    .background(colors.primary, CircleShape)
                    .padding(spacing.xxs)
                    .size(sizes.iconSm),
                tint = colors.onPrimary
            )
            Spacer(modifier = Modifier.width(spacing.sm))
        }
        if (onMoreClick != null) {
            AppIconButton(
                icon = painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.cd_more_options),
                onClick = onMoreClick,
                tint = colors.contentMuted
            )
        }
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
            }
        }
    }
}
