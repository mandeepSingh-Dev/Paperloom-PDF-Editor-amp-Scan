/**
 * Bottom-pinned main action for tool screens (`core:ui`, component, P3.3, ADR-009 §3).
 *
 * A `PrimaryButton` on a raised surface above the navigation bar. When the action is disabled,
 * a short line above the button says why ("Select at least 2 files"), so users never face a
 * dead button without an explanation. The line fades/expands in with the motion tokens.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Sticky call-to-action bar.
 *
 * @param text button label.
 * @param onClick runs at most once per debounce window.
 * @param modifier position; fills the width.
 * @param enabled false disables the button and shows [disabledReason].
 * @param loading true shows the button's spinner (e.g. while a job is being queued).
 * @param disabledReason why the button is disabled; shown only while [enabled] is false.
 * @param gradient button fill; null = brand. Tool screens pass the tool group's gradient (P7.4).
 */
@Composable
fun StickyBottomCta(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    disabledReason: String? = null,
    gradient: GradientPair? = null
) {
    val motion = PaperloomTheme.motion
    val spacing = PaperloomTheme.spacing
    // Keep the last reason so its text stays visible while the line animates out.
    var shownReason by remember { mutableStateOf(disabledReason) }
    if (disabledReason != null) shownReason = disabledReason

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = PaperloomTheme.colors.surface,
        shadowElevation = PaperloomTheme.elevation.floating
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = !enabled && disabledReason != null,
                enter = fadeIn(motion.enter()) + expandVertically(motion.enter()),
                exit = fadeOut(motion.exit()) + shrinkVertically(motion.exit())
            ) {
                Text(
                    text = shownReason.orEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    style = PaperloomTheme.typography.bodySmall,
                    color = PaperloomTheme.colors.contentMuted,
                    textAlign = TextAlign.Center
                )
            }
            PrimaryButton(
                text = text,
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                loading = loading,
                gradient = gradient
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun StickyBottomCtaPreview() {
    PaperloomTheme {
        Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
            StickyBottomCta(text = "Merge 3 files", onClick = {})
            StickyBottomCta(
                text = "Merge",
                onClick = {},
                enabled = false,
                disabledReason = "Select at least 2 files"
            )
        }
    }
}
