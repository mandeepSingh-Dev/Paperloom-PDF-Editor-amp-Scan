/**
 * The annotations the editor can create (`core:model`, P11.2 annotation model).
 *
 * Every shape is stored in **page space** (`geometry/PagePoint`, `PageRect`: the displayed page in
 * points, top-left origin), never in screen pixels or PDF space. That keeps an annotation in place
 * through zoom and scrolling, and the writer (P11.5) converts to PDF space once, at save, with
 * `CoordinateMapper`. Annotations are immutable values: an edit makes a new copy with the same
 * [Annotation.id], which is what lets the `core:domain` editor undo and redo by swapping copies.
 *
 * Text and picture URIs are user content, so every `toString` hides them (ADR-007). Serial names
 * are stored in the auto-saved draft (P11.6): never rename them.
 */
package com.paperloom.pdf.core.model.annotation

import com.paperloom.pdf.core.model.geometry.PagePoint
import com.paperloom.pdf.core.model.geometry.PageRect
import kotlin.math.max
import kotlin.math.min
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One annotation on one page. */
@Serializable
sealed interface Annotation {
    /** Never changes for the life of the annotation, through every edit. */
    val id: AnnotationId

    /** Zero-based page the annotation is on. */
    val pageIndex: Int

    /** Colour as `0xAARRGGBB`. */
    val colorArgb: Int

    /** The smallest page-space rectangle that holds everything drawn (selection box, hit test). */
    val bounds: PageRect

    /**
     * A freehand pen or highlighter drawing: one or more strokes drawn in one go.
     *
     * @property kind pen or highlighter.
     * @property strokes each stroke's points in drawing order; at least one stroke, each with at
     *   least one point (a single point is a dot).
     * @property widthPt line width in page points.
     * @property opacity 0..1; the highlighter uses less than 1 so text shows through.
     */
    @Serializable
    @SerialName("ink")
    data class Ink(
        override val id: AnnotationId,
        override val pageIndex: Int,
        override val colorArgb: Int,
        val kind: InkKind,
        val strokes: List<List<PagePoint>>,
        val widthPt: Float,
        val opacity: Float = 1f
    ) : Annotation {
        // Half the line width sticks out past the outermost points on every side.
        override val bounds: PageRect get() = boundsOf(strokes.flatten()).grownBy(widthPt / 2f)

        /** Short form for logs (no points). */
        override fun toString(): String = "Ink($id, page=$pageIndex, $kind, strokes=${strokes.size})"
    }

    /**
     * A rectangle, ellipse, line or arrow.
     *
     * @property kind which shape.
     * @property start the corner (or line end) where the drag began.
     * @property end the opposite corner (or the arrow's head).
     * @property widthPt outline width in page points.
     * @property fillArgb fill colour (`0xAARRGGBB`) for rectangles and ellipses, or null for none.
     */
    @Serializable
    @SerialName("shape")
    data class Shape(
        override val id: AnnotationId,
        override val pageIndex: Int,
        override val colorArgb: Int,
        val kind: ShapeKind,
        val start: PagePoint,
        val end: PagePoint,
        val widthPt: Float,
        val fillArgb: Int? = null
    ) : Annotation {
        override val bounds: PageRect get() = boundsOf(listOf(start, end)).grownBy(widthPt / 2f)
    }

    /**
     * Highlight, underline or strikethrough over text lines (P11.4).
     *
     * @property kind which markup.
     * @property lines one rectangle per text line covered, in reading order (the PDF `/QuadPoints`).
     */
    @Serializable
    @SerialName("markup")
    data class TextMarkup(
        override val id: AnnotationId,
        override val pageIndex: Int,
        override val colorArgb: Int,
        val kind: MarkupKind,
        val lines: List<PageRect>
    ) : Annotation {
        override val bounds: PageRect
            get() = boundsOf(lines.flatMap { listOf(PagePoint(it.left, it.top), PagePoint(it.right, it.bottom)) })
    }

