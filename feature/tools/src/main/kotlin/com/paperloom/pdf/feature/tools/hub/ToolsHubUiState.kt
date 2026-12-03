/**
 * State and contracts of the Tools hub screen (`feature:tools`, P7.2, canvas `Tools`).
 */
package com.paperloom.pdf.feature.tools.hub

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.theme.ToolCategory

/**
 * State of the Tools hub screen (`feature:tools`, P7.2, canvas `Tools`).
 *
 * @property query search text typed by the user.
 * @property selectedChipIndex selected category chip (0 = All, 1..5 = group chips).
 * @property recentlyUsedSection section showing recently used tools (at most 4); null when blank/filtered.
 * @property sections visible group sections with their matching tools.
 * @property noResults true when a search/filter produces no matching tools.
 */
@Immutable
data class ToolsHubUiState(
    val query: String = "",
    val selectedChipIndex: Int = 0,
    val recentlyUsedSection: ToolsHubSection? = null,
    val sections: List<ToolsHubSection> = emptyList(),
    val noResults: Boolean = false,
)

/**
 * One section in the Tools hub grid.
 *
 * @property titleRes section header string resource.
 * @property category tool category for section bar and default tile colours.
 * @property tools tools displayed in this section.
 */
@Immutable
data class ToolsHubSection(
    @param:StringRes val titleRes: Int,
    val category: ToolCategory,
    val tools: List<ToolsHubToolItem>
)

/**
 * Visual model of one tool tile in the hub.
 *
 * @property id unique tool identifier.
 * @property labelRes string resource for tool name.
 * @property iconRes drawable resource for stroke icon.
 * @property isPro whether to display the PRO badge.
 * @property isAvailable whether the tool is implemented or coming soon.
 * @property category optional category override for tiles in "Recently used".
 */
@Immutable
data class ToolsHubToolItem(
    val id: ToolId,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
    val isPro: Boolean,
    val isAvailable: Boolean,
    val category: ToolCategory? = null
)

/** User actions on the Tools hub screen. */
sealed interface ToolsHubEvent {
    /** User typed [query] into the search field. */
    data class QueryChanged(val query: String) : ToolsHubEvent

    /** User tapped a category chip at [index]. */
    data class ChipSelected(val index: Int) : ToolsHubEvent

    /** User tapped a tool tile with [id]. */
    data class ToolClicked(val id: ToolId) : ToolsHubEvent
}

/** One-off UI effects from the Tools hub screen. */
sealed interface ToolsHubEffect {
    /** Open an available tool [id] via navigation callback. */
    data class OpenTool(val id: ToolId) : ToolsHubEffect

    /** Show a snackbar [message] for an unavailable tool. */
    data class ShowMessage(val message: UiText) : ToolsHubEffect
}
