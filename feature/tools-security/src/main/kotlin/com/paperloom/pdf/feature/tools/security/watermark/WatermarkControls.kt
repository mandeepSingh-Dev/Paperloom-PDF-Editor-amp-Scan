/**
 * The Watermark screen's settings under the preview (`feature:tools-security`, P12.4, session 12D, canvas
 * `Watermark`).
 *
 * In canvas order: the Text / Image switch (kit `SegmentedControl`), the text chips (kit `ChipRow`: Confidential /
 * Draft / Copy / Sample / Custom…) or the picture button (kit `SecondaryButton`), Opacity (kit `SliderWithValue`),
 * Angle chips, then what the plan adds to the canvas: a 3 × 3 Position grid (disabled while the watermark repeats),
 * "Repeat across page" and "Behind page content" (kit `AppSwitch`). The "Your own text" dialog is kit
 * `TextEntryDialog`. All stateless: taps become [WatermarkEvent]s.
 */
package com.paperloom.pdf.feature.tools.security.watermark

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.paperloom.pdf.core.model.tool.WatermarkLayout
import com.paperloom.pdf.core.model.tool.WatermarkPosition
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.component.SegmentedControl
import com.paperloom.pdf.core.ui.component.SliderWithValue
import com.paperloom.pdf.core.ui.component.TextEntryDialog
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.security.R

/** Cells per row of the position grid. */
private const val GRID_COLUMNS = 3

/** Opacity of the position grid while "Repeat across page" makes it unused. */
private const val DISABLED_GRID_ALPHA = 0.4f

/**
 * Every setting under the preview.
 *
 * @param state what to show.
 * @param onEvent every tap.
 * @param modifier position.
 */
@Composable
internal fun WatermarkOptions(
    state: WatermarkUiState,
    onEvent: (WatermarkEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
        SegmentedControl(
            options = listOf(
                stringResource(R.string.watermark_kind_text),
                stringResource(R.string.watermark_kind_image)
            ),
            selectedIndex = state.kind.ordinal,
            onSelect = { index -> onEvent(WatermarkEvent.SelectKind(WatermarkKind.entries[index])) }
        )
        if (state.kind == WatermarkKind.Text) TextChips(state, onEvent) else PictureRow(state, onEvent)
        SliderWithValue(
            label = stringResource(R.string.watermark_opacity),
            value = state.opacity,
            valueText = state.opacityText.asString(),
            onValueChange = { onEvent(WatermarkLookEvent.SetOpacity(it)) },
            valueRange = WatermarkLayout.MIN_OPACITY..WatermarkLayout.MAX_OPACITY
        )
        AngleRow(state, onEvent)
        PositionSection(state, onEvent)
        AppSwitch(
            checked = state.tile,
            onCheckedChange = { onEvent(WatermarkLookEvent.SetTile(it)) },
            label = stringResource(R.string.watermark_tile),
            description = stringResource(R.string.watermark_tile_description)
        )
        AppSwitch(
            checked = state.behind,
            onCheckedChange = { onEvent(WatermarkLookEvent.SetBehind(it)) },
            label = stringResource(R.string.watermark_behind),
            description = stringResource(R.string.watermark_behind_description)
        )
        CustomTextDialog(state, onEvent)
    }
}

/** Confidential / Draft / Copy / Sample, then Custom… (or the user's words). */
@Composable
private fun TextChips(state: WatermarkUiState, onEvent: (WatermarkEvent) -> Unit) {
    val presets = WatermarkPreset.entries
    ChipRow(
        labels = presets.map { stringResource(it.labelRes) } + state.customLabel.asString(),
        selectedIndex = state.preset?.ordinal ?: presets.size,
        onSelect = { index ->
            val event = if (index < presets.size) {
                WatermarkTextEvent.SelectPreset(presets[index])
            } else {
                WatermarkTextEvent.OpenCustom
            }
            onEvent(event)
        }
    )
}

/** "Choose picture" / "Change picture" with a hint. */
@Composable
private fun PictureRow(state: WatermarkUiState, onEvent: (WatermarkEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
        SecondaryButton(
            text = stringResource(
                if (state.imageUri == null) R.string.watermark_choose_picture else R.string.watermark_change_picture
            ),
            onClick = { onEvent(WatermarkEvent.PickImage) }
        )
        Text(
            text = stringResource(R.string.watermark_picture_hint),
            style = PaperloomTheme.typography.bodySmall,
            color = PaperloomTheme.colors.contentMuted
        )
    }
}

