/**
 * ViewModel of the Scan flow (`feature:tools-create`, P10.3).
 *
 * Opens Google's scanner on first entry, collects its pages, and keeps the Scan review edits (order,
 * per-page filter / rotation / crop, name, page size, quality). Retake re-opens the scanner for one
 * page and swaps it in; "+" scans more pages up to the 50-page limit. Done hands Processing a
 * `ToolOptions.Scan`; the JPEGs are decoded and embedded later by `core:pdf`'s `ImagePdfProcessor`
 * on IO — no file work happens here.
 *
 * When the scanner can't start (no Google Play services) the flow shows catalogue E60 with "Make a
 * PDF from photos" (ADR-006); with pages already scanned it only shows a snackbar.
 */
package com.paperloom.pdf.feature.tools.create.scan

import androidx.lifecycle.SavedStateHandle
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.billing.EntitlementRepository
import com.paperloom.pdf.core.model.tool.ImagePage
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import com.paperloom.pdf.feature.tools.create.common.PictureEdit
import com.paperloom.pdf.feature.tools.create.common.PictureItem
import com.paperloom.pdf.feature.tools.create.common.moved
import com.paperloom.pdf.feature.tools.create.common.withPage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

/**
 * Runs the scanner and Scan review.
 *
 * @param savedStateHandle remembers the initial scanner launch.
 * @param time names a fresh scan.
 * @param billing gates searchable scans through verified Pro ownership.
 */
