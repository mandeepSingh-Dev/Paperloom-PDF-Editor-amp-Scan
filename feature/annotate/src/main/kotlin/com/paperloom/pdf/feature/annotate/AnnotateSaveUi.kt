/**
 * The save flow's UI on the Annotate screen (`feature:annotate`, P11.6, canvas `Annotate`,
 * `SaveOptions`, `DiscardDialog`).
 *
 * - [SavePill]: the gradient "Save" pill of the top bar, with a coral dot while anything is unsaved.
 * - [SaveOptionsSheet]: kit `AppBottomSheet` "Save changes" with two kit `OptionCard`s (overwrite /
 *   save as copy), the copy's kit `FileNameField`, a "Flatten annotations" kit `AppSwitch` and the
 *   kit `PrimaryButton` (shows progress while saving).
 * - [SaveChangesDialog]: ✕ / back with unsaved annotations — "Save your changes?" with Save,
 *   Discard and Keep editing (three buttons, so not the two-button kit `AppDialog`).
 * - [RestoreDraftDialog]: after a crash, offers the auto-saved draft back. It can't be dismissed by
 *   tapping outside: the choice decides whether the draft is kept.
 *
 * All stateless: they render `AnnotateUiState` parts and send `AnnotateSaveEvent`s.
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.DialogProperties
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.FileNameField
import com.paperloom.pdf.core.ui.component.OptionCard
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * The top bar's Save pill (canvas: 38 dp tall, brand gradient, coral dot at the top right while
 * there are unsaved changes). The touch target is 48 dp.
 *
 * @param unsaved shows the dot (and says so to TalkBack).
 * @param onClick opens the save options sheet; debounced.
 * @param modifier position in the top bar.
 */
@Composable
internal fun SavePill(unsaved: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val spacing = PaperloomTheme.spacing
    val interaction = remember { MutableInteractionSource() }
    val description = stringResource(if (unsaved) R.string.annotate_save_unsaved else R.string.annotate_save)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = spacing.minTouchTarget, minHeight = spacing.minTouchTarget)
            .pressScale(interaction)
            .debouncedClickable(interactionSource = interaction, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        Box {
            Box(
                modifier = Modifier
                    .height(sizes.annotateSavePill)
                    .background(PaperloomTheme.gradients.brand.linear(), PaperloomTheme.radii.pill)
                    .padding(horizontal = spacing.md + spacing.xxs / 2),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.annotate_save),
                    style = PaperloomTheme.typography.labelLarge,
                    color = colors.onGradient
                )
            }
            if (unsaved) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = sizes.annotateSaveDotRing, y = -sizes.annotateSaveDotRing)
                        .size(sizes.annotateSaveDot)
                        .background(colors.accent, CircleShape)
                        .border(sizes.annotateSaveDotRing, colors.surface, CircleShape)
                )
            }
        }
    }
}

/**
 * "Save changes" (canvas `SaveOptions`).
 *
 * @param sheet what the sheet shows.
 * @param isSaving a save is running: inputs are disabled and the button shows progress.
 * @param onEvent receives the sheet's events.
 */
@Composable
internal fun SaveOptionsSheet(sheet: SaveSheet, isSaving: Boolean, onEvent: (AnnotateEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    // Stamps are written with the labels the user sees (their language), read here from strings.xml.
    val stampLabels = PlaceChoice.entries
        .mapNotNull { choice -> choice.stamp?.let { it to stringResource(choice.label) } }
        .toMap()
    val confirm = { onEvent(AnnotateSaveEvent.SaveConfirmed(stampLabels)) }
    AppBottomSheet(
        onDismissRequest = { onEvent(AnnotateSaveEvent.SheetDismissed) },
        title = stringResource(R.string.annotate_save_title)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            SaveModeCards(mode = sheet.mode, enabled = !isSaving, onEvent = onEvent)
            if (sheet.mode == SaveMode.Copy) {
                FileNameField(
                    value = sheet.name,
                    onValueChange = { onEvent(AnnotateSaveEvent.NameChanged(it)) },
                    label = stringResource(R.string.annotate_save_name),
                    error = sheet.nameError,
                    shakeTrigger = sheet.shakeTrigger,
                    enabled = !isSaving,
                    onDone = confirm
                )
            }
            AppSwitch(
                checked = sheet.flatten,
                onCheckedChange = { onEvent(AnnotateSaveEvent.FlattenChanged(it)) },
                label = stringResource(R.string.annotate_save_flatten),
                description = stringResource(R.string.annotate_save_flatten_body),
                enabled = !isSaving
            )
            PrimaryButton(
                text = stringResource(
                    if (sheet.mode == SaveMode.Copy) R.string.annotate_save_copy_button else R.string.annotate_save
                ),
                onClick = confirm,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.xs),
                loading = isSaving
            )
        }
    }
}

