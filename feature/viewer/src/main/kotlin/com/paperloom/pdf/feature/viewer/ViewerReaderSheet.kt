/**
 * Reader settings sheet for PDF viewing (feature:viewer, P15.3).
 */
package com.paperloom.pdf.feature.viewer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.model.settings.ReaderLayout
import com.paperloom.pdf.core.model.settings.ReaderPreferences
import com.paperloom.pdf.core.model.settings.ReaderTheme
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.SegmentedControl
import com.paperloom.pdf.core.ui.component.SliderWithValue
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlin.math.roundToInt

/**
 * Shows the Reader controls for [settings] and [keepAwake], sending changes through [onEvent].
 * @param error a catalogue message when saving the setting fails.
 * @param modifier applied to the shared bottom sheet.
 */
@Composable
internal fun ViewerReaderSheet(
    settings: ReaderPreferences,
    keepAwake: Boolean,
    error: UiMessage?,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    AppBottomSheet(
        title = stringResource(R.string.viewer_reader_title),
        onDismissRequest = { onEvent(ReaderSettingEvent.Close) },
        modifier = modifier
    ) {
        ReaderControls(settings, keepAwake, error, onEvent, modifier = Modifier.verticalScroll(rememberScrollState()))
    }
}

@Composable
private fun ReaderControls(
    settings: ReaderPreferences,
    keepAwake: Boolean,
    error: UiMessage?,
    onEvent: (ViewerEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    var brightness by remember(settings.brightness, error) { mutableStateOf(settings.brightness) }
    ViewerReaderDialogWindow(brightness, keepAwake)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        if (error != null) {
            val context = LocalContext.current
            Text(
                text = stringResource(
                    R.string.viewer_reader_error,
                    error.body.asString(context),
                    error.codeLabel.asString(context)
                ),
                color = PaperloomTheme.colors.error,
                style = PaperloomTheme.typography.bodyMedium
            )
        }
        ReaderSwatches(settings.theme) { onEvent(ReaderSettingEvent.Theme(it)) }
        Text(
            text = stringResource(R.string.viewer_reader_scroll),
            style = PaperloomTheme.typography.labelLarge
        )
        SegmentedControl(
            options = listOf(
                stringResource(R.string.viewer_reader_vertical),
                stringResource(R.string.viewer_reader_horizontal),
                stringResource(R.string.viewer_reader_single_page)
            ),
            selectedIndex = settings.layout.ordinal,
            onSelect = { onEvent(ReaderSettingEvent.Layout(ReaderLayout.entries[it])) }
        )
        ReaderBrightness(
            brightness = brightness,
            onPreview = { brightness = it },
            onCommit = { onEvent(ReaderSettingEvent.Brightness(brightness)) }
        )
        AppSwitch(
            checked = keepAwake,
            label = stringResource(R.string.viewer_reader_keep_awake),
            onCheckedChange = { onEvent(ReaderSettingEvent.KeepAwake(it)) }
        )
        AppTextButton(
            text = stringResource(R.string.viewer_speech_start),
            onClick = { onEvent(ViewerSpeechEvent.Start) }
        )
    }
}

@Composable
private fun ReaderBrightness(
    brightness: Float?,
    onPreview: (Float?) -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        SliderWithValue(
            label = stringResource(R.string.viewer_reader_brightness),
            value = brightness ?: ReaderSlider.DEFAULT_POSITION,
            valueText = if (brightness == null) stringResource(R.string.viewer_reader_system)
            else stringResource(R.string.viewer_reader_percent, (brightness * ReaderSlider.PERCENT).roundToInt()),
            onValueChange = { onPreview(it) },
            onValueChangeFinished = onCommit
        )
        if (brightness != null) {
            AppTextButton(
                text = stringResource(R.string.viewer_reader_reset_brightness),
                onClick = {
                    onPreview(null)
                    onCommit()
                }
            )
        }
    }
}

@Composable
private fun ReaderSwatches(
    current: ReaderTheme,
    modifier: Modifier = Modifier,
    onSelect: (ReaderTheme) -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
    ) {
        ReaderTheme.entries.forEach { theme ->
            ReaderSwatch(theme, theme == current, { onSelect(theme) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ReaderSwatch(
    theme: ReaderTheme,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val reader = theme.colors()
    val shape = RoundedCornerShape(PaperloomTheme.radii.md)
    val interaction = remember { MutableInteractionSource() }
    val label = stringResource(
        when (theme) {
            ReaderTheme.DEFAULT -> R.string.viewer_reader_default
            ReaderTheme.NIGHT -> R.string.viewer_reader_night
            ReaderTheme.SEPIA -> R.string.viewer_reader_sepia
            ReaderTheme.DARK_GREY -> R.string.viewer_reader_dark_grey
        }
    )
    Column(
        modifier = modifier
            .pressScale(interaction)
            .debouncedClickable(interactionSource = interaction, role = Role.RadioButton, onClick = onClick)
            .semantics { selected = active },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PaperloomTheme.spacing.minTouchTarget)
                .background(reader.paper, shape)
                .border(PaperloomTheme.sizes.border, if (active) colors.primary else colors.outlineSubtle, shape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.viewer_reader_swatch),
                color = reader.ink,
                style = PaperloomTheme.typography.titleMedium
            )
        }
        Text(text = label, style = PaperloomTheme.typography.labelMedium, color = colors.content)
    }
}

@PreviewLightDark
@Composable
private fun ReaderControlsPreview(modifier: Modifier = Modifier) {
    PaperloomTheme { ReaderControls(ReaderPreferences(), false, null, {}, modifier) }
}

private object ReaderSlider {
    const val DEFAULT_POSITION = 0.5f
    const val PERCENT = 100
}
