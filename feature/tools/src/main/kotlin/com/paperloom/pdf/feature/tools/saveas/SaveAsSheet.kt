/**
 * The Save as sheet (`feature:tools`, P7.7; canvas `SaveAs`).
 *
 * [SaveAsSheet] is the entry the Result screen shows while a "Save to" is open: it owns the
 * [SaveAsViewModel], the system "Save to…" picker and (Android 9) the storage permission
 * launcher. [SaveAsSheetContent] is the stateless body: New copy / Replace original (only when
 * replacing is possible), the file name field with `.pdf`, the "already exists" line with Keep
 * both / Replace, the "Save to · Download/Paperloom" folder row and the Save button. No logic
 * here: every tap becomes a [SaveAsEvent].
 */
package com.paperloom.pdf.feature.tools.saveas

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.FileNameField
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SegmentedControl
import com.paperloom.pdf.core.ui.component.SettingsGroup
import com.paperloom.pdf.core.ui.component.SettingsRow
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.motion.shake
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.system.PDF_MIME_TYPE
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.R
import com.paperloom.pdf.core.model.settings.SaveLocation as DefaultSaveLocation
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Save as sheet for one output.
 *
 * @param request what to save (built by the Result screen).
 * @param onSaved the file was saved; the Result screen updates its card and removes the sheet.
 * @param onDismiss swiped away, back, scrim or ✕ (ignored while a save runs).
 * @param modifier applied to the sheet.
 * @param viewModel injected by Hilt on the Result screen's back-stack entry.
 */
@Composable
fun SaveAsSheet(
    request: SaveAsRequest,
    onSaved: (SaveAsEffect.Saved) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SaveAsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Reset the ViewModel once per opening of the sheet, but not again after a rotation (the
    // saveable flag survives it and is dropped when the sheet leaves the composition).
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(request) {
        if (!opened) {
            opened = true
            viewModel.onEvent(SaveAsEvent.Open(request))
        }
    }
    val createDocument = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PDF_MIME_TYPE)) {
        viewModel.onEvent(SaveAsEvent.FolderChosen(it?.toString()))
    }
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onEvent(SaveAsEvent.StoragePermissionResult(it))
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is SaveAsEffect.Saved -> onSaved(effect)
            is SaveAsEffect.CreateDocument -> createDocument.launch(effect.suggestedName)
            SaveAsEffect.RequestStoragePermission ->
                storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }
    AppBottomSheet(
        onDismissRequest = { if (!state.isSaving) onDismiss() },
        modifier = modifier,
        title = stringResource(R.string.save_as_title)
    ) {
        SaveAsSheetContent(state = state, onEvent = viewModel::onEvent)
    }
}

/**
 * Stateless body of the sheet (also used by previews).
 *
 * @param state what to show.
 * @param onEvent every tap and keystroke.
 * @param modifier position; fills the sheet's width.
 */
@Composable
fun SaveAsSheetContent(state: SaveAsUiState, onEvent: (SaveAsEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    val replacing = state.mode == SaveMode.ReplaceOriginal && state.canReplaceOriginal
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        if (state.canReplaceOriginal) {
            SegmentedControl(
                options = listOf(
                    stringResource(R.string.save_as_mode_copy),
                    stringResource(R.string.save_as_mode_replace)
                ),
                selectedIndex = state.mode.ordinal,
                onSelect = { onEvent(SaveAsEvent.ModeChanged(SaveMode.entries[it])) },
                enabled = !state.isSaving
            )
        }
        if (replacing) {
            ReplaceOriginalNote(state)
        } else {
            NewCopyFields(state = state, onEvent = onEvent)
        }
        PrimaryButton(
            text = stringResource(if (replacing) R.string.save_as_replace_original else R.string.save_as_save),
            onClick = { onEvent(SaveAsEvent.Save) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = spacing.xs),
            enabled = state.conflict == null || replacing,
            loading = state.isSaving
        )
    }
}

/** Name field, the conflict line with its two fixes, and the folder row. */
@Composable
private fun NewCopyFields(state: SaveAsUiState, onEvent: (SaveAsEvent) -> Unit) {
    val colors = PaperloomTheme.colors
    // One Column, so the function emits a single node (Compose rules: multiple emitters).
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        FileNameField(
            value = state.name,
            onValueChange = { onEvent(SaveAsEvent.NameChanged(it)) },
            label = stringResource(UiR.string.file_name_label),
            error = state.error,
            shakeTrigger = state.shakeTrigger,
            enabled = !state.isSaving,
            onDone = { onEvent(SaveAsEvent.Save) }
        )
        if (state.conflict != null) {
            Row(
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
            ) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_error_outline),
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.size(PaperloomTheme.sizes.iconSm)
                )
                Text(
                    text = stringResource(R.string.save_as_conflict),
                    style = PaperloomTheme.typography.labelMedium,
                    color = colors.error
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
                ConflictButton(
                    text = stringResource(R.string.save_as_keep_both),
                    content = colors.primaryStrong,
                    enabled = !state.isSaving,
                    onClick = { onEvent(SaveAsEvent.KeepBoth) }
                )
                ConflictButton(
                    text = stringResource(R.string.save_as_replace),
                    content = colors.error,
                    enabled = !state.isSaving,
                    onClick = { onEvent(SaveAsEvent.ReplaceExisting) }
                )
            }
        }
        SettingsGroup(contentPadding = PaperloomTheme.spacing.xxs) {
            SettingsRow(
                title = stringResource(R.string.save_as_folder),
                icon = painterResource(UiR.drawable.ic_folder),
                iconGradient = PaperloomTheme.gradients.folder,
                value = stringResource(
                    if (state.defaultLocation == DefaultSaveLocation.ASK) {
                        R.string.save_as_ask_location
                    } else {
                        R.string.result_location_downloads
                    }
                ),
                onClick = if (state.isSaving) null else ({ onEvent(SaveAsEvent.ChooseFolder) })
            )
        }
    }
}

/** "Overwrites Invoice.pdf with the result. This can't be undone." plus any save error. */
@Composable
private fun ReplaceOriginalNote(state: SaveAsUiState) {
    val colors = PaperloomTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
        Text(
            text = state.originalName?.let { stringResource(R.string.save_as_replace_note, it) }
                ?: stringResource(R.string.save_as_replace_note_unknown),
            style = PaperloomTheme.typography.bodyMedium,
            color = colors.contentMuted
        )
        state.error?.let { error ->
            Text(
                text = error.asString(),
                style = PaperloomTheme.typography.labelMedium,
                color = colors.error,
                modifier = Modifier
                    .shake(state.shakeTrigger)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}

/** Keep both / Replace: a small tonal button in the given colour (canvas: 36 dp tall). */
@Composable
private fun ConflictButton(
    text: String,
    content: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(PaperloomTheme.radii.md)
    Text(
        text = text,
        style = PaperloomTheme.typography.labelLarge,
        color = content,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScale(interaction)
            .height(PaperloomTheme.sizes.chipHeight)
            .clip(shape)
            .background(content.copy(alpha = TONAL_ALPHA))
            .debouncedClickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(),
                onClick = onClick
            )
            .padding(horizontal = PaperloomTheme.spacing.sm, vertical = PaperloomTheme.spacing.xs)
    )
}

/** Background opacity of the tonal conflict buttons (canvas: pale indigo / pale rose). */
private const val TONAL_ALPHA = 0.1f
