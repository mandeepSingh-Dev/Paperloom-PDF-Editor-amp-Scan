/**
 * Previews generated text and copies conversion output to Android's requested destination.
 */
package com.paperloom.pdf.feature.tools.create.conversion

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.file.ConversionText
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.file.PdfConversionFiles
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ImageExportTarget
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.feature.tools.create.PdfConversionResultRoute
import com.paperloom.pdf.feature.tools.create.R
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State of the conversion result.
 *
 * @property textMode true for the text preview.
 * @property destination preferred export action for images.
 * @property name display name of the result, loaded from its private file.
 * @property bytes size of the displayed result variant.
 * @property plain preview without page markers.
 * @property marked preview with page markers.
 * @property keepPageBreaks which preview and full file should be used.
 * @property busy a save, export or share preparation is running.
 * @property error result load failure.
 * @property publishedCount number of exported images, when known.
 */
@Immutable
internal data class ConversionResultState(
    val textMode: Boolean,
    val destination: ImageExportTarget,
    val name: String? = null,
    val bytes: Long = -1,
    val plain: ConversionText? = null,
    val marked: ConversionText? = null,
    val keepPageBreaks: Boolean = true,
    val busy: Boolean = false,
    val error: UiText? = null,
    val publishedCount: Int? = null
) {
    /** Bounded preview for the selected text variant. */
    val preview: ConversionText? get() = if (keepPageBreaks) marked else plain

    /** MIME type for system share and create-document actions. */
    val mime: String get() = if (textMode) "text/plain" else "application/zip"

    /** Hides the display name and previews. */
    override fun toString(): String = "ConversionResultState(textMode=$textMode, busy=$busy)"
}

/** One-off results of conversion file actions. */
internal sealed interface ConversionResultEffect {
    /** Share the granted content [uri]. */
    data class Share(val uri: String) : ConversionResultEffect {
        override fun toString(): String = "Share(<redacted>)"
    }

    /** Copy the selected full text once it is within the clipboard limit. */
    data class Clipboard(val text: String) : ConversionResultEffect {
        override fun toString(): String = "Clipboard(<redacted>)"
    }

    /** Show [message] as transient feedback. */
    data class Message(val message: UiText) : ConversionResultEffect
}

/**
 * Uses private job outputs for preview and public export.
 *
 * @param savedStateHandle contains the result refs and the page-break preference.
 * @param files describes, shares and copies private results.
 * @param conversions reads bounded text and publishes image archive entries.
 */
