/**
 * Annotation list and picker state and actions (feature:annotate, P16.1).
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.model.annotation.AnnotationId
import com.paperloom.pdf.core.model.annotation.EmbeddedAnnotation
import com.paperloom.pdf.core.model.annotation.StampKind
import com.paperloom.pdf.core.model.settings.AnnotationPresets
import com.paperloom.pdf.core.ui.error.UiMessage

/** The front-most annotation tool panel. */
enum class AnnotationPanel { List, Stamps, Colour }

/** The annotation list filter chips. */
enum class AnnotationFilter { All, Highlights, Notes, Ink, Stamps }

/** The active stamp [kind] and an optional custom [label]. */
class StampSelection(val kind: StampKind, val label: String? = null)

/**
 * Additional editor panels and settings.
 * @property open front-most panel.
 * @property filter selected annotation list filter.
 * @property stored embedded annotations, or null while reading.
 * @property error embedded annotation load error.
 * @property presets reusable colors and custom stamps.
 * @property stamp chosen replacement for the legacy stamp chips.
 * @property customArgb active user-defined ink color.
 * @property jumpPage requested page jump after tapping the list.
 */
data class AnnotatePanels(
    val open: AnnotationPanel? = null,
    val filter: AnnotationFilter = AnnotationFilter.All,
    val stored: List<EmbeddedAnnotation>? = null,
    val error: UiMessage? = null,
    val presets: AnnotationPresets = AnnotationPresets(),
    val stamp: StampSelection? = null,
    val customArgb: Int? = null,
    val jumpPage: Int? = null
)

/** Events for the annotation list and the two pickers. */
sealed interface AnnotatePanelEvent : AnnotateEvent {
    /** Opens the chosen [panel]. */
    data class Open(val panel: AnnotationPanel) : AnnotatePanelEvent

    /** Dismisses the front-most annotation panel. */
    data object Close : AnnotatePanelEvent

    /** Narrows the annotations by [filter]. */
    data class Filter(val filter: AnnotationFilter) : AnnotatePanelEvent

    /** Shows [page] and selects the session annotation [id] when present. */
    data class Jump(val page: Int, val id: AnnotationId? = null) : AnnotatePanelEvent

    /** Clears the handled page request. */
    data object JumpHandled : AnnotatePanelEvent

    /** Chooses a standard, dynamic or saved custom stamp. */
    data class ChooseStamp(val stamp: StampSelection) : AnnotatePanelEvent

    /** Creates a custom stamp and remembers its wording without logging it. */
    class CreateStamp(val label: String) : AnnotatePanelEvent

    /** Applies the chosen opaque [argb] value. */
    data class ChooseColour(val argb: Int) : AnnotatePanelEvent
}
