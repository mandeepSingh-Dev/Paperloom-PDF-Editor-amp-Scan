/**
 * ViewModel of form fill (`feature:sign`, P12.3 form fill, canvas `FormFill`).
 *
 * Turns [FormFillEvent]s into one [FormFillUiState]. Two helpers work through one [FormFillHost] (this ViewModel's
 * state, effects and scope), like Fill & Sign: `FormFillLoader` opens the pages and reads the fields,
 * `FormSaveFlow` runs the required-field check and the save sheet (through `FormSaver`). Edits are pure reducers
 * (`FormFillEdits.kt`). Nothing here logs field values or file names (ADR-007).
 */
package com.paperloom.pdf.feature.sign.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.paperloom.pdf.core.domain.analytics.EditorSaveReporter
import com.paperloom.pdf.core.model.form.FormDateFormat
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.state.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

/**
 * Turns form fill events into state changes and repository calls.
 *
 * @param savedStateHandle holds the route (document URI and password handle).
 * @param reads opens the document and reads its fields.
 * @param writes writes the filled PDF.
 * @param saveReporter reports completed form writes.
 */
@HiltViewModel
class FormFillViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    reads: FormReadRepositories,
    writes: FormWriteRepositories,
    saveReporter: EditorSaveReporter
) : BaseViewModel<FormFillUiState, FormFillEvent, FormFillEffect>(initialState(savedStateHandle)) {

    /** This ViewModel as the helpers see it. */
    private val host = object : FormFillHost {
        override val state: FormFillUiState get() = currentState
        override val scope: CoroutineScope get() = viewModelScope
        override fun update(reducer: FormFillUiState.() -> FormFillUiState) = setState(reducer)
        override fun effect(effect: FormFillEffect) = sendEffect(effect)
    }

    /** Opens the pages and reads the fields. */
    private val loader = FormFillLoader(
        reads,
        currentState.document,
        savedStateHandle.toRoute<FormFillRoute>().passwordId,
        host
    )

    /** The required-field check, the save sheet and the discard dialog. */
    private val saveFlow = FormSaveFlow(
        FormSaver(writes, reads.viewer, currentState.document) { loader.password },
        host,
        saveReporter
    )

    init {
        loader.load()
    }

    override fun onEvent(event: FormFillEvent) {
        when (event) {
            is FormEditEvent -> setState { reduce(event) }
            is FormSaveEvent -> saveFlow.onEvent(event)
            FormFillEvent.Close ->
                if (currentState.hasUnsaved) {
                    setState { copy(overlay = FormOverlay.DiscardConfirm) }
                } else {
                    sendEffect(FormFillEffect.Close)
                }
            is FormFillEvent.ErrorAction -> loader.onErrorAction(event.action)
        }
    }

    override fun onCleared() {
        // Returns at once; the render session is released in the background.
        loader.close()
        super.onCleared()
    }
}

/** The first state: the route's document, and the date format of the device's region. */
private fun initialState(savedStateHandle: SavedStateHandle): FormFillUiState = FormFillUiState(
    document = PdfDocumentRef(savedStateHandle.toRoute<FormFillRoute>().documentUri),
    defaultDateFormat = FormDateFormat.defaultFor(Locale.getDefault().country)
)