/** "Angle" with the 0° / −35° / 45° / 90° chips. */
@Composable
private fun AngleRow(state: WatermarkUiState, onEvent: (WatermarkEvent) -> Unit) {
    val angles = WatermarkLayout.ANGLES
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
    ) {
        Text(
            text = stringResource(R.string.watermark_angle_label),
            style = PaperloomTheme.typography.labelLarge,
            color = PaperloomTheme.colors.content
        )
        ChipRow(
            labels = angles.map { stringResource(R.string.watermark_angle, it) },
            selectedIndex = angles.indexOf(state.angle),
            onSelect = { index -> onEvent(WatermarkLookEvent.SelectAngle(angles[index])) }
        )
    }
}

/** "Position" and the 3 × 3 grid of dots on a page-coloured square; unused (dimmed) while tiling. */
@Composable
private fun PositionSection(state: WatermarkUiState, onEvent: (WatermarkEvent) -> Unit) {
    val enabled = !state.tile
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.watermark_position),
                style = PaperloomTheme.typography.labelLarge,
                color = PaperloomTheme.colors.content
            )
            if (!enabled) {
                Text(
                    text = stringResource(R.string.watermark_position_tiled),
                    style = PaperloomTheme.typography.bodySmall,
                    color = PaperloomTheme.colors.contentMuted
                )
            }
        }
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(PaperloomTheme.radii.md))
                .background(PaperloomTheme.colors.surfaceVariant)
                .selectableGroup()
        ) {
            WatermarkPosition.entries.chunked(GRID_COLUMNS).forEach { row ->
                Row {
                    row.forEach { position ->
                        PositionCell(position, position == state.position, enabled) {
                            onEvent(WatermarkLookEvent.SelectPosition(position))
                        }
                    }
                }
            }
        }
    }
}

/** One 48 dp cell of the position grid with its dot (filled when chosen). */
@Composable
private fun PositionCell(position: WatermarkPosition, isSelected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val label = stringResource(position.labelRes)
    val interaction = remember { MutableInteractionSource() }
    val dotColor = if (isSelected) colors.primary else colors.outline
    Box(
        modifier = Modifier
            .size(PaperloomTheme.spacing.minTouchTarget)
            .pressScale(interaction)
            .debouncedClickable(
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interaction,
                onClick = onClick
            )
            .semantics {
                selected = isSelected
                contentDescription = label
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(PaperloomTheme.sizes.watermarkPositionDot)
                .clip(CircleShape)
                .background(if (enabled) dotColor else dotColor.copy(alpha = DISABLED_GRID_ALPHA))
        )
    }
}

/** "Your own text" while [WatermarkUiState.customDraft] is set. */
@Composable
private fun CustomTextDialog(state: WatermarkUiState, onEvent: (WatermarkEvent) -> Unit) {
    val draft = state.customDraft ?: return
    TextEntryDialog(
        title = stringResource(R.string.watermark_custom_title),
        value = draft,
        onValueChange = { onEvent(WatermarkTextEvent.CustomDraftChange(it)) },
        confirmText = stringResource(R.string.watermark_custom_confirm),
        onConfirm = { onEvent(WatermarkTextEvent.ConfirmCustom) },
        onDismissRequest = { onEvent(WatermarkTextEvent.DismissCustom) },
        placeholder = stringResource(R.string.watermark_custom_hint),
        confirmEnabled = draft.isNotBlank()
    )
}

/** TalkBack name of a grid cell. */
private val WatermarkPosition.labelRes: Int
    get() = when (this) {
        WatermarkPosition.TopLeft -> R.string.watermark_position_top_left
        WatermarkPosition.TopCenter -> R.string.watermark_position_top
        WatermarkPosition.TopRight -> R.string.watermark_position_top_right
        WatermarkPosition.CenterLeft -> R.string.watermark_position_left
        WatermarkPosition.Center -> R.string.watermark_position_center
        WatermarkPosition.CenterRight -> R.string.watermark_position_right
        WatermarkPosition.BottomLeft -> R.string.watermark_position_bottom_left
        WatermarkPosition.BottomCenter -> R.string.watermark_position_bottom
        WatermarkPosition.BottomRight -> R.string.watermark_position_bottom_right
    }
