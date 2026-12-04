/**
 * ViewModel of the Images to PDF screen (`feature:tools-create`, P10.1).
 *
 * Keeps the picked pictures (in page order) with their edits and the three page settings, opens the
 * Photo Picker once on first entry, reads each new picture's size in the background for the
 * "about 3.4 MB" estimate (through `FileRepository.describe`, on IO inside the repository; a
 * failure only hides the estimate), and on Start hands Processing a `ToolOptions.ImagesToPdf`. No
 * file work happens here; decoding and embedding run in `core:pdf`'s processor.
 *
 * The list lives in memory: after process death the screen starts empty (the Photo Picker's
 * temporary read grants would be gone by then anyway).
 */
package com.paperloom.pdf.feature.tools.create.images

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ImagePage
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.create.R
import com.paperloom.pdf.feature.tools.create.common.PictureEdit
import com.paperloom.pdf.feature.tools.create.common.PictureItem
import com.paperloom.pdf.feature.tools.create.common.moved
import com.paperloom.pdf.feature.tools.create.common.withPage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** Holds the picture list and starts the Images to PDF tool. */
@HiltViewModel
class ImagesToPdfViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val files: FileRepository
) : BaseViewModel<ImagesToPdfUiState, ImagesToPdfEvent, ImagesToPdfEffect>(
    ImagesToPdfUiState(tool = ToolRegistry[ToolId.ImagesToPdf])
) {

    /** Next picture key; keys are never reused on this screen. */
    private var nextKey = 0L

    init {
        // Open the Photo Picker straight away the first time (not again after rotation or a return
        // from Processing, which keep this ViewModel or the saved flag).
        if (savedStateHandle.get<Boolean>(KEY_AUTO_PICKED) != true) {
            savedStateHandle[KEY_AUTO_PICKED] = true
            sendEffect(ImagesToPdfEffect.OpenPhotoPicker)
        }
    }

    override fun onEvent(event: ImagesToPdfEvent) {
        when (event) {
            is ImagesToPdfEvent.PicturesPicked -> add(event.uris)
            ImagesToPdfEvent.AddPictures -> addPictures()
            is ImagesToPdfEvent.Remove -> setState { copy(pictures = pictures.filterNot { it.key == event.key }) }
            is ImagesToPdfEvent.Move -> setState { copy(pictures = pictures.moved(event.from, event.to)) }
            is ImagesToPdfEvent.Edit -> openEditor(event.key)
            ImagesToPdfEvent.EditRotateLeft -> updateEdit { it.rotatedLeft() }
            ImagesToPdfEvent.EditRotateRight -> updateEdit { it.rotatedRight() }
            is ImagesToPdfEvent.EditCrop -> updateEdit { it.cropped(event.crop) }
            ImagesToPdfEvent.EditResetCrop -> updateEdit { it.cropReset() }
            ImagesToPdfEvent.EditDone -> applyEdit()
            ImagesToPdfEvent.EditCancel -> setState { copy(editing = null) }
            is ImagesToPdfEvent.SetPageSize -> setState { copy(pageSize = event.size) }
            is ImagesToPdfEvent.SetMargin -> setState { copy(margin = event.margin) }
            is ImagesToPdfEvent.SetQuality -> setState { copy(quality = event.quality) }
            ImagesToPdfEvent.Start -> start()
        }
    }

    /** "Add": the picker while pictures still fit, or a note when the list is full. */
    private fun addPictures() {
        if (currentState.canAddMore) {
            sendEffect(ImagesToPdfEffect.OpenPhotoPicker)
        } else {
            sendEffect(ImagesToPdfEffect.ShowMessage(limitMessage()))
        }
    }

    /** Appends picked pictures (dropping repeats and anything over the limit) and reads their sizes. */
    private fun add(uris: List<String>) {
        if (uris.isEmpty()) return
        val state = currentState
        val known = state.pictures.mapTo(HashSet()) { it.page.uri }
        val fresh = uris.distinct().filterNot { it in known }
        val taken = fresh.take(state.remaining)
        val added = taken.map { PictureItem(key = nextKey++, page = ImagePage(uri = it)) }
        setState { copy(pictures = pictures + added) }
        if (taken.size < fresh.size) sendEffect(ImagesToPdfEffect.ShowMessage(limitMessage()))
        readSizes(added)
    }

    /** Sizes for the estimate; a picture whose size can't be read just keeps the estimate hidden. */
    private fun readSizes(items: List<PictureItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val found = items.mapNotNull { item ->
                files.describe(PdfDocumentRef(item.page.uri)).getOrNull()?.let { item.key to it.sizeBytes }
            }
            setState { copy(sizes = sizes + found) }
        }
    }

    private fun openEditor(key: Long) {
        val item = currentState.pictures.firstOrNull { it.key == key } ?: return
        setState { copy(editing = PictureEdit(key, item.page)) }
    }

    private fun updateEdit(change: (PictureEdit) -> PictureEdit) {
        setState { copy(editing = editing?.let(change)) }
    }

    private fun applyEdit() {
        val edit = currentState.editing ?: return
        setState { copy(pictures = pictures.withPage(edit.key, edit.page), editing = null) }
    }

    private fun start() {
        val state = currentState
        if (!state.canStart) return
        sendEffect(ImagesToPdfEffect.Start(state.options))
    }

    private fun limitMessage(): UiText = UiText.Resource(R.string.images_limit, listOf(ImagePage.MAX_PAGES))

    private companion object {
        /** Saved-state flag: the Photo Picker already opened once on this screen. */
        const val KEY_AUTO_PICKED = "images_auto_picked"
    }
}
