/**
 * Screen state of Annotate (`feature:annotate`, P11.3 drawing layer, canvas `Annotate`).
 *
 * Built only by `AnnotateViewModel`; `AnnotateScreen` renders it as is. The annotations live in
 * [AnnotateUiState.editor], the immutable `AnnotationEditor` of P11.2 (document + undo history),
 * replaced on every finished gesture. What changes every frame — zoom, scroll and the stroke under
 * the finger — stays in the composition (`PageListZoomState`, the page layer's live gesture) and
 * reaches the ViewModel once, on finger up, so each gesture is one undo step.
 */
package com.paperloom.pdf.feature.annotate

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.toArgb
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.annotation.AnnotationEditor
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.ShapeKind
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfPageRequest
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomInks
import java.text.DecimalFormat

/**
 * The toolbar's tools, in canvas order. Thickness limits are in PDF points (1/72 inch), so a line
 * is equally thick in the app, in Chrome and on paper.
 *
 * @property label name for the button's content description.
 * @property icon stroke icon.
 * @property defaultWidthPt starting thickness; 0 for tools without one.
 * @property minWidthPt thinnest the slider allows.
 * @property maxWidthPt thickest the slider allows.
 */
enum class AnnotateTool(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    val defaultWidthPt: Float = 0f,
    val minWidthPt: Float = 0f,
    val maxWidthPt: Float = 0f
) {
    /** One finger scrolls and pans; nothing is drawn. */
    Hand(R.string.annotate_tool_hand, R.drawable.ic_annotate_hand),

    /** Wide, see-through marker ink. */
    Highlighter(
        R.string.annotate_tool_highlighter,
        R.drawable.ic_annotate_highlight,
        Widths.HIGHLIGHTER_DEFAULT,
        Widths.HIGHLIGHTER_MIN,
        Widths.HIGHLIGHTER_MAX
    ),

    /** Opaque freehand ink. */
    Pen(R.string.annotate_tool_pen, R.drawable.ic_annotate_pen, Widths.LINE_DEFAULT, Widths.PEN_MIN, Widths.LINE_MAX),

    /** Text box (P11.4; not built yet). */
    Text(R.string.annotate_tool_text, R.drawable.ic_annotate_text),

    /** Rectangle, ellipse, line or arrow, dragged corner to corner. */
    Shapes(
        R.string.annotate_tool_shapes,
        R.drawable.ic_annotate_shapes,
        Widths.LINE_DEFAULT,
        Widths.SHAPE_MIN,
        Widths.LINE_MAX
    ),

    /** Sticky note (P11.4; not built yet). */
    Note(R.string.annotate_tool_note, R.drawable.ic_annotate_note),

    /** Wipes whole ink drawings the finger passes over. */
    Eraser(R.string.annotate_tool_eraser, R.drawable.ic_annotate_eraser);

    /** True for tools that react to one finger on a page. */
    val draws: Boolean get() = this == Highlighter || this == Pen || this == Shapes || this == Eraser

    /** True when the colour row and thickness slider apply. */
    val isStyled: Boolean get() = defaultWidthPt > 0f

    /** True when the tool works in this step (Text and Note arrive with P11.4). */
    val isBuilt: Boolean get() = this != Text && this != Note
}

/**
 * Content descriptions of the colour dots, in the order of `PaperloomInks.swatches`.
 *
 * @property label the colour's name.
 */
enum class InkColor(@param:StringRes val label: Int) {
    /** Canvas default. */
    Violet(R.string.annotate_color_violet),

    /** Near-black ink. */
    Black(R.string.annotate_color_black),

    /** Blue. */
    Blue(R.string.annotate_color_blue),

    /** Coral red. */
    Coral(R.string.annotate_color_coral),

    /** Amber (a classic highlighter yellow). */
    Amber(R.string.annotate_color_amber),

    /** Green. */
    Green(R.string.annotate_color_green)
}

/**
 * The shape choices shown while Shapes is active.
 *
 * @property label chip text.
 * @property kind the model's shape kind.
 */
enum class ShapeChoice(@param:StringRes val label: Int, val kind: ShapeKind) {
    /** Rectangle. */
    Rectangle(R.string.annotate_shape_rectangle, ShapeKind.Rectangle),

    /** Ellipse. */
    Ellipse(R.string.annotate_shape_ellipse, ShapeKind.Ellipse),

    /** Straight line. */
    Line(R.string.annotate_shape_line, ShapeKind.Line),

    /** Line with an arrow head at the end. */
    Arrow(R.string.annotate_shape_arrow, ShapeKind.Arrow)
}

