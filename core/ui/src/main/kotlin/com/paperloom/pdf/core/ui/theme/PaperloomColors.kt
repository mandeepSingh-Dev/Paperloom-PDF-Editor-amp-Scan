/**
 * Colour tokens for light and dark themes (`core:ui`, design system, P3.1, ADR-009).
 *
 * Screens and components read colours only through `PaperloomTheme.colors` (or the Material
 * `colorScheme` built from it); hard-coded colours are not allowed (CLAUDE.md). Brand values come
 * from the design canvas: indigo #4F46E5, violet #7C3AED, coral #F43F5E, ink #0E0E16,
 * muted #5B5B6E, background #F7F7FB. Borders, dividers, subtle text and the dark palette were
 * matched to the canvas in P4K.1 (`Main`, `Files`, `Tools`, `Settings`, `HomeDark`).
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
 * @property outline borders of controls: chips, outlined icon buttons, inputs (canvas `#E8E8F0`).
 * @property outlineSubtle borders of cards and list containers (canvas `#EEEEF4`).
 * @property divider hairlines between rows inside a card (canvas `#F0F0F5`).
 * @property contentSubtle decorative icons only: drag handles, row chevrons (canvas `#9A9AAE`, below
 *   3:1 on white). Icons that act (⋮, close, remove) use [contentMuted] to stay readable.
 * @property primaryStrong deeper brand ink for text on light tints: selected bottom-bar label,
 *   pressed links (canvas `#3730A3`; light indigo in dark).
 * @property heroBase deep indigo under mesh hero cards and promo banners, both themes (canvas `#1E1B4B`).
 * @property pdfBadge red "PDF" tag on page thumbnails (canvas `#E5483B`).
 * @property proContainer soft background of the small PRO tag in list rows.
 * @property onProContainer text of that tag.
 * @property pagePaper paper colour of placeholder page thumbnails (white in light, deep grey in dark).
 * @property pageLine the grey "text lines" drawn on placeholder pages.
 * @property searchHighlight translucent yellow over every search match on a page (canvas
 *   `ViewerSearch`, #FACC15 at 50%); same in both themes because pages stay paper-white.
 * @property searchHighlightCurrent translucent orange over the current match (#FB923C).
 * @property searchHighlightOutline outline of the current match (#EA580C).
 * @property pageTints pastel accent colours for the first line of placeholder pages; a file's tint
 *   is picked from its name so the same file always looks the same (canvas `Files`, `Main`).
 * @property onPrimary text/icons drawn on solid [primary].
 * @property onGradient text/icons drawn on brand gradients and the mesh gradient; white in both
 *   themes because the gradients stay saturated in dark mode.
 * @property success, warning, error status colours (e.g. "saved", "large file", errors).
 * @property onSuccessGradient text and icons on the bright emerald Result gradient.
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
    val outlineSubtle: Color,
    val divider: Color,
    val contentSubtle: Color,
    val primaryStrong: Color,
    val heroBase: Color,
    val pdfBadge: Color,
    val proContainer: Color,
    val onProContainer: Color,
    val pagePaper: Color,
    val pageLine: Color,
    val searchHighlight: Color,
    val searchHighlightCurrent: Color,
    val searchHighlightOutline: Color,
    val pageTints: List<Color>,
    val onPrimary: Color,
    val onGradient: Color,
    val onSuccessGradient: Color,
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
            onTertiary = BrandPalette.Ink,
            background = background,
            onBackground = content,
            surface = surface,
            onSurface = content,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = contentMuted,
            surfaceTint = primary,
            surfaceBright = if (isDark) surfaceVariant else surface,
            surfaceDim = if (isDark) background else surfaceVariant,
            surfaceContainerLowest = background,
            surfaceContainerLow = background,
            surfaceContainer = surface,
            surfaceContainerHigh = surfaceVariant,
            surfaceContainerHighest = surfaceVariant,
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

    // Added in P4K.1 from the canvas.
    val IndigoDeep = Color(0xFF3730A3)
    val IndigoPale = Color(0xFFC7D2FE)
    val IndigoBright = Color(0xFF6366F1)
    val IndigoDark = Color(0xFF4338CA)
    val HeroBase = Color(0xFF1E1B4B)
    val Purple = Color(0xFFA855F7)
    val Magenta = Color(0xFFDB2777)
    val OrangeSoft = Color(0xFFFB923C)
    val Blue = Color(0xFF2563EB)
    val SkyDeep = Color(0xFF0EA5E9)
    val PdfRed = Color(0xFFE5483B)

    // Added in P6.5 from the canvas `ViewerSearch`.
    val HighlightYellow = Color(0x80FACC15)
    val HighlightOrange = Color(0x99FB923C)

    // Added in P7.6 from the canvas `Result` (success badge and "smaller" pill).
    val EmeraldLight = Color(0xFF34D399)
    val EmeraldDeep = Color(0xFF059669)

    // Added in P12.1 from the canvas `Sign` (the signature pad's red ink).
    val SignatureRed = Color(0xFFDC2626)
    val SignatureGuide = Color(0xFFC4C4D4)

    // Added in P12.4 from the canvas `Watermark` (the watermark text's rose).
    val WatermarkRose = Color(0xFFE11D48)
}

/** Pastel first-line tints of placeholder pages, same in both themes (canvas `Files`, `HomeDark`). */
private val PageTints = listOf(
    Color(0xFFC7D2FE),
    Color(0xFFFBCFE8),
    Color(0xFFBAE6FD),
    Color(0xFFFDE68A),
    Color(0xFFA7F3D0),
    Color(0xFFDDD6FE)
)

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
    outline = Color(0xFFE8E8F0),
    outlineSubtle = Color(0xFFEEEEF4),
    divider = Color(0xFFF0F0F5),
    contentSubtle = Color(0xFF9A9AAE),
    primaryStrong = BrandPalette.IndigoDeep,
    heroBase = BrandPalette.HeroBase,
    pdfBadge = BrandPalette.PdfRed,
    proContainer = Color(0xFFFEF3C7),
    onProContainer = Color(0xFFB45309),
    pagePaper = BrandPalette.White,
    pageLine = Color(0xFFECECF3),
    searchHighlight = BrandPalette.HighlightYellow,
    searchHighlightCurrent = BrandPalette.HighlightOrange,
    searchHighlightOutline = BrandPalette.Orange,
    pageTints = PageTints,
    onPrimary = BrandPalette.White,
    onGradient = BrandPalette.White,
    onSuccessGradient = BrandPalette.Ink,
    success = Color(0xFF15803D),
    warning = Color(0xFFB45309),
    error = Color(0xFFDC2626),
    scrim = Color(0x990E0E16),
    inverseSurface = BrandPalette.Ink,
    onInverseSurface = Color(0xFFF2F2F8),
    inversePrimary = BrandPalette.IndigoLight,
    isDark = false
)

