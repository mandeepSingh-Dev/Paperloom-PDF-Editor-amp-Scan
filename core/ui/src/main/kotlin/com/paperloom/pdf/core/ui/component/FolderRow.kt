/**
 * Folder entry in file lists (`core:ui`, component, P4K.3; canvas `FolderDetail`).
 *
 * An amber gradient folder icon, the folder name, an item count and a chevron. Used by Folder
 * detail (P15.8), Move to (P15.8) and the picker's Browse tab (P7.3).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Folder row.
 *
 * @param name folder name (user data, never logged).
 * @param details secondary line formatted by the caller, e.g. "12 items".
 * @param onClick opens the folder; debounced.
 * @param modifier position; fills the width.
 */
@Composable
fun FolderRow(name: String, details: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val sizes = PaperloomTheme.sizes
    Row(
        modifier = modifier
            .fillMaxWidth()
            .debouncedClickable(role = Role.Button, onClick = onClick)
            .heightIn(min = sizes.listRowHeight + spacing.xs)
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Box(
            modifier = Modifier
                .size(sizes.folderIcon)
                .background(PaperloomTheme.gradients.folder.linear(), RoundedCornerShape(PaperloomTheme.radii.md)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_folder),
                contentDescription = null,
                tint = colors.onGradient,
                modifier = Modifier.size(sizes.icon - spacing.xxs)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = PaperloomTheme.typography.labelLarge,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = details, style = PaperloomTheme.typography.bodySmall, color = colors.contentMuted, maxLines = 1)
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = colors.contentSubtle,
            modifier = Modifier.size(sizes.iconSm)
        )
    }
}

@PreviewLightDark
@Composable
private fun FolderRowPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column {
                FolderRow(name = "Bills", details = "12 items", onClick = {})
                FolderRow(name = "Office", details = "31 items", onClick = {})
            }
        }
    }
}
