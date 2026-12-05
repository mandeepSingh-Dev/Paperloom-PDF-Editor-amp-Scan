/**
 * A selection drag in progress on the Annotate screen (`feature:annotate`, P11.4 move / resize).
 *
 * Held in the page layer's composition while the finger is down (it changes every frame, so it
 * never goes through the ViewModel), applied to the selected annotations for the preview with the
 * P11.2 transforms, and turned into one event on finger up, so the whole drag is one undo step.
 * Created by `SelectionInput.kt`. Pure values.
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.fittedTo
import com.paperloom.pdf.core.model.annotation.translated
import com.paperloom.pdf.core.model.geometry.PageRect

/** A selection drag in progress, previewed on the page and committed on finger up. */
internal sealed interface LiveEdit {
    /** The previewed copy of [annotation]. */
    fun applyTo(annotation: Annotation): Annotation

    /** The event that commits this drag. */
    fun toEvent(): AnnotateSelectEvent

    /** Moving the selection by ([dx], [dy]) page points. */
    data class Move(val dx: Float, val dy: Float) : LiveEdit {
        override fun applyTo(annotation: Annotation): Annotation = annotation.translated(dx, dy)

        override fun toEvent(): AnnotateSelectEvent = AnnotateSelectEvent.MoveFinished(dx, dy)
    }

    /** Resizing the single selection to [target]. */
    data class Resize(val target: PageRect) : LiveEdit {
        override fun applyTo(annotation: Annotation): Annotation = annotation.fittedTo(target)

        override fun toEvent(): AnnotateSelectEvent = AnnotateSelectEvent.ResizeFinished(target)
    }
}