/**
 * One page as Annotate needs it.
 *
 * @property size the rendered size in points (from the platform renderer; lays the page out).
 * @property geometry crop box and `/Rotate` (from PdfBox; maps touches to page points).
 */
data class AnnotatePage(val size: PageSize, val geometry: PageGeometry)

/** What fills the area under the top bar. */
enum class AnnotateBody { Loading, Error, Pages }

/**
 * Everything Annotate shows.
 *
 * @property document the open PDF.
 * @property pages every page, in order; empty until open.
 * @property isLoading the document is being opened.
 * @property error why it couldn't be opened, or null.
 * @property editor annotations + undo / redo history (P11.2), in memory only until P11.5 / P11.6.
 * @property tool the active tool.
 * @property color the active ink colour.
 * @property shape the active shape (used by [AnnotateTool.Shapes]).
 * @property widthsPt thickness chosen per tool; a tool missing here uses its default.
 * @property showDiscard the "Discard your annotations?" dialog is up.
 */
data class AnnotateUiState(
    val document: PdfDocumentRef,
    val pages: List<AnnotatePage> = emptyList(),
    val isLoading: Boolean = true,
    val error: UiMessage? = null,
    val editor: AnnotationEditor = AnnotationEditor(),
    val tool: AnnotateTool = AnnotateTool.Pen,
    val color: InkColor = InkColor.Violet,
    val shape: ShapeChoice = ShapeChoice.Rectangle,
    val widthsPt: Map<AnnotateTool, Float> = emptyMap(),
    val showDiscard: Boolean = false
) {
    /** Number of pages; 0 until open. */
    val pageCount: Int get() = pages.size

    /** What fills the screen. */
    val body: AnnotateBody
        get() = when {
            isLoading -> AnnotateBody.Loading
            error != null -> AnnotateBody.Error
            else -> AnnotateBody.Pages
        }

    /** Undo is offered. */
    val canUndo: Boolean get() = editor.canUndo

    /** Redo is offered. */
    val canRedo: Boolean get() = editor.canRedo

    /** True when leaving would lose drawings (asks first). */
    val hasChanges: Boolean get() = editor.hasUnsavedChanges

    /** Thickness of the active tool, in points; 0 for tools without one. */
    val widthPt: Float get() = widthsPt[tool] ?: tool.defaultWidthPt

    /** The active colour as ARGB, as stored in the annotation. */
    val colorArgb: Int get() = PaperloomInks.swatches[color.ordinal].toArgb()

    /** Ink opacity of the active tool (highlighter is see-through). */
    val opacity: Float get() = if (tool == AnnotateTool.Highlighter) PaperloomInks.HIGHLIGHTER_OPACITY else 1f

    /** "3 pt" / "2.5 pt" next to the slider. */
    val widthLabel: UiText get() = UiText.Resource(R.string.annotate_thickness_value, listOf(formatPoints(widthPt)))

    /**
     * The annotations drawn on page [index], bottom first.
     *
     * @param index zero-based page index.
     */
    fun annotationsOn(index: Int): List<Annotation> = editor.document.onPage(index)

    /**
     * Image model for page [index] rendered [widthPx] wide (the app's fetcher renders it on the
     * session this screen holds open).
     */
    fun pageImage(index: Int, widthPx: Int): PdfPageRequest = PdfPageRequest(document, index, widthPx)

    /** Hides the document (ADR-007). */
    override fun toString(): String =
        "AnnotateUiState(pages=$pageCount, loading=$isLoading, error=${error?.code}, tool=$tool, editor=$editor)"
}

/** Thickness limits of the tools, in points (canvas default: 3 pt). */
private object Widths {
    /** Pen and shapes start at 3 pt, like the canvas. */
    const val LINE_DEFAULT = 3f

    /** Thinnest pen: a fine 0.5 pt line. */
    const val PEN_MIN = 0.5f

    /** Thinnest shape outline. */
    const val SHAPE_MIN = 1f

    /** Thickest pen and shape outline. */
    const val LINE_MAX = 12f

    /** A highlighter covers one line of body text… */
    const val HIGHLIGHTER_DEFAULT = 12f

    /** …down to small print… */
    const val HIGHLIGHTER_MIN = 4f

    /** …up to a heading. */
    const val HIGHLIGHTER_MAX = 24f
}

/** "3", "2.5": at most one decimal, in the user's locale. */
private fun formatPoints(value: Float): String = DecimalFormat("0.#").format(value.toDouble())
