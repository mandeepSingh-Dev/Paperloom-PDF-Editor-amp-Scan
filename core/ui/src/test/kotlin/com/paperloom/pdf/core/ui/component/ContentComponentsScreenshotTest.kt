/**
 * Screenshot tests for the content components (`core:ui`, P3.4): tool tiles, file rows and
 * cards (placeholder thumbnails), option cards and the empty state, in light/dark at font scale
 * 1.0 and 2.0. `ErrorView` has its own test class.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.ToolCategory
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ContentComponentsScreenshotTest {

    @Test
    fun toolTile() = captureComponent("tool_tile") {
        val icon = painterResource(R.drawable.ic_description)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToolTile(
                title = "Merge PDF",
                icon = icon,
                category = ToolCategory.Organize,
                onClick = {},
                modifier = Modifier.weight(1f)
            )
            ToolTile(
                title = "Protect",
                icon = icon,
                category = ToolCategory.SecurityOptimize,
                onClick = {},
                modifier = Modifier.weight(1f),
                badge = "PRO"
            )
            ToolTile(
                title = "Compress",
                icon = icon,
                category = ToolCategory.MergeSplit,
                onClick = {},
                modifier = Modifier.weight(1f),
                enabled = false
            )
        }
    }

    @Test
    fun fileRow() = captureComponent("file_row", padded = false) {
        Column {
            FileRow(name = "Invoice-March.pdf", details = "2.4 MB · 12 pages · Today", onClick = {}, onMoreClick = {})
            FileRow(name = "Lease agreement.pdf", details = "880 KB · 4 pages", onClick = {}, selected = true)
            FileRow(
                name = "A very long file name that does not fit on one line at all.pdf",
                details = "12 MB · 300 pages · Yesterday",
                onClick = {},
                onMoreClick = {}
            )
        }
    }

    @Test
    fun fileCard() = captureComponent("file_card") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FileCard(
                name = "Invoice-March.pdf",
                details = "12 pages",
                onClick = {},
                modifier = Modifier.weight(1f),
                onMoreClick = {}
            )
            FileCard(name = "Lease.pdf", details = "4 pages", onClick = {}, modifier = Modifier.weight(1f))
        }
    }

    @Test
    fun optionCard() = captureComponent("option_card") {
        OptionCard(title = "Recommended", description = "Good quality, smaller file", selected = true, onClick = {})
        OptionCard(
            title = "Extreme",
            description = "Smallest file, lower image quality",
            selected = false,
            onClick = {},
            icon = painterResource(R.drawable.ic_description),
            badge = "PRO"
        )
        OptionCard(title = "Unavailable", description = null, selected = false, onClick = {}, enabled = false)
    }

    @Test
    fun emptyView() = captureComponent("empty_view") {
        EmptyView(
            title = "No PDFs yet",
            body = "PDFs you open or create will show up here.",
            actionText = "Open a PDF",
            onAction = {}
        )
    }
}