@HiltViewModel
internal class ConversionResultViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val files: FileRepository,
    private val conversions: PdfConversionFiles
) : ViewModel() {
    private val route = savedStateHandle.toRoute<PdfConversionResultRoute>()
    private val outputs = route.outputs.map(::PdfDocumentRef)
    private val mutableState = MutableStateFlow(
        ConversionResultState(
            textMode = route.toolKey == ToolId.PdfToText.key,
            destination = ImageExportTarget.entries.firstOrNull { it.name == route.destination }
                ?: ImageExportTarget.Zip,
            keepPageBreaks = savedStateHandle[KEEP_BREAKS] ?: true,
            publishedCount = savedStateHandle[PUBLISHED_COUNT]
        )
    )
    private val channel = Channel<ConversionResultEffect>(Channel.BUFFERED)

    /** Result state and file action feedback. */
    val state = mutableState.asStateFlow()

    /** Share, clipboard and message effects. */
    val effects = channel.receiveAsFlow()

    init {
        load()
    }

    /** Loads result previews and initial display metadata. */
    private fun load() {
        viewModelScope.launch {
            val source = outputs.firstOrNull()
            if (source == null) {
                mutableState.update { it.copy(error = UiText.Resource(R.string.pdf_convert_missing)) }
                return@launch
            }
            if (state.value.textMode) {
                if (!loadPreview(source, marked = false)) return@launch
                val marked = outputs.getOrNull(1)
                if (marked == null || !loadPreview(marked, marked = true)) {
                    mutableState.update { it.copy(keepPageBreaks = false) }
                }
            }
            updateDescription()
        }
    }

    /** Reads one bounded variant for the preview. */
    private suspend fun loadPreview(ref: PdfDocumentRef, marked: Boolean): Boolean =
        when (val result = conversions.readText(ref, PREVIEW_LIMIT)) {
            is AppResult.Success -> {
                mutableState.update {
                    if (marked) it.copy(marked = result.value) else it.copy(plain = result.value)
                }
                true
            }
            is AppResult.Failure -> {
                if (!marked) mutableState.update { it.copy(error = result.error.toUiMessage().title) }
                false
            }
        }

    /** Selects the matching preview and complete file. */
    fun keepPageBreaks(keep: Boolean) {
        savedStateHandle[KEEP_BREAKS] = keep
        mutableState.update { it.copy(keepPageBreaks = keep) }
        viewModelScope.launch { updateDescription() }
    }

    /** Copies the selected text if it fits safely into one Android clipboard transaction. */
    fun copyText() = withOutput { output ->
        when (val text = conversions.readText(output, CLIPBOARD_LIMIT)) {
            is AppResult.Success -> {
                if (text.value.truncated) report(UiText.Resource(R.string.pdf_convert_clipboard_limit))
                else channel.send(ConversionResultEffect.Clipboard(text.value.text))
            }
            is AppResult.Failure -> report(text.error.toUiMessage().title)
        }
    }

    /** Shares the selected output using the existing app FileProvider. */
    fun share() = withOutput { output ->
        when (val uri = files.shareableUri(output)) {
            is AppResult.Success -> channel.send(ConversionResultEffect.Share(uri.value))
            is AppResult.Failure -> report(uri.error.toUiMessage().title)
        }
    }

    /** Writes the exact selected file into the system-created [destination]. */
    fun save(destination: PdfDocumentRef) = withOutput { output ->
        when (val result = files.copyDocument(output, destination)) {
            is AppResult.Success -> report(UiText.Resource(R.string.pdf_convert_saved))
            is AppResult.Failure -> report(result.error.toUiMessage().title)
        }
    }

    /** Saves all page images in the chosen [tree], or to Gallery for a null tree. */
    fun publish(tree: String?) = withOutput { archive ->
        when (val result = conversions.publishImages(archive, tree)) {
            is AppResult.Success -> {
                savedStateHandle[PUBLISHED_COUNT] = result.value
                mutableState.update { it.copy(publishedCount = result.value) }
            }
            is AppResult.Failure -> report(result.error.toUiMessage().title)
        }
    }

    /** Reports a refused legacy storage permission. */
    fun permissionDenied() {
        viewModelScope.launch { report(UiText.Resource(R.string.pdf_convert_permission)) }
    }

    /** Uses the current variant and guards against overlapping writes. */
    private fun withOutput(action: suspend (PdfDocumentRef) -> Unit) {
        val ref = selectedOutput() ?: return
        if (state.value.busy || state.value.name == null) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                action(ref)
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    /** Reports [message] via the result snackbar. */
    private suspend fun report(message: UiText) = channel.send(ConversionResultEffect.Message(message))

    /** Describes the selected output without sending its filename through navigation. */
    private suspend fun updateDescription() {
        val ref = selectedOutput() ?: return
        val loaded = files.describe(ref)
        if (ref != selectedOutput()) return
        when (loaded) {
            is AppResult.Success -> mutableState.update {
                it.copy(name = loaded.value.displayName, bytes = loaded.value.sizeBytes, error = null)
            }
            is AppResult.Failure -> mutableState.update { it.copy(error = loaded.error.toUiMessage().title) }
        }
    }

    /** Resolves the file for the currently selected result variant. */
    private fun selectedOutput(): PdfDocumentRef? =
        if (state.value.textMode && state.value.keepPageBreaks) outputs.getOrNull(1) else outputs.firstOrNull()

    private companion object {
        const val KEEP_BREAKS = "conversionKeepBreaks"
        const val PUBLISHED_COUNT = "conversionPublishedCount"
        const val PREVIEW_LIMIT = 12_000
        const val CLIPBOARD_LIMIT = 100_000
    }
}
