/**
 * State, events and effects of Fill & Sign (`feature:sign`, P12.1 signature pad, canvas `Sign`).
 *
 * One immutable [SignUiState] per screen (CLAUDE.md). The pad's finished strokes live here; the
 * stroke under the finger changes every frame, so it stays in the pad's composition and arrives
 * once, on finger up, as [SignEvent.StrokeFinished] (the same split as Annotate's drawing layer).
 */
package com.paperloom.pdf.feature.sign

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.signature.SignatureStroke
import com.paperloom.pdf.core.model.signature.StoredSignature

/**
 * What Fill & Sign shows.
 *
 * @property signatures saved signatures, default first, then newest first.
 * @property isLoading true until the saved list is first read.
 * @property selectedId the highlighted saved signature (the one P12.2 will place), or null.
 * @property showSheet true while the "Your signatures" sheet is open (it opens with the screen).
 * @property isManaging true in Manage mode: tiles show Delete and a tap makes a tile the default.
 * @property strokes the pad's finished strokes, in pad pixels.
 * @property inkIndex index into `PaperloomInks.signatureSwatches` (0 = black, the default).
 * @property padWidth the pad's measured width in pixels (0 before the first layout).
 * @property padHeight the pad's measured height in pixels.
 * @property isSaving true while a save runs (the Save button shows a spinner).
 * @property pendingDeleteId the signature the delete dialog asks about, or null when it is closed.
 */
data class SignUiState(
    val signatures: List<StoredSignature> = emptyList(),
    val isLoading: Boolean = true,
    val selectedId: Long? = null,
    val showSheet: Boolean = true,
    val isManaging: Boolean = false,
    val strokes: List<SignatureStroke> = emptyList(),
    val inkIndex: Int = 0,
    val padWidth: Float = 0f,
    val padHeight: Float = 0f,
    val isSaving: Boolean = false,
    val pendingDeleteId: Long? = null
) {
    /** True when the pad holds ink that can be cleared or saved. */
    val hasInk: Boolean get() = strokes.isNotEmpty()
}

/** User actions on Fill & Sign. */
sealed interface SignEvent {
    /** ✕ or back: leave the screen. */
    data object Close : SignEvent

    /** Open the "Your signatures" sheet. */
    data object OpenSheet : SignEvent

    /** The sheet was swiped away, the scrim tapped or back pressed. */
    data object DismissSheet : SignEvent

    /** The Manage / Done pill. */
    data object ToggleManage : SignEvent

    /** A saved tile was tapped: selects it, or in Manage mode makes it the default. */
    data class TileTapped(val id: Long) : SignEvent

    /** The Add tile: start a new signature on an empty pad. */
    data object NewSignature : SignEvent

    /** A tile's Delete button (Manage mode): asks first. */
    data class DeleteRequested(val id: Long) : SignEvent

    /** The delete dialog's Delete. */
    data object DeleteConfirmed : SignEvent

    /** The delete dialog's Cancel, or the dialog dismissed. */
    data object DeleteDismissed : SignEvent

    /** The pad was laid out at [width] × [height] pixels. */
    data class PadMeasured(val width: Float, val height: Float) : SignEvent

    /** A finger lifted from the pad after drawing [stroke]. */
    data class StrokeFinished(val stroke: SignatureStroke) : SignEvent

    /** An ink dot was tapped ([index] into `PaperloomInks.signatureSwatches`). */
    data class InkSelected(val index: Int) : SignEvent

    /** Clear: empties the pad. */
    data object Clear : SignEvent

    /** Save signature. */
    data object Save : SignEvent
}

/** One-off effects for the screen. */
sealed interface SignEffect {
    /** Leave the screen. */
    data object Close : SignEffect

    /** Show [message] in a snackbar. */
    data class ShowMessage(val message: UiText) : SignEffect
}
