/**
 * Pastel tone tokens (`core:ui`, design system, P4K.4).
 *
 * Soft coloured containers with matching ink, used where the canvas colour-codes small actions:
 * the file actions sheet's quick row (Share = indigo, Favourite = amber, Rename = green,
 * Delete = rose; canvas `Files`). Read through `PaperloomTheme.tones`.
 */
package com.paperloom.pdf.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Named tones; the order has no meaning. */
enum class Tone { Indigo, Amber, Green, Rose }

/**
 * One tone.
 *
 * @property container pale background.
 * @property content icon and text colour on [container]; at least 4.5:1 against it.
 */
@Immutable
data class ToneColors(val container: Color, val content: Color)

/** Light tones, from the canvas `Files` sheet. */
val LightTones: Map<Tone, ToneColors> = mapOf(
    Tone.Indigo to ToneColors(Color(0xFFEEF2FF), Color(0xFF4338CA)),
    Tone.Amber to ToneColors(Color(0xFFFFF7ED), Color(0xFFC2410C)),
    Tone.Green to ToneColors(Color(0xFFF0FDF4), Color(0xFF15803D)),
    Tone.Rose to ToneColors(Color(0xFFFFF1F2), Color(0xFFBE123C))
)

/** Dark tones (not on the canvas): deep containers of the same hue with light ink. */
val DarkTones: Map<Tone, ToneColors> = mapOf(
    Tone.Indigo to ToneColors(Color(0xFF1E1B4B), Color(0xFFA5B4FC)),
    Tone.Amber to ToneColors(Color(0xFF431407), Color(0xFFFDBA74)),
    Tone.Green to ToneColors(Color(0xFF052E16), Color(0xFF86EFAC)),
    Tone.Rose to ToneColors(Color(0xFF4C0519), Color(0xFFFDA4AF))
)
