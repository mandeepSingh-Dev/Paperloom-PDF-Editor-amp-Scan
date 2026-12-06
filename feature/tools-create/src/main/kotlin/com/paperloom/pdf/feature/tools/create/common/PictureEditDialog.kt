/**
 * The crop / rotate editor for one picture (`feature:tools-create`, Phase 10: Images to PDF's
 * "Tap to crop or rotate", Scan review's Rotate / Crop).
 *
 * A full-screen dialog: ✕ (cancel) · "Edit image" · Done on top, the whole picture with the kit
 * `CropFrame` laid exactly over it in the middle, and Rotate left · Rotate right · Reset crop
 * underneath. Stateless: the screen's ViewModel holds the [PictureEdit] and applies it on Done, so
 * nothing changes in the list if the user cancels. The picture is drawn turned (kit `PhotoView`)
 * and the frame is in fractions of the turned picture, matching what `core:pdf` crops.
 */
package com.paperloom.pdf.feature.tools.create.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.model.tool.ImagePage
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.CropFrame
import com.paperloom.pdf.core.ui.component.PhotoView
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.system.PaperloomDialogBars
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.create.R
import kotlin.math.roundToInt
import com.paperloom.pdf.core.ui.R as UiR

/** Percent scale for the TalkBack crop description. */
private const val PERCENT = 100

/**
 * What the editor can do; one callback each so the dialog stays stateless.
 *
 * @property onRotateLeft quarter turn counter-clockwise.
 * @property onRotateRight quarter turn clockwise.
 * @property onCropChange the frame moved.
 * @property onResetCrop "Reset crop".
 * @property onDone keep the edits.
 * @property onCancel ✕ / back: drop the edits.
 */
class PictureEditActions(
    val onRotateLeft: () -> Unit,
    val onRotateRight: () -> Unit,
    val onCropChange: (CropRect) -> Unit,
    val onResetCrop: () -> Unit,
    val onDone: () -> Unit,
    val onCancel: () -> Unit
)

/**
 * Editor dialog.
 *
 * @param edit the picture and its edits so far.
 * @param actions what the buttons and the frame do.
 */
@Composable
fun PictureEditDialog(edit: PictureEdit, actions: PictureEditActions) {
    Dialog(
        onDismissRequest = actions.onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PaperloomDialogBars()
        PictureEditContent(edit = edit, actions = actions)
    }
}

/** The editor's layout (separate so previews can draw it without a dialog window). */
@Composable
internal fun PictureEditContent(edit: PictureEdit, actions: PictureEditActions, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconButton(
                icon = painterResource(UiR.drawable.ic_close),
                contentDescription = stringResource(R.string.create_edit_cancel),
                onClick = actions.onCancel
            )
            Text(
                text = stringResource(R.string.create_edit_title),
                style = PaperloomTheme.typography.titleMedium,
                color = colors.content,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            AppTextButton(text = stringResource(R.string.create_edit_done), onClick = actions.onDone)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(spacing.lg),
            contentAlignment = Alignment.Center
        ) {
            val frame = edit.frame
            val description = stringResource(
                R.string.create_edit_crop_description,
                (frame.width * PERCENT).roundToInt(),
                (frame.height * PERCENT).roundToInt()
            )
            // The frame takes the picture's exact bounds (PhotoView sizes itself to the picture).
            Box {
                PhotoView(
                    model = edit.page.uri,
                    contentDescription = null,
                    rotation = edit.page.rotation
                )
                CropFrame(
                    crop = frame,
                    onCropChange = actions.onCropChange,
                    contentDescription = description,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconButton(
                icon = painterResource(R.drawable.ic_rotate_left),
                contentDescription = stringResource(R.string.create_edit_rotate_left),
                onClick = actions.onRotateLeft
            )
            AppIconButton(
                icon = painterResource(UiR.drawable.ic_tool_rotate),
                contentDescription = stringResource(R.string.create_edit_rotate_right),
                onClick = actions.onRotateRight
            )
            Box(modifier = Modifier.weight(1f))
            SecondaryButton(
                text = stringResource(R.string.create_edit_reset_crop),
                onClick = actions.onResetCrop,
                enabled = edit.page.crop != null
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PictureEditPreview() {
    PaperloomTheme {
        PictureEditContent(
            edit = PictureEdit(key = 1, page = ImagePage(uri = "", crop = CropRect(0.1f, 0.1f, 0.9f, 0.8f))),
            actions = PictureEditActions({}, {}, {}, {}, {}, {})
        )
    }
}
