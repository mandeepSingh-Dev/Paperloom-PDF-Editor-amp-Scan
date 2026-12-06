/**
 * Annotate's bottom toolbar (`feature:annotate`, P11.3, canvas `Annotate`).
 *
 * A white sheet with rounded top corners: (while Shapes is active) a row of shape chips (kit
 * `ChipRow`), the colour row with the thickness slider and its "3 pt" value, and the seven tool
 * buttons in canvas order (the active one filled with the brand gradient). Colour and thickness
 * dim for tools that don't use them (Hand, Eraser). Stateless: every tap goes out as an
 * `AnnotateEvent`.
 *
 * P11.4: Highlight shows markup chips (Marker / Highlight / Underline / Strikethrough) and Note
 * shows place chips (Note, the four stamps, Picture), like Shapes' chips. The colour row is on for
 * every tool that draws or places, and for Hand when something is selected (recolours it); the
 * slider is the font size for Text and is off for snapped text markup.
 *
 * Touch targets: tool buttons are 48 dp. The colour dots keep the canvas' 30 dp size and 10 dp gaps
 * so the slider still fits on the row; Compose extends a small clickable's touch area to the 48 dp
 * minimum (ViewConfiguration.minimumTouchTargetSize) and picks the nearest dot when areas overlap.
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * The toolbar sheet.
 *
 * @param state the active tool, colour, shape and thickness.
 * @param onEvent receives every tap and slider move.
 * @param modifier position; the sheet pads itself for the navigation bar.
 */
@Composable
internal fun AnnotateToolbar(state: AnnotateUiState, onEvent: (AnnotateEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    val colors = PaperloomTheme.colors
    val shape = RoundedCornerShape(topStart = PaperloomTheme.radii.hero, topEnd = PaperloomTheme.radii.hero)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(PaperloomTheme.elevation.modal, shape)
            .background(colors.surface, shape)
            .navigationBarsPadding()
            .padding(start = spacing.md, end = spacing.md, top = spacing.md, bottom = spacing.md + spacing.xxs),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        ToolChips(state = state, onEvent = onEvent)
        PickerActions(state, onEvent)
        StyleRow(state = state, onEvent = onEvent)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AnnotateTool.entries.forEach { tool ->
                ToolButton(
                    tool = tool,
                    active = tool == state.tool,
                    onClick = { onEvent(AnnotateEvent.ToolSelected(tool)) }
                )
            }
        }
    }
}

@Composable
private fun PickerActions(state: AnnotateUiState, onEvent: (AnnotateEvent) -> Unit, modifier: Modifier = Modifier) {
    if (state.colorEnabled || state.tool == AnnotateTool.Note) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
            if (state.colorEnabled) {
                AppTextButton(
                    text = stringResource(R.string.annotate_colour_action),
                    onClick = { onEvent(AnnotatePanelEvent.Open(AnnotationPanel.Colour)) }
                )
            }
            if (state.tool == AnnotateTool.Note) {
                val chosen = state.panels.stamp
                val label = chosen?.let { it.label ?: stampLabels()[it.kind] }
                AppTextButton(
                    text = label ?: stringResource(R.string.annotate_list_stamps),
                    onClick = { onEvent(AnnotatePanelEvent.Open(AnnotationPanel.Stamps)) }
                )
            }
        }
    }
}

/** The chip row of the active tool: shapes, text markup kinds or things to place; none for others. */
@Composable
private fun ToolChips(state: AnnotateUiState, onEvent: (AnnotateEvent) -> Unit) {
    when (state.tool) {
        AnnotateTool.Shapes -> ChipRow(
            labels = ShapeChoice.entries.map { stringResource(it.label) },
            selectedIndex = state.shape.ordinal,
            onSelect = { onEvent(AnnotateEvent.ShapeSelected(ShapeChoice.entries[it])) }
        )
        AnnotateTool.Highlighter -> ChipRow(
            labels = MarkupChoice.entries.map { stringResource(it.label) },
            selectedIndex = state.markup.ordinal,
            onSelect = { onEvent(AnnotatePlaceEvent.MarkupSelected(MarkupChoice.entries[it])) }
        )
        AnnotateTool.Note -> ChipRow(
            labels = PlaceChoice.entries.map { stringResource(it.label) },
            selectedIndex = if (state.panels.stamp == null) state.place.ordinal else -1,
            onSelect = { onEvent(AnnotatePlaceEvent.PlaceSelected(PlaceChoice.entries[it])) }
        )
        else -> Unit
    }
}

