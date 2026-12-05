/**
 * Reduces Fill & Sign's placement events (`feature:sign`, P12.2 signature placement).
 *
 * Edits are the pure functions of `SignPlacements.kt`, applied to the host's document state. Only
 * dropping a signature reads anything: the PNG's pixel size, through `core:domain`'s
 * `AnnotationContentRepository.pictureSize` (IO in `core:pdf`), so the box gets the PNG's exact
 * ratio and the picture is never stretched. A failed read shows the catalogue title (ADR-006).
 */
package com.paperloom.pdf.feature.sign

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.annotation.AnnotationContentRepository
import com.paperloom.pdf.core.model.signature.StoredSignature
import com.paperloom.pdf.core.ui.error.toUiMessage
import kotlinx.coroutines.launch

/**
 * Placement events → document state.
 *
 * @param content reads a PNG's size.
 * @param host the ViewModel's state, effects and scope.
 */
class SignPlacementFlow(private val content: AnnotationContentRepository, private val host: SignHost) {

    /**
     * Handles one placement event.
     *
     * @param event the event.
     */
    fun onEvent(event: SignPlaceEvent) {
        when (event) {
            SignPlaceEvent.Place -> host.state.let { state ->
                state.signatures.firstOrNull { it.id == state.selectedId }?.let(::place)
            }
            is SignPlaceEvent.PageVisible -> host.updateDoc { copy(visiblePage = event.index) }
            is SignPlaceEvent.Selected -> host.updateDoc { copy(selectedId = event.id) }
            SignPlaceEvent.PageTapped -> host.updateDoc { copy(selectedId = null) }
            is SignPlaceEvent.Moved -> host.updateDoc { withMoved(event.id, event.dxPt, event.dyPt) }
            is SignPlaceEvent.Scaled -> host.updateDoc { withScaled(event.id, event.factor) }
            is SignPlaceEvent.CornerDragged -> host.updateDoc { withCornerDragged(event) }
            is SignPlaceEvent.Removed -> host.updateDoc { withRemoved(event.id) }
            SignPlaceEvent.AllPagesToggled -> host.updateDoc { withAllPagesToggled() }
        }
    }

    /**
     * Closes the signatures sheet and drops [signature] on the page in view once its PNG's size is
     * known (the sheet's "Place signature", or right after "Save & place").
     *
     * @param signature the saved signature to place.
     */
    fun place(signature: StoredSignature) {
        if (host.state.doc == null) return
        host.update { copy(showSheet = false, isManaging = false) }
        host.scope.launch {
            when (val size = content.pictureSize(signature.imageUri)) {
                is AppResult.Success -> host.updateDoc { withDropped(signature.imageUri, size.value.aspectRatio) }
                is AppResult.Failure -> host.effect(SignEffect.ShowMessage(size.error.toUiMessage().title))
            }
        }
    }
}
