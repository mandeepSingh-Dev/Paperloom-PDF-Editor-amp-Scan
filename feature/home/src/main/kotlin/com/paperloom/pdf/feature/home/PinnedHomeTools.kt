/** Renders the user's pinned tools with the same tile treatment as the Tools hub. */
package com.paperloom.pdf.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.ToolGridCard
import com.paperloom.pdf.core.ui.component.ToolGridItem
import com.paperloom.pdf.core.ui.theme.ToolCategory
import com.paperloom.pdf.core.ui.tool.category
import com.paperloom.pdf.core.ui.tool.iconRes
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.feature.home.R

/** Shows pinned tools in the same order in which they were added to Home. */
@Composable
internal fun PinnedHomeTools(
    tools: List<ToolId>,
    onOpen: (ToolId) -> Unit,
    onInfo: ((ToolId) -> Unit)?
) {
    if (tools.isEmpty()) return
    ToolGridCard(
        title = stringResource(R.string.home_pinned_tools),
        category = ToolCategory.Organize,
        tools = tools.map { id ->
            val tool = ToolRegistry[id]
            ToolGridItem(
                label = stringResource(id.labelRes),
                icon = painterResource(id.iconRes),
                pro = tool.isPro,
                category = tool.group.category,
                onInfo = onInfo?.let { open -> { open(id) } },
                onClick = { onOpen(id) }
            )
        }
    )
}
