/**
 * ViewModel of the Blank PDF screen (`feature:tools-create`, P10.2).
 *
 * Holds the three choices and, on Start, hands Processing a `ToolOptions.BlankPdf`; the pages are
 * written later by `core:pdf`'s `BlankPdfProcessor` on IO.
 */
package com.paperloom.pdf.feature.tools.create.blank

import com.paperloom.pdf.core.model.tool.PdfPageSize
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.state.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Holds the Blank PDF choices. */
@HiltViewModel
class BlankPdfViewModel @Inject constructor() : BaseViewModel<BlankPdfUiState, BlankPdfEvent, BlankPdfEffect>(
    BlankPdfUiState(tool = ToolRegistry[ToolId.BlankPdf])
) {

    override fun onEvent(event: BlankPdfEvent) {
        when (event) {
            // Fit image has no meaning without a picture; it falls back to A4.
            is BlankPdfEvent.SetPageSize -> setState {
                copy(pageSize = if (event.size == PdfPageSize.FitImage) PdfPageSize.A4 else event.size)
            }
            is BlankPdfEvent.SetLandscape -> setState { copy(landscape = event.landscape) }
            is BlankPdfEvent.SetPageCount -> setState {
                copy(pageCount = event.count.coerceIn(1, ToolOptions.BLANK_MAX_PAGES))
            }
            BlankPdfEvent.Start -> sendEffect(BlankPdfEffect.Start(currentState.options))
        }
    }
}
