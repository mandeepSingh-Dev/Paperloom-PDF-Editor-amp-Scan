/** Keeps PDF translation requests and both texts private to the active destination. */
package com.paperloom.pdf.batch

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.tool.PdfTranslation
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.domain.tool.TranslationOutcome
import com.paperloom.pdf.core.domain.tool.TranslationRequest
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Translation screen data. Source and result values are redacted by the model type. */
internal data class TranslateState(
    val busy: Boolean = false,
    val result: TranslationOutcome.Text? = null,
    val downloadCount: Int = 0,
    val message: Int? = null,
    val error: AppError? = null
)

/** Runs PDF extraction and translation through the local translation service. */
@HiltViewModel
internal class TranslateViewModel @Inject constructor(
    private val service: PdfTranslation,
    private val drafts: ToolSecretStore,
    savedState: SavedStateHandle
) : ViewModel() {
    private val draftId: String? = savedState["draftId"]
    private val mutableState = MutableStateFlow(TranslateState())
    val state = mutableState.asStateFlow()

    /** Languages available in the installed translation SDK. */
    val languages = service.languageTags
    private var request: Pair<PdfDocumentRef?, TranslationRequest>? = null
    private var running: Job? = null
    private var pendingSave: String? = null

    /** Starts local work or asks for permission if a required pack is not available over Wi-Fi. */
    fun translate(ref: PdfDocumentRef?, options: TranslationRequest) {
        if (mutableState.value.busy || pendingSave != null) return
        request = ref to options
        mutableState.value = TranslateState(busy = true)
        running = viewModelScope.launch {
            val result = if (ref == null) {
                val text = draftId?.let(drafts::get)
                if (text == null) {
                    mutableState.value = TranslateState(message = R.string.batch_selection_expired)
                    return@launch
                }
                service.translateSelection(text, options)
            } else {
                service.translate(ref, options)
            }
            mutableState.value = when (result) {
                is AppResult.Success -> result.value.uiState()
                is AppResult.Failure -> TranslateState(error = result.error)
            }
        }
    }

    /** Uses the mobile-data permission for this exact request. */
    fun confirmDownload() {
        val (ref, options) = request ?: return
        translate(ref, options.copy(allowMobileData = true))
    }

    /** Drops a download prompt or cancels the PDF screen's active wait. */
    fun cancel() {
        running?.cancel()
        request = null
        mutableState.value = TranslateState()
    }

    /** Captures the displayed translation before Android opens the destination picker. */
    fun beginSave(): Boolean {
        val current = mutableState.value
        if (current.busy || pendingSave != null) return false
        pendingSave = current.result?.translated
        return pendingSave != null
    }

    /** Saves the captured result only when the user picked a destination. */
    fun save(destination: PdfDocumentRef?) {
        val text = pendingSave
        pendingSave = null
        if (text == null || destination == null) return
        mutableState.update { it.copy(busy = true, message = null, error = null) }
        running = viewModelScope.launch {
            when (val result = service.saveText(destination, text)) {
                is AppResult.Success -> mutableState.update { it.copy(busy = false, message = R.string.batch_saved) }
                is AppResult.Failure -> mutableState.update { it.copy(busy = false, error = result.error) }
            }
        }
    }

    override fun onCleared() {
        draftId?.let(drafts::remove)
        super.onCleared()
    }

    /** Displays a localized launcher error while retaining the translation. */
    fun exportError(message: Int) {
        mutableState.update { it.copy(message = message) }
    }
}

private fun TranslationOutcome.uiState(): TranslateState = when (this) {
    is TranslationOutcome.Text -> TranslateState(result = this)
    is TranslationOutcome.DownloadConfirmation -> TranslateState(downloadCount = modelCount)
    TranslationOutcome.InvalidPages -> TranslateState(message = R.string.batch_invalid_pages)
    TranslationOutcome.NoText -> TranslateState(message = R.string.batch_no_text)
    TranslationOutcome.TooLong -> TranslateState(message = R.string.batch_too_long)
}
