/**
 * In-process handoff from Viewer to its speech service (feature:viewer, P15.6).
 */
package com.paperloom.pdf.feature.viewer.speech

import android.content.Context
import android.content.Intent
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.error.toUiMessage
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shares player state with the owning Viewer. All functions are called on the main thread.
 * @param context starts the foreground playback service following a Viewer action.
 */
@Singleton
class ReadAloudBridge @Inject constructor(@ApplicationContext private val context: Context) {
    private val mutableState = MutableStateFlow<SpeechSnapshot?>(null)
    private var pending: SpeechRequest? = null
    private var handler: ((SpeechAction) -> Unit)? = null

    /** Updates for the current Viewer owner. */
    internal val state = mutableState.asStateFlow()

    /** Accepts one [request]. The intent carries no PDF data or credentials. */
    internal fun start(request: SpeechRequest) {
        pending = request
        mutableState.value = SpeechSnapshot(request.owner, ReadAloudState(request.firstPage))
        try {
            context.startForegroundService(Intent(context, ReadAloudService::class.java).setAction(START))
        } catch (_: IllegalStateException) {
            failStart(request)
        } catch (_: SecurityException) {
            failStart(request)
        }
    }

    /** Dispatches an [action] only from the owning [owner] token. */
    internal fun send(owner: Any, action: SpeechAction) {
        if (mutableState.value?.owner !== owner) return
        if (action == SpeechAction.Stop) {
            pending = null
            mutableState.value = null
        }
        if (pending == null || action == SpeechAction.Stop) handler?.invoke(action)
    }

    /** @return the one pending foreground request, if it was not cancelled. */
    internal fun takeRequest(): SpeechRequest? = pending.also { pending = null }

    /** Routes future commands to the current service [control] callback. */
    internal fun connect(control: (SpeechAction) -> Unit) {
        handler = control
    }

    /** Disconnects [control] if this service instance still owns it. */
    internal fun disconnect(control: (SpeechAction) -> Unit) {
        if (handler === control) handler = null
    }

    /** Updates the player only when [owner] still owns its state. */
    internal fun publish(owner: Any, player: ReadAloudState?) {
        if (mutableState.value?.owner === owner) {
            mutableState.value = player?.let { SpeechSnapshot(owner, it) }
        }
    }

    private fun failStart(request: SpeechRequest) {
        pending = null
        val error = AppError.ToolFailed().toUiMessage()
        publish(request.owner, ReadAloudState(request.firstPage, phase = SpeechPhase.Error, error = error))
    }

    internal companion object {
        /** Private service action for starting a queued Viewer request. */
        const val START = "com.paperloom.pdf.readaloud.START"
    }
}

/**
 * A playback request kept only in process memory.
 * @param document open PDF reference.
 * @param password optional password for the PDF reader.
 */
internal class SpeechRequest(
    val owner: Any,
    val document: PdfDocumentRef,
    val password: String?,
    val firstPage: Int,
    val pageCount: Int
)

/** A visible [player] and the Viewer [owner] token it belongs to. */
internal class SpeechSnapshot(val owner: Any, val player: ReadAloudState)