@HiltViewModel
class ScanViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    time: TimeSource,
    private val billing: EntitlementRepository
) : BaseViewModel<ScanUiState, ScanEvent, ScanEffect>(
    ScanUiState(tool = ToolRegistry[ToolId.Scan], name = defaultName(time.nowMillis()))
) {

    /** Next page key; never reused. */
    private var nextKey = 0L

    /** The page a Retake will replace, or null when the scanner adds pages. */
    private var retakeKey: Long? = null

    init {
        // Open the scanner once on first entry (not again after rotation, which keeps this
        // ViewModel, or after process death, which restores the saved flag).
        if (savedStateHandle.get<Boolean>(KEY_AUTO_SCANNED) != true) {
            savedStateHandle[KEY_AUTO_SCANNED] = true
            sendEffect(ScanEffect.LaunchScanner(ImagePage.MAX_PAGES))
        }
    }

    override fun onEvent(event: ScanEvent) {
        when (event) {
            is ScanEvent.ScannerPages -> onPages(event.uris)
            ScanEvent.ScannerCancelled -> onCancelled()
            ScanEvent.ScannerUnavailable -> onUnavailable()
            is ScanEvent.SelectPage -> setState {
                copy(current = event.index.coerceIn(0, pages.lastIndex.coerceAtLeast(0)))
            }
            is ScanEvent.SetFilter -> updateCurrent { it.copy(filter = event.filter) }
            ScanEvent.Rotate -> updateCurrent { it.rotatedClockwise() }
            ScanEvent.Crop -> openEditor()
            ScanEvent.Retake -> retake()
            ScanEvent.AddPages -> addPages()
            ScanEvent.Delete -> delete()
            ScanEvent.OpenReorder -> setState { copy(reordering = true) }
            ScanEvent.CloseReorder -> setState { copy(reordering = false) }
            is ScanEvent.Move -> move(event.from, event.to)
            ScanEvent.StartRename -> setState { copy(rename = ScanRename(text = name)) }
            is ScanEvent.RenameChanged -> setState { copy(rename = rename?.copy(text = event.text, error = null)) }
            ScanEvent.RenameConfirm -> confirmRename()
            ScanEvent.RenameDismiss -> setState { copy(rename = null) }
            is ScanEvent.SetPageSize -> setState { copy(pageSize = event.size) }
            is ScanEvent.SetQuality -> setState { copy(quality = event.quality) }
            is ScanEvent.SetSearchable -> {
                if (event.enabled && !billing.entitlement.value.isPro) {
                    sendEffect(ScanEffect.OcrLocked)
                } else {
                    setState { copy(searchable = event.enabled) }
                }
            }
            ScanEvent.EditRotateLeft -> updateEdit { it.rotatedLeft() }
            ScanEvent.EditRotateRight -> updateEdit { it.rotatedRight() }
            is ScanEvent.EditCrop -> updateEdit { it.cropped(event.crop) }
            ScanEvent.EditResetCrop -> updateEdit { it.cropReset() }
            ScanEvent.EditDone -> applyEdit()
            ScanEvent.EditCancel -> setState { copy(editing = null) }
            ScanEvent.Back -> back()
            ScanEvent.DiscardConfirm -> {
                setState { copy(confirmDiscard = false) }
                sendEffect(ScanEffect.Leave)
            }
            ScanEvent.DiscardDismiss -> setState { copy(confirmDiscard = false) }
            is ScanEvent.ErrorAction -> onErrorAction(event.action)
            ScanEvent.Done -> done()
        }
    }

    /** Pages from the scanner: swap in a retake, or append new pages (capped at the limit). */
    private fun onPages(uris: List<String>) {
        val replacing = retakeKey
        retakeKey = null
        if (replacing != null) {
            val uri = uris.firstOrNull() ?: return
            // A retake is a fresh photo: its old filter stays (the user picked it for this page),
            // but rotation and crop belonged to the old picture.
            setState {
                val old = pages.firstOrNull { it.key == replacing } ?: return@setState this
                copy(pages = pages.withPage(replacing, ImagePage(uri = uri, filter = old.page.filter)))
            }
            return
        }
        val state = currentState
        val added = uris.take(state.remaining).map { PictureItem(key = nextKey++, page = ImagePage(uri = it)) }
        if (added.isEmpty()) return
        setState {
            copy(
                phase = ScanPhase.Review,
                pages = pages + added,
                // Show the first new page.
                current = pages.size,
                unavailable = null
            )
        }
    }

    /** The scanner was closed: with nothing scanned the flow ends. */
    private fun onCancelled() {
        retakeKey = null
        if (currentState.pages.isEmpty()) sendEffect(ScanEffect.Leave)
    }

    /** E60: full-screen with nothing scanned, a snackbar otherwise. */
    private fun onUnavailable() {
        retakeKey = null
        val message = AppError.ScannerUnavailable().toUiMessage()
        if (currentState.pages.isEmpty()) {
            setState { copy(phase = ScanPhase.Unavailable, unavailable = message) }
        } else {
            sendEffect(ScanEffect.ShowMessage(message.body))
        }
    }

    private fun onErrorAction(action: UiAction) {
        if (action == UiAction.ImagesToPdf) {
            sendEffect(ScanEffect.OpenImagesToPdf)
        } else {
            sendEffect(ScanEffect.Leave)
        }
    }

    private fun retake() {
        val page = currentState.currentPage ?: return
        retakeKey = page.key
        sendEffect(ScanEffect.LaunchScanner(pageLimit = 1))
    }

    private fun addPages() {
        val state = currentState
        if (!state.canAddMore) return
        retakeKey = null
        sendEffect(ScanEffect.LaunchScanner(pageLimit = state.remaining))
    }

    private fun delete() {
        if (!currentState.canDelete) return
        setState {
            val remainingPages = pages.filterIndexed { index, _ -> index != current }
            copy(pages = remainingPages, current = current.coerceAtMost(remainingPages.lastIndex))
        }
    }

    /** Moves a page and keeps the same page selected. */
    private fun move(from: Int, to: Int) {
        setState {
            val selectedKey = currentPage?.key
            val reordered = pages.moved(from, to)
            copy(pages = reordered, current = reordered.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0))
        }
    }

    private fun confirmRename() {
        val rename = currentState.rename ?: return
        when (val result = FileNameValidator.normalizePdfName(rename.text)) {
            is AppResult.Success -> setState { copy(name = result.value.removeSuffix(PDF_SUFFIX), rename = null) }
            is AppResult.Failure -> setState {
                copy(
                    rename = rename.copy(
                        error = result.error.toUiMessage().body,
                        shakeTrigger = rename.shakeTrigger + 1
                    )
                )
            }
        }
    }

    private fun updateCurrent(change: (ImagePage) -> ImagePage) {
        val item = currentState.currentPage ?: return
        setState { copy(pages = pages.withPage(item.key, change(item.page))) }
    }

    private fun openEditor() {
        val item = currentState.currentPage ?: return
        setState { copy(editing = PictureEdit(item.key, item.page)) }
    }

    private fun updateEdit(change: (PictureEdit) -> PictureEdit) {
        setState { copy(editing = editing?.let(change)) }
    }

    private fun applyEdit() {
        val edit = currentState.editing ?: return
        setState { copy(pages = pages.withPage(edit.key, edit.page), editing = null) }
    }

    /** Back: close whatever is open first; leaving with pages asks before discarding them. */
    private fun back() {
        val state = currentState
        when {
            state.editing != null -> setState { copy(editing = null) }
            state.reordering -> setState { copy(reordering = false) }
            state.pages.isNotEmpty() -> setState { copy(confirmDiscard = true) }
            else -> sendEffect(ScanEffect.Leave)
        }
    }

    private fun done() {
        val state = currentState
        if (!state.canFinish) return
        if (state.searchable && !billing.entitlement.value.isPro) {
            setState { copy(searchable = false) }
            sendEffect(ScanEffect.OcrLocked)
        } else {
            sendEffect(ScanEffect.Start(state.options))
        }
    }

    private companion object {
        /** Saved-state flag: the scanner already opened once in this flow. */
        const val KEY_AUTO_SCANNED = "scan_auto_scanned"

        const val PDF_SUFFIX = ".pdf"

        /** "Scan_2026-12-04_18-42" (Locale.ROOT keeps the digits ASCII on every phone). */
        val NAME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm", Locale.ROOT)

        fun defaultName(nowMillis: Long): String =
            "Scan_" + NAME_FORMAT.format(Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()))
    }
}