    /**
     * A text box typed on the page (PDF `/FreeText`).
     *
     * @property rect the box.
     * @property text what was typed. User content: never logged.
     * @property fontSizePt font size in points.
     */
    @Serializable
    @SerialName("text")
    data class FreeText(
        override val id: AnnotationId,
        override val pageIndex: Int,
        override val colorArgb: Int,
        val rect: PageRect,
        val text: String,
        val fontSizePt: Float
    ) : Annotation {
        override val bounds: PageRect get() = rect

        /** Hides the text (ADR-007). */
        override fun toString(): String = "FreeText($id, page=$pageIndex, length=${text.length})"
    }

    /**
     * A sticky note: an icon on the page that opens a comment (PDF `/Text`).
     *
     * @property position the icon's top-left corner.
     * @property text the comment. User content: never logged.
     */
    @Serializable
    @SerialName("note")
    data class StickyNote(
        override val id: AnnotationId,
        override val pageIndex: Int,
        override val colorArgb: Int,
        val position: PagePoint,
        val text: String
    ) : Annotation {
        // The icon has a fixed size on the page, like in Chrome and Adobe.
        override val bounds: PageRect
            get() = PageRect(position.x, position.y, position.x + ICON_PT, position.y + ICON_PT)

        /** Hides the comment (ADR-007). */
        override fun toString(): String = "StickyNote($id, page=$pageIndex, length=${text.length})"

        /** Companion: the note icon's size. */
        companion object {
            /** Side of the icon in page points (Adobe and Chrome draw it about this big). */
            const val ICON_PT = 24f
        }
    }

    /**
     * A standard, dynamic or custom stamp (PDF `/Stamp`).
     *
     * @property kind which stamp.
     * @property label the captured dynamic or custom label, when supplied.
     * @property rect where it sits.
     */
    @Serializable
    @SerialName("stamp")
    data class Stamp(
        override val id: AnnotationId,
        override val pageIndex: Int,
        override val colorArgb: Int,
        val kind: StampKind,
        val rect: PageRect,
        val label: String? = null
    ) : Annotation {
        override val bounds: PageRect get() = rect

        /** Hides custom stamp wording. */
        override fun toString(): String = "Stamp($id, page=$pageIndex, kind=$kind)"
    }

    /**
     * A picture placed on the page (written as a `/Stamp` with the image as its appearance, P11.5).
     *
     * @property rect where it sits (the picture is stretched to fill it; resizing keeps the ratio).
     * @property uri the picture's content URI. User data: never logged.
     * @property transparent true to keep the picture's transparent areas when written (P12.2: a
     *   signature PNG, embedded losslessly with its alpha); false (the default, P11.4 photos) embeds
     *   it as JPEG on white.
     */
    @Serializable
    @SerialName("image")
    data class Image(
        override val id: AnnotationId,
        override val pageIndex: Int,
        override val colorArgb: Int,
        val rect: PageRect,
        val uri: String,
        val transparent: Boolean = false
    ) : Annotation {
        override val bounds: PageRect get() = rect

        /** Hides the URI (ADR-007). */
        override fun toString(): String = "Image($id, page=$pageIndex)"
    }
}

/** The smallest rectangle around [points]; a zero-size rectangle at 0,0 when there are none. */
private fun boundsOf(points: List<PagePoint>): PageRect {
    if (points.isEmpty()) return PageRect(0f, 0f, 0f, 0f)
    var left = points[0].x
    var top = points[0].y
    var right = left
    var bottom = top
    for (point in points) {
        left = min(left, point.x)
        top = min(top, point.y)
        right = max(right, point.x)
        bottom = max(bottom, point.y)
    }
    return PageRect(left, top, right, bottom)
}

/** This rectangle with [amount] points added on every side. */
private fun PageRect.grownBy(amount: Float): PageRect =
    PageRect(left - amount, top - amount, right + amount, bottom + amount)
