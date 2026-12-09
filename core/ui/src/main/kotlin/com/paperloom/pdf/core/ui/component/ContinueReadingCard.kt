/**
 * Home's "Continue reading" hero card (`core:ui`, component, P4K.3; canvas `Main`, `HomeDark`).
 *
 * A rounded card on the animated mesh gradient (CLAUDE.md: hero headers use
 * `AnimatedMeshGradient`) with an overline, the document name, "Page 14 of 40", a progress bar
 * and a white "Continue" pill. Two tilted pages on the right are decoration only.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Continue-reading hero.
 *
 * @param overline small upper-case label, e.g. "Continue reading" (from strings.xml).
 * @param title document name (user data, never logged).
 * @param progressText position, e.g. "Page 14 of 40".
 * @param progress fraction read, 0–1; drawn as the bar and exposed to TalkBack.
 * @param actionLabel text of the pill button, e.g. "Continue".
 * @param onContinue opens the document at the saved page; debounced.
 * @param modifier position; the card fills the width at a fixed height.
 * @param animate false keeps the mesh still (tests, low-end devices are handled inside the mesh).
 */
@Composable
fun ContinueReadingCard(
    overline: String,
    title: String,
    progressText: String,
    progress: Float,
    actionLabel: String,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    val spacing = PaperloomTheme.spacing
    ReadingCardFrame(modifier, animate) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(spacing.md + spacing.xxs),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            HeroTexts(overline = overline, title = title, progressText = progressText)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                HeroProgress(progress = progress, modifier = Modifier.weight(1f))
                HeroPill(label = actionLabel, onClick = onContinue)
            }
        }
    }
}

/**
 * First-use variant of the reading hero.
 *
 * @param overline small label above the reading prompt.
 * @param title prompt to open a PDF.
 * @param actionLabel text of the picker button.
 * @param onOpenPdf opens the PDF picker.
 * @param modifier applied to the card.
 * @param animate whether the mesh can move.
 */
@Composable
fun ContinueReadingCard(
    overline: String,
    title: String,
    actionLabel: String,
    onOpenPdf: () -> Unit,
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    val spacing = PaperloomTheme.spacing
    ReadingCardFrame(modifier, animate) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(spacing.md + spacing.xxs),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            HeroTexts(overline = overline, title = title)
            HeroPill(label = actionLabel, onClick = onOpenPdf)
        }
    }
}

@Composable
private fun ReadingCardFrame(modifier: Modifier, animate: Boolean, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(PaperloomTheme.radii.hero)
    AnimatedMeshGradient(
        modifier = modifier
            .fillMaxWidth()
            .height(PaperloomTheme.sizes.heroCardHeight)
            .clip(shape),
        animate = animate
    ) {
        DecorativePages()
        content()
    }
}

@Composable
private fun HeroTexts(overline: String, title: String, progressText: String? = null) {
    val onGradient = PaperloomTheme.colors.onGradient
    Column(
        modifier = Modifier.widthIn(max = PaperloomTheme.sizes.heroPageWidth * Hero.TEXT_WIDTH_IN_PAGES),
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs + PaperloomTheme.spacing.xxs / 2)
    ) {
        Text(
            text = overline.uppercase(),
            style = PaperloomTheme.textStyles.overline,
            color = onGradient.copy(alpha = Hero.SOFT_TEXT_ALPHA)
        )
        Text(
            text = title,
            style = PaperloomTheme.typography.headlineSmall,
            color = onGradient,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (progressText != null) {
            Text(
                text = progressText,
                style = PaperloomTheme.typography.bodySmall,
                color = onGradient.copy(alpha = Hero.SOFT_TEXT_ALPHA)
            )
        }
    }
}

@Composable
private fun HeroProgress(progress: Float, modifier: Modifier = Modifier) {
    val onGradient = PaperloomTheme.colors.onGradient
    val clamped = progress.coerceIn(0f, 1f)
    val trackShape = RoundedCornerShape(PaperloomTheme.sizes.heroProgressHeight)
    Box(
        modifier = modifier
            .height(PaperloomTheme.sizes.heroProgressHeight)
            .background(onGradient.copy(alpha = Hero.TRACK_ALPHA), trackShape)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f) }
    ) {
        Box(
            Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .background(onGradient, trackShape)
        )
    }
}

@Composable
private fun HeroPill(label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val colors = PaperloomTheme.colors
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pressScale(interaction)
            .height(PaperloomTheme.sizes.chipHeight)
            .clip(PaperloomTheme.radii.pill)
            .background(colors.onGradient)
            .debouncedClickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(color = colors.heroBase),
                onClick = onClick
            )
            .padding(horizontal = PaperloomTheme.spacing.md),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, style = PaperloomTheme.typography.labelLarge, color = colors.heroBase, maxLines = 1)
    }
}

/** Two tilted pages at the top right, like the canvas: a glassy back page and a white front page. */
@Composable
private fun BoxScope.DecorativePages() {
    val sizes = PaperloomTheme.sizes
    val spacing = PaperloomTheme.spacing
    val onGradient = PaperloomTheme.colors.onGradient
    val pageShape = RoundedCornerShape(PaperloomTheme.radii.md)
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .offset(x = -spacing.md, y = spacing.md + spacing.xxs)
            .size(sizes.heroPageWidth, sizes.heroPageHeight)
            .rotate(Hero.BACK_PAGE_DEGREES)
            .background(onGradient.copy(alpha = Hero.GLASS_ALPHA), pageShape)
            .border(sizes.border, onGradient.copy(alpha = Hero.GLASS_BORDER_ALPHA), pageShape)
    )
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .offset(x = -(spacing.xl + spacing.xxs + spacing.xxs / 2), y = spacing.lg + spacing.xxs + spacing.xxs / 2)
            .size(sizes.heroPageWidth, sizes.heroPageHeight)
    ) {
        // The canvas keeps this page white in dark mode too (`HomeDark`): it sits on the saturated
        // hero, not on the dark screen, so it's drawn with the light palette.
        PaperloomTheme(darkTheme = false, reduceMotion = PaperloomTheme.motion.reduced) {
            PdfThumbnail(model = null, modifier = Modifier.matchParentSize(), showPdfTag = false)
        }
    }
}

/** Opacity and angle values from the canvas hero. */
private object Hero {
    const val SOFT_TEXT_ALPHA = 0.85f
    const val TRACK_ALPHA = 0.25f
    const val GLASS_ALPHA = 0.14f
    const val GLASS_BORDER_ALPHA = 0.28f
    const val BACK_PAGE_DEGREES = 8f

    /** Text column stays clear of the pages: about two and a half page widths. */
    const val TEXT_WIDTH_IN_PAGES = 2.5f
}

@PreviewLightDark
@Composable
private fun ContinueReadingCardPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            ContinueReadingCard(
                overline = "Continue reading",
                title = "Rental_Agreement_2026.pdf",
                progressText = "Page 14 of 40",
                progress = 0.35f,
                actionLabel = "Continue",
                onContinue = {},
                modifier = Modifier.padding(PaperloomTheme.spacing.md),
                animate = false
            )
        }
    }
}
