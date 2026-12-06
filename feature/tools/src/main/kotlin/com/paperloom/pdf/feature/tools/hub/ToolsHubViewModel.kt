/**
 * ViewModel of the Tools hub screen (`feature:tools`, P7.2; canvas `Tools`).
 *
 * Exposes the filtered tool list, selected chip, search query, recently used section, and one-off
 * effects (opening a tool, showing coming-soon snackbars).
 */
package com.paperloom.pdf.feature.tools.hub

import android.content.Context
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.library.ToolHistoryRepository
import com.paperloom.pdf.core.model.tool.ToolGroup
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.R as UiR
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.core.ui.theme.ToolCategory
import com.paperloom.pdf.core.ui.tool.category
import com.paperloom.pdf.core.ui.tool.iconRes
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.feature.tools.R
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Manages the state and user interactions of the Tools hub screen.
 *
 * @param context application context for localized tool name resolution.
 * @param toolHistoryRepository repository observing recently used tool keys.
 */
@HiltViewModel
class ToolsHubViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    toolHistoryRepository: ToolHistoryRepository
) : BaseViewModel<ToolsHubUiState, ToolsHubEvent, ToolsHubEffect>(ToolsHubUiState()) {

    private val queryState = MutableStateFlow("")
    private val chipState = MutableStateFlow(0)
    private val recentlyUsedState = MutableStateFlow<List<String>>(emptyList())

    init {
        viewModelScope.launch {
            toolHistoryRepository.observeRecentlyUsedTools(limit = MAX_RECENTLY_USED).collect { keys ->
                recentlyUsedState.value = keys
            }
        }
        viewModelScope.launch {
            combine(queryState, chipState, recentlyUsedState) { query, chipIndex, keys ->
                computeToolsHubUiState(
                    query = query,
                    chipIndex = chipIndex,
                    recentlyUsedKeys = keys,
                    getLocalizedName = { id -> context.getString(id.labelRes) }
                )
            }.collect { newState ->
                setState { newState }
            }
        }
    }

    override fun onEvent(event: ToolsHubEvent) {
        when (event) {
            is ToolsHubEvent.QueryChanged -> queryState.value = event.query
            is ToolsHubEvent.ChipSelected -> chipState.value = event.index
            is ToolsHubEvent.ToolClicked -> onToolClicked(event.id)
        }
    }

    private fun onToolClicked(id: ToolId) {
        val tool = ToolRegistry[id]
        if (tool.isAvailable || tool.isPro) {
            sendEffect(ToolsHubEffect.OpenTool(id))
        } else {
            val toolName = UiText.Resource(tool.id.labelRes)
            val message = UiText.Resource(UiR.string.tool_coming_soon_message, listOf(toolName))
            sendEffect(ToolsHubEffect.ShowMessage(message))
        }
    }

    private companion object {
        const val MAX_RECENTLY_USED = 4
    }
}

/**
 * Pure function that calculates the [ToolsHubUiState] for a given set of inputs.
 *
 * @param query search text.
 * @param chipIndex selected category chip (0 = All, 1..5 = group chips).
 * @param recentlyUsedKeys list of recently used tool keys from history.
 * @param getLocalizedName resolver for localized tool name strings for search matching.
 * @return the updated UI state.
 */
internal fun computeToolsHubUiState(
    query: String,
    chipIndex: Int,
    recentlyUsedKeys: List<String>,
    getLocalizedName: ((ToolId) -> String)? = null
): ToolsHubUiState {
    val q = query.trim().lowercase()
    val extraMatches = if (q.isNotEmpty() && getLocalizedName != null) {
        ToolRegistry.all.filter { getLocalizedName(it.id).lowercase().contains(q) }.map { it.id }.toSet()
    } else {
        emptySet()
    }
    val matchedTools = ToolRegistry.search(query, extraMatches)
    val groups = ToolGroup.entries
    val selectedGroup = if (chipIndex in 1..groups.size) groups[chipIndex - 1] else null

    val recentlyUsedTools = if (query.isBlank() && chipIndex == 0 && recentlyUsedKeys.isNotEmpty()) {
        ToolRegistry.recentlyUsed(recentlyUsedKeys).take(4)
    } else {
        emptyList()
    }

    val recentlyUsedSection = if (recentlyUsedTools.isNotEmpty()) {
        ToolsHubSection(
            titleRes = R.string.tools_recently_used,
            category = ToolCategory.Organize,
            tools = recentlyUsedTools.map { tool ->
                ToolsHubToolItem(
                    id = tool.id,
                    labelRes = tool.id.labelRes,
                    iconRes = tool.id.iconRes,
                    isPro = tool.isPro,
                    isAvailable = tool.isAvailable,
                    category = tool.group.category
                )
            }
        )
    } else {
        null
    }

    val sections = groups.filter { selectedGroup == null || it == selectedGroup }.mapNotNull { group ->
        val groupTools = matchedTools.filter { it.group == group }
        if (groupTools.isEmpty()) {
            null
        } else {
            ToolsHubSection(
                titleRes = group.labelRes,
                category = group.category,
                tools = groupTools.map { tool ->
                    ToolsHubToolItem(
                        id = tool.id,
                        labelRes = tool.id.labelRes,
                        iconRes = tool.id.iconRes,
                        isPro = tool.isPro,
                        isAvailable = tool.isAvailable,
                        category = null
                    )
                }
            )
        }
    }

    val noResults = query.isNotBlank() && sections.isEmpty()

    return ToolsHubUiState(
        query = query,
        selectedChipIndex = chipIndex,
        recentlyUsedSection = recentlyUsedSection,
        sections = sections,
        noResults = noResults
    )
}
