/**
 * Loads PDF geometry for image export settings without decoding bitmaps.
 */
package com.paperloom.pdf.feature.tools.create.conversion

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.annotation.PageGeometryRepository
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.feature.tools.create.PdfImagesRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Loads details and stores the selected image export settings.
 *
 * @param savedStateHandle contains the picked file URI.
 * @param files describes the picked file.
 * @param geometry reads page sizes for the estimate.
 */
@HiltViewModel
internal class PdfImagesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val geometry: PageGeometryRepository
) : ViewModel() {
    private val ref = PdfDocumentRef(savedStateHandle.toRoute<PdfImagesRoute>().sourceUri)
    private val mutableState = MutableStateFlow(PdfImagesState(ref))

    /** Configure state observed by Compose. */
    val state = mutableState.asStateFlow()

    init {
        load()
    }

    /** Replaces conversion settings with [options], retaining the source and geometry. */
    fun setOptions(options: ToolOptions.PdfToImages) = mutableState.update { it.copy(options = options) }

    /** Loads or retries the file read. */
    fun load() {
        mutableState.update { it.copy(error = null, file = null) }
        viewModelScope.launch {
            val result = files.describe(ref).flatMap { file ->
                geometry.pageGeometries(ref).flatMap { AppResult.Success(file to it) }
            }
            when (result) {
                is AppResult.Success ->
                    mutableState.update { it.copy(file = result.value.first, pages = result.value.second) }
                is AppResult.Failure ->
                    mutableState.update { it.copy(error = result.error.toUiMessage()) }
            }
        }
    }
}
