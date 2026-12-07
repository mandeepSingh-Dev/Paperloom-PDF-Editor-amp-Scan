/**
 * A hand-drawn signature as vector strokes, and its one-string form (`core:model`, P12.1 signature pad).
 *
 * The Fill & Sign signature pad (`feature:sign`) records each finger stroke as points that carry
 * their own pen width (thinner when the finger moves fast, the velocity-based look of a real pen).
 * `core:data` stores [SignatureDrawingCodec.encode]'s text next to a transparent PNG of the same
 * drawing in app-private storage, so a saved signature can be shown again as vectors (the pad's
 * tiles) and placed on a page as an image (P12.2). Pure values; safe on any thread.
 */
package com.paperloom.pdf.core.model.signature

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * One sampled point of a stroke, in the pad's pixels (origin top left, y down).
 *
 * @property x horizontal position.
 * @property y vertical position.
 * @property width pen width at this point, in the same pixels.
 */
@Serializable
data class SignaturePoint(
    @SerialName("x") val x: Float,
    @SerialName("y") val y: Float,
    @SerialName("w") val width: Float
)

/**
 * One finger-down-to-finger-up line.
 *
 * @property points the sampled path; never empty (a tap is one point, drawn as a dot).
 */
@Serializable
data class SignatureStroke(@SerialName("p") val points: List<SignaturePoint>)

/**
 * The ink's extent: the smallest box holding every stroke, pen width included.
 *
 * @property left smallest x.
 * @property top smallest y.
 * @property right largest x.
 * @property bottom largest y.
 */
data class SignatureBounds(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    /** Width of the box (never negative). */
    val width: Float get() = (right - left).coerceAtLeast(0f)

    /** Height of the box (never negative). */
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
}

/**
 * A whole signature.
 *
 * @property padWidth width of the pad it was drawn on, in pixels.
 * @property padHeight height of the pad it was drawn on, in pixels.
 * @property colorArgb ink colour (ARGB), one of the pad's ink swatches.
 * @property strokes the lines in drawing order.
 * @property typed text and style for a typed signature (null for older signatures and pen strokes).
 */
@Serializable
data class SignatureDrawing(
    @SerialName("pw") val padWidth: Float,
    @SerialName("ph") val padHeight: Float,
    @SerialName("c") val colorArgb: Int,
    @SerialName("s") val strokes: List<SignatureStroke>,
    @SerialName("t") val typed: TypedSignature? = null
) {
    /** True when nothing has been drawn. */
    val isEmpty: Boolean get() = typed?.text.isNullOrBlank() && strokes.none { it.points.isNotEmpty() }

    /**
     * The ink's extent, each point grown by half its pen width so round ends aren't cut off.
     *
     * @return the stroke box, or null when there are no pen strokes.
     */
    fun bounds(): SignatureBounds? {
        val points = strokes.flatMap { it.points }
        if (points.isEmpty()) return null
        return SignatureBounds(
            left = points.minOf { it.x - it.width / 2f },
            top = points.minOf { it.y - it.width / 2f },
            right = points.maxOf { it.x + it.width / 2f },
            bottom = points.maxOf { it.y + it.width / 2f }
        )
    }

    /** Counts only: a signature is personal data (ADR-007). */
    override fun toString(): String = "SignatureDrawing(${strokes.size} strokes)"
}

/** Encodes [SignatureDrawing]s to one JSON string and back. */
object SignatureDrawingCodec {

    /** Lenient enough for a file written by an older version (unknown keys are ignored). */
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * @param drawing the signature to store.
     * @return its JSON text.
     */
    fun encode(drawing: SignatureDrawing): String = json.encodeToString(SignatureDrawing.serializer(), drawing)

    /**
     * @param text JSON written by [encode].
     * @return the signature, or null when [text] is damaged or from an unknown format.
     */
    fun decode(text: String): SignatureDrawing? = try {
        json.decodeFromString(SignatureDrawing.serializer(), text)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}
