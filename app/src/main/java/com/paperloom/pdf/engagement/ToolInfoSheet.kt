/** Tool details and user-managed Home shortcuts. */
package com.paperloom.pdf.engagement

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.model.tool.AcceptedFiles
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.labelRes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Reads Home shortcuts and applies explicit pin or unpin changes. */
@HiltViewModel
internal class ToolInfoViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {
    /** Ordered keys already pinned to Home. */
    val pinned = settings.settings.map { it.pinnedToolKeys }.distinctUntilChanged()
    private val mutableError = MutableStateFlow<AppError?>(null)

    /** Last failure to save the user's pin choice. */
    val error = mutableError.asStateFlow()

    /** Updates one tool id atomically without changing the order of other tools. */
    fun setPinned(id: ToolId, isPinned: Boolean) {
        mutableError.value = null
        viewModelScope.launch {
            val result = settings.update { current ->
                val next = if (isPinned) (current.pinnedToolKeys + id.key).distinct() else current.pinnedToolKeys - id.key
                current.copy(pinnedToolKeys = next)
            }
            if (result is AppResult.Failure) mutableError.value = result.error
        }
    }
}

/** Shows what the selected tool does, its inputs and its persisted Home shortcut. */
@Composable
internal fun ToolInfoSheet(
    id: ToolId,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    viewModel: ToolInfoViewModel = hiltViewModel()
) {
    val tool = ToolRegistry[id]
    val pinned by viewModel.pinned.collectAsStateWithLifecycle(initialValue = emptyList())
    val error by viewModel.error.collectAsStateWithLifecycle()
    val isPinned = id.key in pinned
    AppBottomSheet(onDismissRequest = onDismiss, title = stringResource(id.labelRes)) {
        Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
            ToolFacts(tool)
            error?.let { Text(it.toUiMessage().title.asString(), color = PaperloomTheme.colors.error) }
            if (tool.isAvailable) {
                SecondaryButton(
                    stringResource(if (isPinned) R.string.batch_e_unpin else R.string.batch_e_pin),
                    { viewModel.setPinned(id, !isPinned) },
                    modifier = Modifier.fillMaxWidth()
                )
                PrimaryButton(stringResource(R.string.batch_e_open_tool), onOpen, modifier = Modifier.fillMaxWidth())
            } else {
                Text(stringResource(R.string.batch_e_unavailable))
            }
        }
    }
}

@Composable
private fun ToolFacts(tool: Tool) {
    Text(stringResource(tool.group.labelRes), style = PaperloomTheme.typography.labelLarge)
    Text(stringResource(tool.id.descriptionRes))
    val requirements = when {
        tool.minFiles == 0 -> stringResource(R.string.batch_e_no_source_pdf)
        tool.maxFiles == 1 -> stringResource(R.string.batch_e_one_pdf)
        else -> pluralStringResource(R.plurals.batch_e_needs_files, tool.minFiles, tool.minFiles)
    }
    Text(requirements, style = PaperloomTheme.typography.labelLarge)
    when (tool.accepts) {
        AcceptedFiles.EncryptedOnly -> Text(stringResource(R.string.batch_e_encrypted_only))
        AcceptedFiles.NotEncrypted -> Text(stringResource(R.string.batch_e_unencrypted_only))
        AcceptedFiles.Any -> Unit
    }
    when (tool.id) {
        ToolId.Translate -> Text(stringResource(R.string.batch_e_tool_language_pack))
        ToolId.Scan -> Text(stringResource(R.string.batch_e_tool_play_services))
        else -> Text(stringResource(R.string.batch_e_tool_offline))
    }
}
