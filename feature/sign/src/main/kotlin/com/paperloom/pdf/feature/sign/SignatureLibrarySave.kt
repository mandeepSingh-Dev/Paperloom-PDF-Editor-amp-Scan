/**
 * Saves drawn and typed signatures from Fill & Sign to the shared private library.
 */
package com.paperloom.pdf.feature.sign

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.signature.SignatureRepository
import com.paperloom.pdf.core.model.signature.SignatureDrawing
import com.paperloom.pdf.core.model.signature.StoredSignature
import com.paperloom.pdf.core.ui.error.toUiMessage
import kotlinx.coroutines.launch

/**
 * Coordinates library writes and leaves both editor drafts intact when a save fails.
 *
 * @param repository the private signature library.
 * @param host the current screen state, effects and coroutine scope.
 * @param place places a saved signature immediately when requested by the drawing pad.
 */
internal class SignatureLibrarySave(
    private val repository: SignatureRepository,
    private val host: SignHost,
    private val place: (StoredSignature) -> Unit
) {
    /**
     * Saves [drawing] and selects it in the library. If [placeOnSave] is true, requests PDF placement.
     *
     * A repository failure is shown using its catalogue title and leaves the current editor open.
     */
    fun save(drawing: SignatureDrawing, placeOnSave: Boolean = false) {
        if (host.state.isSaving) return
        host.update { copy(isSaving = true) }
        host.scope.launch {
            when (val result = repository.save(drawing)) {
                is AppResult.Success -> {
                    val saved = result.value
                    host.update {
                        // The Room observer can arrive after the save returns. Show the selected tile immediately.
                        val updated = (signatures.filterNot { it.id == saved.id } + saved)
                            .sortedWith(
                                compareByDescending<StoredSignature> { it.isDefault }
                                    .thenByDescending { it.createdMillis }
                            )
                        copy(
                            isSaving = false,
                            strokes = emptyList(),
                            signatures = updated,
                            selectedId = saved.id,
                            typedDraft = null
                        )
                    }
                    host.effect(SignEffect.ShowMessage(UiText.Resource(R.string.sign_saved)))
                    if (placeOnSave) place(saved)
                }
                is AppResult.Failure -> {
                    host.update { copy(isSaving = false) }
                    host.effect(SignEffect.ShowMessage(result.error.toUiMessage().title))
                }
            }
        }
    }
}
