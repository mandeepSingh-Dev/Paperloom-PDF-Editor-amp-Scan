/**
 * Colour tokens for light and dark themes (`core:ui`, design system, P3.1, ADR-009).
 *
 * Screens and components read colours only through `PaperloomTheme.colors` (or the Material
 * `colorScheme` built from it); hard-coded colours are not allowed (CLAUDE.md). Brand values come
 * from the design canvas: indigo #4F46E5, violet #7C3AED, coral #F43F5E, ink #0E0E16,
 * muted #5B5B6E, background #F7F7FB. Dark values are derived for contrast on dark surfaces.
 */
package com.paperloom.pdf.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The full colour palette of one theme.
 *
 * @property primary main brand colour (buttons, selected tab, links).
 * @property secondary second brand colour, used with [primary] in gradients.
 * @property accent attention colour (badges, destructive confirmation, PRO highlights).
 * @property background screen background.
 * @property surface cards, sheets and dialogs.
 * @property surfaceVariant subtle containers (chips, inputs, skeletons).
 * @property content primary text and icons ("ink").
 * @property contentMuted secondary text and icons.
 * @property outline borders and dividers.
 * @property onPrimary text/icons drawn on solid [primary].
 * @property onGradient text/icons drawn on brand gradients and the mesh gradient; white in both
 *   themes because the gradients stay saturated in dark mode.
 * @property success, warning, error status colours (e.g. "saved", "large file", errors).
 * @property scrim dim layer behind sheets and dialogs.
 * @property inverseSurface background of snackbars (dark in light theme, light in dark theme).
 * @property onInverseSurface text on [inverseSurface].
 * @property inversePrimary action colour on [inverseSurface] (snackbar "Undo").
 */
@Immutable
data class PaperloomColors(
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val content: Color,
    val contentMuted: Color,
    val outline: Color,
    val onPrimary: Color,
    val onGradient: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val scrim: Color,
    val inverseSurface: Color,
    val onInverseSurface: Color,
    val inversePrimary: Color,
    val isDark: Boolean
) {
    /** Material 3 colour scheme derived from these tokens, so stock M3 widgets match the brand. */
    fun toMaterialColorScheme(): ColorScheme {
        val base = if (isDark) darkColorScheme() else lightColorScheme()
        return base.copy(
            primary = primary,
            onPrimary = onPrimary,
            secondary = secondary,
            onSecondary = onPrimary,
            tertiary = accent,
            onTertiary = onPrimary,
            background = background,
            onBackground = content,
            surface = surface,
            onSurface = content,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = contentMuted,
            outline = outline,
            outlineVariant = outline,
            error = error,
            onError = onPrimary,
            scrim = scrim,
            inverseSurface = inverseSurface,
            inverseOnSurface = onInverseSurface,
            inversePrimary = inversePrimary
        )
    }
}

/** Raw brand values from the canvas; only the palettes below use them directly. */
internal object BrandPalette {
    val Indigo = Color(0xFF4F46E5)
    val IndigoLight = Color(0xFF818CF8)
    val Violet = Color(0xFF7C3AED)
    val VioletLight = Color(0xFFA78BFA)
    val Coral = Color(0xFFF43F5E)
    val CoralLight = Color(0xFFFB7185)
    val Ink = Color(0xFF0E0E16)
    val Muted = Color(0xFF5B5B6E)
    val Background = Color(0xFFF7F7FB)
    val White = Color(0xFFFFFFFF)
    val Teal = Color(0xFF0D9488)
    val Cyan = Color(0xFF06B6D4)
    val Amber = Color(0xFFF59E0B)
    val Orange = Color(0xFFEA580C)
    val Fuchsia = Color(0xFFC026D3)
    val Emerald = Color(0xFF10B981)
    val Pink = Color(0xFFEC4899)
    val Sky = Color(0xFF38BDF8)
}

/** Light theme palette. */
val LightPaperloomColors = PaperloomColors(
    primary = BrandPalette.Indigo,
    secondary = BrandPalette.Violet,
    accent = BrandPalette.Coral,
    background = BrandPalette.Background,
    surface = BrandPalette.White,
    surfaceVariant = Color(0xFFEEEEF6),
    content = BrandPalette.Ink,
    contentMuted = BrandPalette.Muted,
    outline = Color(0xFFE2E2EC),
    onPrimary = BrandPalette.White,
    onGradient = BrandPalette.White,
    success = Color(0xFF15803D),
    warning = Color(0xFFB45309),
    error = Color(0xFFDC2626),
    scrim = Color(0x990E0E16),
    inverseSurface = BrandPalette.Ink,
    onInverseSurface = Color(0xFFF2F2F8),
    inversePrimary = BrandPalette.IndigoLight,
    isDark = false
)

/** Dark theme palette. Brand colours are lightened so text on them keeps enough contrast. */
val DarkPaperloomColors = PaperloomColors(
    primary = BrandPalette.IndigoLight,
    secondary = BrandPalette.VioletLight,
    accent = BrandPalette.CoralLight,
    background = BrandPalette.Ink,
    surface = Color(0xFF17172A),
    surfaceVariant = Color(0xFF23233A),
    content = Color(0xFFF2F2F8),
    contentMuted = Color(0xFFA0A0B8),
    outline = Color(0xFF2E2E48),
    onPrimary = BrandPalette.Ink,
    onGradient = BrandPalette.White,
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    error = Color(0xFFF87171),
    scrim = Color(0xB3000000),
    inverseSurface = Color(0xFFF2F2F8),
    onInverseSurface = BrandPalette.Ink,
    inversePrimary = BrandPalette.Indigo,
    isDark = true
)
