/**
 * The app theme and token accessors (`core:ui`, design system, P3.1, ADR-009).
 *
 * Wrap all UI in [PaperloomTheme] once (in `MainActivity`). Inside, read tokens through the
 * [PaperloomTheme] object: `PaperloomTheme.colors.primary`, `.spacing.md`, `.radii.lg`,
 * `.gradients.brand`, `.motion.mediumMillis`. Stock Material 3 widgets also pick up the brand via
 * the generated `colorScheme`, `typography` and `shapes`.
 *
 * Dynamic colour (Material You) is deliberately off: the brand gradients and category colours are
 * part of the product's identity.
 */
package com.paperloom.pdf.core.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/** Current colour tokens. Defaults to light so previews without the theme still render. */
val LocalPaperloomColors = staticCompositionLocalOf { LightPaperloomColors }

/** Current gradient tokens. */
val LocalPaperloomGradients = staticCompositionLocalOf { LightPaperloomGradients }

/** Current tone tokens (pastel containers + ink). */
val LocalPaperloomTones = staticCompositionLocalOf { LightTones }

/** Current motion tokens ([PaperloomMotion.Reduced] when system animations are off). */
val LocalPaperloomMotion = staticCompositionLocalOf { PaperloomMotion.Default }

/**
 * Applies Paperloom's colours, typography, shapes and motion to [content].
 *
 * @param darkTheme dark palette when true; follows the system by default.
 * @param reduceMotion forces reduced motion; by default read from the system "Remove animations"
 *   setting. Screenshot tests pass `true` to get deterministic, still frames.
 */
@Composable
fun PaperloomTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reduceMotion: Boolean = rememberSystemReduceMotion(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkPaperloomColors else LightPaperloomColors
    val gradients = if (darkTheme) DarkPaperloomGradients else LightPaperloomGradients
    val tones = if (darkTheme) DarkTones else LightTones
    val motion = if (reduceMotion) PaperloomMotion.Reduced else PaperloomMotion.Default
    val colorScheme = remember(colors) { colors.toMaterialColorScheme() }

    CompositionLocalProvider(
        LocalPaperloomColors provides colors,
        LocalPaperloomGradients provides gradients,
        LocalPaperloomTones provides tones,
        LocalPaperloomMotion provides motion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PaperloomTypography,
            shapes = PaperloomRadii.materialShapes,
            content = content
        )
    }
}

/** Accessors for design tokens; use these instead of literals in every screen and component. */
object PaperloomTheme {
    /** Colour tokens of the current theme. */
    val colors: PaperloomColors
        @Composable @ReadOnlyComposable
        get() = LocalPaperloomColors.current

    /** Gradient tokens of the current theme. */
    val gradients: PaperloomGradients
        @Composable @ReadOnlyComposable
        get() = LocalPaperloomGradients.current

    /** Pastel tones of the current theme (`tones.getValue(Tone.Rose)`). */
    val tones: Map<Tone, ToneColors>
        @Composable @ReadOnlyComposable
        get() = LocalPaperloomTones.current

    /** Motion tokens (durations are 0 when system animations are off). */
    val motion: PaperloomMotion
        @Composable @ReadOnlyComposable
        get() = LocalPaperloomMotion.current

    /** Type scale. */
    val typography: Typography
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.typography

    /** Canvas text styles without a Material slot (tool titles, section titles, overlines). */
    val textStyles: PaperloomTextStyles get() = PaperloomTextStyles

    /** Spacing scale (same in light and dark). */
    val spacing: PaperloomSpacing get() = PaperloomSpacing

    /** Reader page and surrounding surface tokens. */
    val readerColors: PaperloomReaderColors get() = PaperloomReaderColors

    /** Fixed component sizes (icons, buttons, thumbnails). */
    val sizes: PaperloomSizes get() = PaperloomSizes

    /** Corner radii. */
    val radii: PaperloomRadii get() = PaperloomRadii

    /** Elevation levels. */
    val elevation: PaperloomElevation get() = PaperloomElevation

    /** Annotation ink colours (P11.3; page content, so the same in light and dark). */
    val inks: PaperloomInks get() = PaperloomInks
}

/**
 * True when the user turned on "Remove animations" (Settings → Accessibility), i.e. the
 * animator duration scale is 0. Read once per composition of the theme; the setting rarely
 * changes while the app is open, and the next activity start picks up a change.
 */
@Composable
fun rememberSystemReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { isAnimatorDurationScaleZero(context) }
}

/** Reads `Settings.Global.ANIMATOR_DURATION_SCALE`; 1 (animations on) if it can't be read. */
internal fun isAnimatorDurationScaleZero(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