/** The two option cards: "Save" (overwrite) and "Save as copy" (one column, one emitter). */
@Composable
private fun SaveModeCards(
    mode: SaveMode,
    enabled: Boolean,
    onEvent: (AnnotateEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        OptionCard(
            title = stringResource(R.string.annotate_save_overwrite),
            description = stringResource(R.string.annotate_save_overwrite_body),
            selected = mode == SaveMode.Overwrite,
            onClick = { onEvent(AnnotateSaveEvent.ModeSelected(SaveMode.Overwrite)) },
            enabled = enabled
        )
        OptionCard(
            title = stringResource(R.string.annotate_save_copy),
            description = stringResource(R.string.annotate_save_copy_body),
            selected = mode == SaveMode.Copy,
            onClick = { onEvent(AnnotateSaveEvent.ModeSelected(SaveMode.Copy)) },
            enabled = enabled
        )
    }
}

/**
 * "Save your changes?" (canvas `DiscardDialog`): Save opens the save options sheet (and the screen
 * closes after saving), Discard leaves without saving, Keep editing (or back / outside) stays.
 *
 * @param unsavedCount the number in "You have 4 unsaved changes in this file."
 * @param onEvent receives the buttons' events.
 */
@Composable
internal fun SaveChangesDialog(unsavedCount: Int, onEvent: (AnnotateEvent) -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    SaveDialogFrame(
        title = stringResource(R.string.annotate_discard_title),
        body = pluralStringResource(R.plurals.annotate_save_changes_body, unsavedCount, unsavedCount) + " " +
            stringResource(R.string.annotate_discard_body),
        onDismissRequest = { onEvent(AnnotateEvent.DismissDiscard) },
        dismissOnClickOutside = true
    ) {
        PrimaryButton(
            text = stringResource(R.string.annotate_save),
            onClick = { onEvent(AnnotateSaveEvent.SaveFromDiscard) },
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTextButton(
                text = stringResource(R.string.annotate_discard_confirm),
                onClick = { onEvent(AnnotateEvent.ConfirmDiscard) },
                modifier = Modifier.weight(1f),
                color = colors.accent
            )
            SecondaryButton(
                text = stringResource(R.string.annotate_discard_keep),
                onClick = { onEvent(AnnotateEvent.DismissDiscard) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * "Restore unsaved annotations?" after a crash or a killed app (P11.6 draft).
 *
 * @param onEvent receives Restore / Discard.
 */
@Composable
internal fun RestoreDraftDialog(onEvent: (AnnotateEvent) -> Unit) {
    SaveDialogFrame(
        title = stringResource(R.string.annotate_restore_title),
        body = stringResource(R.string.annotate_restore_body),
        // Back or a tap outside must not decide whether the draft is deleted.
        onDismissRequest = {},
        dismissOnClickOutside = false
    ) {
        PrimaryButton(
            text = stringResource(R.string.annotate_restore_confirm),
            onClick = { onEvent(AnnotateSaveEvent.RestoreDraft) },
            modifier = Modifier.fillMaxWidth()
        )
        AppTextButton(
            text = stringResource(R.string.annotate_restore_discard),
            onClick = { onEvent(AnnotateSaveEvent.DiscardDraft) },
            modifier = Modifier.fillMaxWidth(),
            color = PaperloomTheme.colors.accent
        )
    }
}

/**
 * Shared layout of the two dialogs: amber gradient pen tile, centred title and body, then the
 * buttons (canvas `DiscardDialog`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SaveDialogFrame(
    title: String,
    body: String,
    onDismissRequest: () -> Unit,
    dismissOnClickOutside: Boolean,
    buttons: @Composable ColumnScope.() -> Unit
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = dismissOnClickOutside,
            dismissOnClickOutside = dismissOnClickOutside
        )
    ) {
        Surface(
            shape = RoundedCornerShape(PaperloomTheme.radii.xl),
            color = colors.surface,
            contentColor = colors.content,
            shadowElevation = PaperloomTheme.elevation.modal
        ) {
            Column(
                modifier = Modifier.padding(spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                SaveDialogIcon()
                Text(
                    text = title,
                    modifier = Modifier.semantics { heading() },
                    style = PaperloomTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = body,
                    style = PaperloomTheme.typography.bodyMedium,
                    color = colors.contentMuted,
                    textAlign = TextAlign.Center
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    content = buttons
                )
            }
        }
    }
}

/** The dialogs' amber gradient tile with a pen (canvas: 56 dp); decorative. */
@Composable
private fun SaveDialogIcon(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(PaperloomTheme.sizes.saveChangesIcon)
            .background(PaperloomTheme.gradients.folder.linear(), RoundedCornerShape(PaperloomTheme.radii.lg)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_annotate_pen),
            contentDescription = null,
            tint = PaperloomTheme.colors.onGradient
        )
    }
}