/**
 * Dark theme palette. Brand colours are lightened so text on them keeps enough contrast; grounds,
 * surfaces, borders and muted text follow the canvas `HomeDark` screen.
 */
val DarkPaperloomColors = PaperloomColors(
    primary = BrandPalette.IndigoLight,
    secondary = BrandPalette.VioletLight,
    accent = BrandPalette.CoralLight,
    background = Color(0xFF0A0A12),
    surface = Color(0xFF13131D),
    surfaceVariant = Color(0xFF1E1E2C),
    content = Color(0xFFF2F2F8),
    contentMuted = Color(0xFFA3A3B8),
    outline = Color(0xFF2A2A3C),
    outlineSubtle = Color(0xFF23233A),
    divider = Color(0xFF1E1E2C),
    contentSubtle = Color(0xFF7C7C94),
    primaryStrong = BrandPalette.IndigoPale,
    heroBase = BrandPalette.HeroBase,
    pdfBadge = BrandPalette.PdfRed,
    proContainer = Color(0xFF3A2A0A),
    onProContainer = Color(0xFFFBBF24),
    pagePaper = Color(0xFF1E1E2C),
    pageLine = Color(0xFF34344A),
    searchHighlight = BrandPalette.HighlightYellow,
    searchHighlightCurrent = BrandPalette.HighlightOrange,
    searchHighlightOutline = BrandPalette.Orange,
    pageTints = PageTints,
    onPrimary = BrandPalette.Ink,
    onGradient = BrandPalette.White,
    onSuccessGradient = BrandPalette.Ink,
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    error = Color(0xFFF87171),
    scrim = Color(0xB3000000),
    inverseSurface = Color(0xFFF2F2F8),
    onInverseSurface = BrandPalette.Ink,
    inversePrimary = BrandPalette.Indigo,
    isDark = true
)
