/**
 * Tinted notice card (`core:ui`, kit component, Phase 9, ADR-009).
 *
 * One short message with an icon on a soft tone-coloured card: the amber "If you forget this
 * password, the file can't be opened" on Protect and the green "The new copy will open without a
 * password" on Unlock (canvas `Protect`, `Unlock`). Stateless and not clickable; reads as one
 * block with TalkBack. Colours come from the theme's status colours, so it works in dark mode.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** The look of a [NoticeCard]. */
enum class NoticeTone {
    /** Neutral information (brand colour). */
    Info,

    /** Good news ("will open without a password"). */
    Success,

    /** Something to take seriously ("can't be recovered"). */
    Warning
}

/** Card fill = tone colour at this opacity. */
private const val FILL_ALPHA = 0.10f

/** Card border = tone colour at this opacity. */
private const val BORDER_ALPHA = 0.35f

/**
 * Notice card.
 *
 * @param text the message (one or two sentences).
 * @param modifier position; fills the width.
 * @param tone colour and icon.
 */
@Composable
fun NoticeCard(text: String, modifier: Modifier = Modifier, tone: NoticeTone = NoticeTone.Info) {
    val colors = PaperloomTheme.colors
    val toneColor: Color = when (tone) {
        NoticeTone.Info -> colors.primary
        NoticeTone.Success -> colors.success
        NoticeTone.Warning -> colors.warning
    }
    val icon = when (tone) {
        NoticeTone.Info -> R.drawable.ic_tool_info
        NoticeTone.Success -> R.drawable.ic_check
        NoticeTone.Warning -> R.drawable.ic_warning
    }
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(toneColor.copy(alpha = FILL_ALPHA), shape)
            .border(PaperloomTheme.sizes.border, toneColor.copy(alpha = BORDER_ALPHA), shape)
            .semantics(mergeDescendants = true) {}
            .padding(PaperloomTheme.spacing.sm + PaperloomTheme.spacing.xxs / 2),
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(PaperloomTheme.sizes.noticeIcon),
            tint = toneColor
        )
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = PaperloomTheme.typography.bodyMedium,
            color = colors.content
        )
    }
}

@PreviewLightDark
@Composable
private fun NoticeCardPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            Column(
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
            ) {
                NoticeCard(
                    text = "If you forget this password, the file can't be opened. Nobody can recover it for you.",
                    tone = NoticeTone.Warning
                )
                NoticeCard(text = "The new copy will open without a password.", tone = NoticeTone.Success)
                NoticeCard(text = "Sizes are estimates.")
            }
        }
    }
}
