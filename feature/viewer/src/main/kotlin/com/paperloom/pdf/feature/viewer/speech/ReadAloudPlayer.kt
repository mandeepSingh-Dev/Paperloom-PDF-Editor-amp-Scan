/**
 * Canvas-style Read aloud player (feature:viewer, P15.6).
 */
package com.paperloom.pdf.feature.viewer.speech

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.motion.rememberDebouncedOnClick
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.viewer.R
import java.text.NumberFormat
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Displays [player] and dispatches [onAction] without holding document text.
 * @param modifier positions the player card over the Viewer.
 */
@Composable
internal fun ReadAloudPlayer(
    player: ReadAloudState,
    onAction: (SpeechAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    AnimatedMeshGradient(modifier.clip(RoundedCornerShape(PaperloomTheme.radii.xl))) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            PlayerHeader(player, onAction)
            val error = player.error
            if (error != null) {
                Text(
                    text = stringResource(
                        R.string.viewer_speech_error,
                        error.body.asString(),
                        error.codeLabel.asString()
                    ),
                    style = PaperloomTheme.typography.bodySmall,
                    color = colors.onGradient
                )
            } else {
                LinearProgressIndicator(
                    progress = { player.progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.onGradient,
                    trackColor = colors.onGradient.copy(alpha = PlayerLook.TRACK_ALPHA)
                )
                PlaybackControls(player, onAction)
            }
        }
    }
}

@Composable
private fun PlayerHeader(player: ReadAloudState, onAction: (SpeechAction) -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_speech_volume),
            contentDescription = null,
            tint = colors.onGradient
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.viewer_speech_title),
                style = PaperloomTheme.typography.titleSmall,
                color = colors.onGradient
            )
            val subtitle = if (player.phase == SpeechPhase.Loading) stringResource(R.string.viewer_speech_loading)
            else stringResource(R.string.viewer_speech_page, player.pageIndex + 1)
            Text(text = subtitle, style = PaperloomTheme.typography.bodySmall, color = colors.onGradient)
        }
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_close),
            contentDescription = stringResource(R.string.viewer_speech_close),
            tint = colors.onGradient,
            onClick = { onAction(SpeechAction.Stop) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaybackControls(
    player: ReadAloudState,
    onAction: (SpeechAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = PaperloomTheme.colors.onGradient
    val ready = player.phase != SpeechPhase.Loading
    val playing = player.phase == SpeechPhase.Playing
    val speed = NumberFormat.getNumberInstance().format(player.speed)
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        AppTextButton(
            text = stringResource(R.string.viewer_speech_speed, speed),
            color = ink,
            enabled = ready,
            onClick = { onAction(SpeechAction.ChangeSpeed) }
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayerIcon(R.drawable.ic_speech_previous, R.string.viewer_speech_previous, ready) {
                onAction(SpeechAction.Previous)
            }
            val shape = PaperloomTheme.radii.pill
            AppIconButton(
                icon = painterResource(if (playing) R.drawable.ic_speech_pause else R.drawable.ic_speech_play),
                contentDescription = stringResource(
                    if (playing) R.string.viewer_speech_pause else R.string.viewer_speech_play
                ),
                modifier = Modifier.background(ink, shape),
                tint = PaperloomTheme.colors.heroBase,
                enabled = ready,
                onClick = { onAction(if (playing) SpeechAction.Pause else SpeechAction.Play) }
            )
            PlayerIcon(R.drawable.ic_speech_next, R.string.viewer_speech_next, ready) { onAction(SpeechAction.Next) }
        }
        VoiceMenu(player, onAction)
    }
}

@Composable
private fun PlayerIcon(
    icon: Int,
    label: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    AppIconButton(
        icon = painterResource(icon),
        contentDescription = stringResource(label),
        tint = PaperloomTheme.colors.onGradient,
        enabled = enabled,
        modifier = modifier,
        onClick = onClick
    )
}

@Composable
private fun VoiceMenu(player: ReadAloudState, onAction: (SpeechAction) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        AppTextButton(
            text = stringResource(R.string.viewer_speech_voice),
            color = PaperloomTheme.colors.onGradient,
            enabled = player.voices.isNotEmpty() && player.phase != SpeechPhase.Loading,
            onClick = { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            player.voices.forEach { voice ->
                DropdownMenuItem(
                    text = {
                        val choice = if (voice.showVariant) {
                            stringResource(R.string.viewer_speech_voice_variant, voice.label, voice.id)
                        } else {
                            voice.label
                        }
                        val label = if (voice.id == player.voice) {
                            stringResource(R.string.viewer_speech_voice_selected, choice)
                        } else {
                            choice
                        }
                        Text(label)
                    },
                    onClick = rememberDebouncedOnClick {
                        expanded = false
                        onAction(SpeechAction.SelectVoice(voice.id))
                    }
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun ReadAloudPreview(modifier: Modifier = Modifier) {
    PaperloomTheme {
        ReadAloudPlayer(ReadAloudState(0, SpeechPhase.Playing), {}, modifier)
    }
}

@PreviewLightDark
@Composable
private fun ReadAloudPreparingPreview(modifier: Modifier = Modifier) {
    PaperloomTheme { ReadAloudPlayer(ReadAloudState(0), {}, modifier) }
}

@PreviewLightDark
@Composable
private fun ReadAloudErrorPreview(modifier: Modifier = Modifier) {
    PaperloomTheme {
        ReadAloudPlayer(ReadAloudState(0, SpeechPhase.Error, error = AppError.NoText().toUiMessage()), {}, modifier)
    }
}

private object PlayerLook {
    const val TRACK_ALPHA = 0.25f
}