/**
 * Colour dots, a divider, the thickness (or font size) slider and its value; each part is dimmed
 * when it doesn't apply to the active tool.
 */
@Composable
private fun StyleRow(state: AnnotateUiState, onEvent: (AnnotateEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    val colors = PaperloomTheme.colors
    val enabled = state.widthEnabled
    val colorEnabled = state.colorEnabled
    val tool = state.tool
    val thickness = stringResource(
        if (tool == AnnotateTool.Text) R.string.annotate_font_size else R.string.annotate_thickness
    )
    val widthText = state.widthLabel.asString()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm - spacing.xxs / 2)
    ) {
        InkColor.entries.forEach { color ->
            ColorDot(
                color = color,
                selected = color == state.color && state.panels.customArgb == null,
                enabled = colorEnabled,
                onClick = { onEvent(AnnotateEvent.ColorSelected(color)) }
            )
        }
        Box(
            modifier = Modifier
                .width(PaperloomTheme.sizes.border)
                .height(PaperloomTheme.sizes.icon)
                .background(colors.outlineSubtle)
        )
        Slider(
            value = if (enabled) state.widthPt else tool.defaultWidthPt,
            onValueChange = { onEvent(AnnotateEvent.WidthChanged(it)) },
            enabled = enabled,
            valueRange = if (enabled) tool.minWidthPt..tool.maxWidthPt else 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
                inactiveTrackColor = colors.surfaceVariant
            ),
            modifier = Modifier
                .weight(1f)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .semantics {
                    contentDescription = thickness
                    stateDescription = widthText
                }
        )
        Text(
            text = if (enabled) widthText else "",
            style = PaperloomTheme.typography.labelMedium,
            color = colors.contentMuted
        )
    }
}

/**
 * One colour dot (canvas: 30 dp). The selected one gets a white gap and a ring in its own colour,
 * drawn behind so the layout doesn't move.
 */
@Composable
private fun ColorDot(color: InkColor, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val sizes = PaperloomTheme.sizes
    val swatch = PaperloomTheme.inks.swatches[color.ordinal]
    val name = stringResource(color.label)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(sizes.annotateSwatch)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .pressScale(interaction)
            .drawBehind {
                if (selected) {
                    val ring = sizes.annotateSwatchRing.toPx()
                    val radius = size.minDimension / 2f + sizes.annotateSwatchGap.toPx() + ring / 2f
                    drawCircle(color = swatch, radius = radius, style = Stroke(width = ring))
                }
            }
            .clip(CircleShape)
            .background(swatch)
            .semantics { this.selected = selected }
            .debouncedClickable(
                enabled = enabled,
                onClickLabel = name,
                role = Role.RadioButton,
                interactionSource = interaction,
                onClick = onClick
            )
            .semantics { contentDescription = name }
    )
}

/** One tool button (canvas: 46 dp, radius 15): brand gradient when active, soft grey otherwise. */
@Composable
private fun ToolButton(tool: AnnotateTool, active: Boolean, onClick: () -> Unit) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    val label = stringResource(tool.label)
    val selectedText = stringResource(R.string.annotate_tool_selected)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pressScale(interaction)
            .size(sizes.annotateToolButton)
            .then(if (active) Modifier.shadow(PaperloomTheme.elevation.floating, shape) else Modifier)
            .background(
                if (active) PaperloomTheme.gradients.brand.linear() else SolidColor(colors.surfaceVariant),
                shape
            )
            .clip(shape)
            .debouncedClickable(
                onClickLabel = label,
                role = Role.Button,
                interactionSource = interaction,
                onClick = onClick
            )
            .semantics {
                contentDescription = label
                this.selected = active
                if (active) stateDescription = selectedText
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(tool.icon),
            contentDescription = null,
            tint = if (active) colors.onGradient else colors.content,
            modifier = Modifier.size(sizes.annotateToolIcon)
        )
    }
}

/** Opacity of the colour dots and the slider when they don't apply to the active tool. */
private const val DISABLED_ALPHA = 0.4f
