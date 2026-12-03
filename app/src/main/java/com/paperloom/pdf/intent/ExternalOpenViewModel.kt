/**
 * ViewModel managing external file open requests (`:app`, intent, P6.2).
 *
 * Received intents are parsed into [PdfDocumentRef], and persistable read access is requested
 * via [FileRepository.keepAccess] off the main thread (ADR-002). Emits one-off navigation requests
 * to open the viewer.
 */
package com.paperloom.pdf.intent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Manages external document requests from incoming VIEW and SEND intents. */
@HiltViewModel
class ExternalOpenViewModel @Inject constructor(
    private val fileRepository: FileRepository,
    private val logger: Logger
) : ViewModel() {

    private val _externalOpenRef = MutableStateFlow<PdfDocumentRef?>(null)
    val externalOpenRef: StateFlow<PdfDocumentRef?> = _externalOpenRef.asStateFlow()

    private val _isExternalOrigin = MutableStateFlow(false)
    val isExternalOrigin: StateFlow<Boolean> = _isExternalOrigin.asStateFlow()

    /**
     * Handles an incoming document reference from an external intent.
     *
     * @param ref the document reference parsed from the intent.
     */
    fun handleExternalOpen(ref: PdfDocumentRef) {
        _isExternalOrigin.value = true
        _externalOpenRef.value = ref
        viewModelScope.launch {
            try {
                fileRepository.keepAccess(ref)
                logger.d("ExternalOpenViewModel") { "Kept access for external document" }
            } catch (e: Exception) {
                logger.d("ExternalOpenViewModel") { "Failed to keep access for external document (continuing)" }
            }
        }
    }

    /** Clears the pending external open reference after navigation consumes it. */
    fun consumeExternalOpen() {
        _externalOpenRef.value = null
    }

    /** Marks that the viewer was opened internally (e.g. from Home or Files). */
    fun setInternalOrigin() {
        _isExternalOrigin.value = false
    }
}
