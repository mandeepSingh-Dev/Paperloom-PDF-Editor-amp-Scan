/**
 * Onboarding page one (:app). Presents Paperloom's reading and editing features before the access rationale.
 */
package com.paperloom.pdf.firstrun

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.StartupMark
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.motion.rememberDebouncedOnClick
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.R as UiR

private const val BODY_ALPHA = 0.82f
private const val CHIP_FILL = 0.16f
private const val CHIP_OUTLINE = 0.30f
private const val DOT_ALPHA = 0.40f
private const val ONBOARDING_PAGES = 3

/**
 * Welcome page with skip and next actions.
 *
 * @param state whether actions are available.
 * @param onEvent dispatches clicks to the startup ViewModel.
 * @param modifier applied to the screen background.
 */
@Composable
internal fun WelcomeScreen(state: FirstRunState, onEvent: (FirstRunEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    AnimatedMeshGradient(modifier.fillMaxSize(), colors = PaperloomTheme.gradients.startupMesh) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight).padding(horizontal = spacing.lg, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                WelcomeHeader(state.busy, onSkip = { onEvent(FirstRunEvent.Skip) })
                val artwork = Modifier.fillMaxWidth().height(PaperloomTheme.sizes.welcomeArtwork)
                if (state.page == FirstRunPage.Scan || state.page == FirstRunPage.Tools) {
                    OnboardingArtwork(state.page, artwork)
                } else {
                    WelcomeArtwork(artwork)
                }
                Spacer(Modifier.weight(1f))
                WelcomeCopy(state.page)
                val next = if (state.page == FirstRunPage.Tools) R.string.batch_e_get_started else R.string.first_run_next
                WelcomeNext(state.busy, next, onNext = { onEvent(FirstRunEvent.Next) })
            }
        }
    }
}

@Composable
private fun WelcomeHeader(busy: Boolean, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val ink = PaperloomTheme.colors.onGradient
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
    ) {
        StartupMark()
        Text(
            stringResource(R.string.first_run_brand),
            modifier = Modifier.weight(1f),
            color = ink,
            style = PaperloomTheme.typography.titleMedium
        )
        AppTextButton(stringResource(R.string.first_run_skip), onSkip, enabled = !busy, color = ink)
    }
}

@Composable
private fun WelcomeArtwork(modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    Box(modifier) {
        Image(
            painterResource(R.drawable.ic_welcome_artwork),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        ArtworkChip(
            R.string.first_run_highlight,
            UiR.drawable.ic_tool_edit,
            Modifier.align(Alignment.CenterStart)
        )
        ArtworkChip(
            R.string.first_run_signed,
            UiR.drawable.ic_check,
            Modifier.align(Alignment.TopEnd).padding(top = spacing.xl + spacing.md)
        )
    }
}

@Composable
private fun ArtworkChip(label: Int, glyph: Int, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    val ink = PaperloomTheme.colors.onGradient
    val shape = RoundedCornerShape(PaperloomTheme.radii.md)
    Row(
        modifier = modifier.background(ink.copy(alpha = CHIP_FILL), shape)
            .border(PaperloomTheme.sizes.border, ink.copy(alpha = CHIP_OUTLINE), shape)
            .padding(horizontal = spacing.sm, vertical = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(glyph), null, Modifier.size(PaperloomTheme.sizes.iconSm), tint = ink)
        Text(stringResource(label), color = ink, style = PaperloomTheme.typography.labelLarge)
    }
}

@Composable
private fun OnboardingArtwork(page: FirstRunPage, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    val bright = PaperloomTheme.colors.onGradient
    val scan = page == FirstRunPage.Scan
    val center = if (scan) UiR.drawable.ic_tool_scan else UiR.drawable.ic_tool_merge
    Box(modifier) {
        Box(
            modifier = Modifier.align(Alignment.Center)
                .size(PaperloomTheme.sizes.welcomeArtwork / 2)
                .background(bright.copy(alpha = CHIP_FILL), RoundedCornerShape(PaperloomTheme.radii.card))
                .border(PaperloomTheme.sizes.border, bright.copy(alpha = CHIP_OUTLINE)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(center), null, Modifier.size(PaperloomTheme.sizes.welcomeArtwork / 4), tint = bright)
        }
        ArtworkChip(
            if (scan) R.string.batch_e_edge_adjust else UiR.string.tool_split,
            if (scan) UiR.drawable.ic_tool_crop else UiR.drawable.ic_tool_split,
            Modifier.align(Alignment.CenterStart)
        )
        ArtworkChip(
            if (scan) R.string.batch_e_ocr_chip else UiR.string.tool_protect,
            if (scan) UiR.drawable.ic_tool_ocr else UiR.drawable.ic_tool_protect,
            Modifier.align(Alignment.TopEnd).padding(top = spacing.xl)
        )
    }
}

@Composable
private fun WelcomeCopy(page: FirstRunPage, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    val ink = PaperloomTheme.colors.onGradient
    val bodyInk = ink.copy(alpha = BODY_ALPHA)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        val index = when (page) {
            FirstRunPage.Scan -> 1
            FirstRunPage.Tools -> 2
            else -> 0
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.xxs)) {
            repeat(ONBOARDING_PAGES) { dot ->
                val active = dot == index
                val width = if (active) PaperloomTheme.sizes.welcomeIndicator else spacing.xxs
                val color = if (active) ink else ink.copy(alpha = DOT_ALPHA)
                Box(Modifier.width(width).height(spacing.xxs).background(color, CircleShape))
            }
        }
        val title = when (page) {
            FirstRunPage.Scan -> R.string.batch_e_onboard_scan_title
            FirstRunPage.Tools -> R.string.batch_e_onboard_tools_title
            else -> R.string.first_run_welcome_title
        }
        Text(
            stringResource(title),
            modifier = Modifier.semantics { heading() },
            color = ink,
            style = PaperloomTheme.typography.displaySmall
        )
        val body = when (page) {
            FirstRunPage.Scan -> R.string.batch_e_onboard_scan_body
            FirstRunPage.Tools -> R.string.batch_e_onboard_tools_body
            else -> R.string.first_run_welcome_body
        }
        Text(
            stringResource(body),
            color = bodyInk,
            style = PaperloomTheme.typography.bodyLarge
        )
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(UiR.drawable.ic_tool_digital_id),
                contentDescription = null,
                modifier = Modifier.size(PaperloomTheme.sizes.iconSm),
                tint = PaperloomTheme.gradients.success.start
            )
            Text(
                stringResource(R.string.first_run_offline),
                modifier = Modifier.weight(1f),
                color = bodyInk,
                style = PaperloomTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun WelcomeNext(busy: Boolean, label: Int, onNext: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val colors = PaperloomTheme.colors
    Button(
        onClick = rememberDebouncedOnClick(onClick = onNext),
        modifier = modifier.fillMaxWidth().heightIn(min = PaperloomTheme.sizes.ctaHeight).pressScale(interaction),
        enabled = !busy,
        shape = RoundedCornerShape(PaperloomTheme.radii.lg),
        colors = ButtonDefaults.buttonColors(containerColor = colors.onGradient, contentColor = colors.heroBase),
        interactionSource = interaction
    ) {
        Text(stringResource(label), style = PaperloomTheme.typography.titleMedium)
        Icon(painterResource(UiR.drawable.ic_chevron_right), null, Modifier.size(PaperloomTheme.sizes.iconSm))
    }
}

@PreviewLightDark
@Composable
private fun WelcomePreview() {
    PaperloomTheme(reduceMotion = true) { WelcomeScreen(FirstRunState(), {}) }
}
