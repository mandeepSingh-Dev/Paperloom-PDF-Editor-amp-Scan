/**
 * About screen state (:app). Selects bundled documents and requests the generated OSS viewer or trusted web links.
 */
package com.paperloom.pdf.about

import androidx.compose.runtime.Immutable
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.state.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * About presentation state.
 *
 * @property document open offline document, if any.
 * @property sections text in document order, null until loaded.
 * @property error catalogue error for a failed read or unavailable activity.
 */
@Immutable
internal data class AboutState(
    val document: AboutDocument? = null,
    val sections: List<String>? = null,
    val error: UiMessage? = null
)

/** User and platform events for About. */
internal sealed interface AboutEvent {
    /** Displays [document] offline. */
    data class Read(val document: AboutDocument) : AboutEvent

    /** Opens the bundled HTTPS URL identified by [urlRes]. */
    data class Visit(val urlRes: Int) : AboutEvent

    /** Opens the build-generated third-party list. */
    data object AllLicenses : AboutEvent

    /** An external activity was unavailable. */
    data object Unavailable : AboutEvent

    /** Closes the current document or error. */
    data object Dismiss : AboutEvent
}

/** One-off activity launches from About. */
internal sealed interface AboutEffect {
    /** Opens [urlRes] in the default browser. */
    data class Browser(val urlRes: Int) : AboutEffect

    /** Shows the OSS Licenses activity. */
    data object AllLicenses : AboutEffect
}

/**
 * Drives About and its document reader.
 *
 * @param documents source of the packaged legal and license text.
 */
@HiltViewModel
internal class AboutViewModel @Inject constructor(
    private val documents: AboutDocuments
) : BaseViewModel<AboutState, AboutEvent, AboutEffect>(AboutState()) {
    private var reader: Job? = null

    /** Handles [event] from About. */
    override fun onEvent(event: AboutEvent) {
        when (event) {
            is AboutEvent.Read -> read(event.document)
            is AboutEvent.Visit -> sendEffect(AboutEffect.Browser(event.urlRes))
            AboutEvent.AllLicenses -> sendEffect(AboutEffect.AllLicenses)
            AboutEvent.Unavailable -> setState { copy(error = AppError.Unknown().toUiMessage()) }
            AboutEvent.Dismiss -> {
                reader?.cancel()
                setState { AboutState() }
            }
        }
    }

    private fun read(document: AboutDocument) {
        reader?.cancel()
        setState { AboutState(document = document) }
        reader = viewModelScope.launch {
            when (val result = documents.read(document)) {
                is AppResult.Success -> setState { copy(sections = result.value) }
                is AppResult.Failure -> setState { copy(error = result.error.toUiMessage()) }
            }
        }
    }
}
