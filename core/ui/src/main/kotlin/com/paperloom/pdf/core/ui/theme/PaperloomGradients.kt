/**
 * Gradient tokens (`core:ui`, design system, P3.1, ADR-009).
 *
 * Read through `PaperloomTheme.gradients`. Linear brushes are created lazily from colour pairs so
 * one token works at any size; [meshHero] is the colour set for `AnimatedMeshGradient`.
 * Category colours are a first pass; check them against the design canvas in Phase 7.
 */
package com.paperloom.pdf.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Tool categories that each get their own tile gradient (Tools hub, Phase 7). */
enum class ToolCategory { Organize, Optimize, Security, Convert, Edit, Create }

/**
 * A two-colour gradient, drawn top-left → bottom-right.
 *
 * @property start colour at the top-left.
 * @property end colour at the bottom-right.
 */
@Immutable
data class GradientPair(val start: Color, val end: Color) {
    /** Diagonal brush across whatever area it fills. */
    fun linear(): Brush = Brush.linearGradient(listOf(start, end))

    /** Left-to-right brush, for buttons and progress bars. */
    fun horizontal(): Brush = Brush.horizontalGradient(listOf(start, end))
}

/**
 * All gradients of one theme.
 *
 * @property brand primary buttons, selected states, hero accents (indigo → violet).
 * @property indigo calmer single-hue gradient (indigo → light indigo).
 * @property accent coral gradient for PRO and attention moments.
 * @property categories one gradient per [ToolCategory].
 * @property meshHero 4 colours blended by `AnimatedMeshGradient` (hero headers, paywall, success).
 */
@Immutable
data class PaperloomGradients(
    val brand: GradientPair,
    val indigo: GradientPair,
    val accent: GradientPair,
    val categories: Map<ToolCategory, GradientPair>,
    val meshHero: List<Color>
) {
    /** Gradient for a tool category; falls back to [brand] if a category has none. */
    fun forCategory(category: ToolCategory): GradientPair = categories[category] ?: brand
}

private val categoryGradients = mapOf(
    ToolCategory.Organize to GradientPair(BrandPalette.Indigo, BrandPalette.Violet),
    ToolCategory.Optimize to GradientPair(BrandPalette.Teal, BrandPalette.Cyan),
    ToolCategory.Security to GradientPair(BrandPalette.Coral, BrandPalette.Pink),
    ToolCategory.Convert to GradientPair(BrandPalette.Amber, BrandPalette.Orange),
    ToolCategory.Edit to GradientPair(BrandPalette.Violet, BrandPalette.Fuchsia),
    ToolCategory.Create to GradientPair(BrandPalette.Emerald, BrandPalette.Teal)
)

/** Light theme gradients. */
val LightPaperloomGradients = PaperloomGradients(
    brand = GradientPair(BrandPalette.Indigo, BrandPalette.Violet),
    indigo = GradientPair(BrandPalette.Indigo, BrandPalette.IndigoLight),
    accent = GradientPair(BrandPalette.Coral, BrandPalette.Pink),
    categories = categoryGradients,
    meshHero = listOf(BrandPalette.Indigo, BrandPalette.Violet, BrandPalette.Sky, BrandPalette.Coral)
)

/** Dark theme gradients: same hues, lighter starts so they read on dark backgrounds. */
val DarkPaperloomGradients = PaperloomGradients(
    brand = GradientPair(BrandPalette.IndigoLight, BrandPalette.VioletLight),
    indigo = GradientPair(BrandPalette.Indigo, BrandPalette.IndigoLight),
    accent = GradientPair(BrandPalette.CoralLight, BrandPalette.Pink),
    categories = categoryGradients,
    meshHero = listOf(BrandPalette.Indigo, BrandPalette.Violet, Color(0xFF1E3A8A), BrandPalette.Coral)
)
