/**
 * Sentence navigation and playback for one PDF (feature:viewer, P15.6).
 */
package com.paperloom.pdf.feature.viewer.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.viewer.DocumentSearchRepository
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.feature.viewer.R
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Owns the current PDF page and coordinates extraction, speech and the visible playhead on Main. */
internal class ReadAloudPlayback(
    context: Context,
    private val scope: CoroutineScope,
    private val repository: DocumentSearchRepository,
    private val request: SpeechRequest,
    private val publish: (ReadAloudState) -> Unit
) {
    private var state = ReadAloudState(request.firstPage)
        set(value) {
            field = value
            publish(value)
        }
    private var read: Job? = null
    private var page: SpeechPage? = null
    private var sentence = 0
    private var sequence = 0
    private var utterance: String? = null
    private var playWhenReady = true
    private var speechReady = false
    private val speech = OfflineSpeechEngine(
        context,
        ready = ::onReady,
        ended = ::onUtteranceEnded,
        lostFocus = { dispatch(SpeechAction.Pause) }
    )
    private val initTimeout = scope.launch {
        delay(Initialization.TIMEOUT_MS)
        if (!speechReady) fail(AppError.TimedOut())
    }

    /** Loads the starting PDF page, advancing across image-only pages if needed. */
    fun begin() = load(request.firstPage, forward = true)

    /** Applies a user or media [action]. Stop is owned by the foreground service. */
    fun dispatch(action: SpeechAction) {
        when (action) {
            SpeechAction.Play -> {
                playWhenReady = true
                speakIfReady()
            }

            SpeechAction.Pause -> {
                playWhenReady = false
                cancelSpeech()
                if (page != null) state = state.copy(phase = SpeechPhase.Paused)
            }

            SpeechAction.Previous -> step(forward = false)
            SpeechAction.Next -> step(forward = true)
            SpeechAction.ChangeSpeed -> {
                val next = (SPEECH_RATES.indexOf(state.speed) + 1) % SPEECH_RATES.size
                restart(state.copy(speed = SPEECH_RATES[next]))
            }

            is SpeechAction.SelectVoice -> if (speech.select(action.id)) restart(state.copy(voice = action.id))
            SpeechAction.Stop -> Unit
        }
    }

    /** Cancels extraction, stops speech and releases platform resources. */
    fun close() {
        initTimeout.cancel()
        read?.cancel()
        speech.close()
    }

    private fun onReady(voices: List<OfflineVoice>, active: String?) {
        if (active == null) {
            fail(AppError.ToolFailed(), UiText.Resource(R.string.viewer_speech_no_voice))
        } else {
            speechReady = true
            initTimeout.cancel()
            state = state.copy(voices = voices, voice = active)
            speakIfReady()
        }
    }

    private fun onUtteranceEnded(id: String, success: Boolean) {
        if (utterance != id) return
        utterance = null
        if (success) step(forward = true) else fail(AppError.ToolFailed())
    }

    private fun load(first: Int, forward: Boolean) {
        read?.cancel()
        cancelSpeech(releaseFocus = false)
        state = state.copy(phase = SpeechPhase.Loading)
        read = scope.launch {
            val candidates = if (forward) first until request.pageCount else first downTo 0
            for (index in candidates) {
                when (val result = repository.readSelectablePage(request.document, index, request.password)) {
                    is AppResult.Failure -> {
                        fail(result.error)
                        return@launch
                    }

                    is AppResult.Success -> {
                        val candidate = withContext(Dispatchers.Default) {
                            SpeechPage(result.value, Locale.getDefault(), TextToSpeech.getMaxSpeechInputLength())
                        }
                        if (candidate.size > 0) {
                            page = candidate
                            sentence = if (forward) 0 else candidate.size - 1
                            read = null
                            showPosition(candidate, index)
                            return@launch
                        }
                    }
                }
            }
            read = null
            if (page == null) fail(AppError.NoText()) else dispatch(SpeechAction.Pause)
        }
    }

    private fun step(forward: Boolean) {
        val current = page ?: return
        if (state.phase == SpeechPhase.Loading || read?.isActive == true) return
        val next = sentence + if (forward) 1 else -1
        if (next in 0 until current.size) {
            cancelSpeech(releaseFocus = false)
            sentence = next
            showPosition(current, state.pageIndex)
        } else {
            val adjacent = state.pageIndex + if (forward) 1 else -1
            if (adjacent in 0 until request.pageCount) load(adjacent, forward)
            else if (forward) dispatch(SpeechAction.Pause)
        }
    }

    private fun showPosition(current: SpeechPage, index: Int) {
        state = state.copy(
            pageIndex = index,
            phase = if (speechReady) SpeechPhase.Paused else SpeechPhase.Loading,
            bounds = current.bounds(sentence),
            progress = (sentence + 1f) / current.size
        )
        speakIfReady()
    }

    private fun restart(updated: ReadAloudState) {
        if (utterance != null) cancelSpeech(releaseFocus = false)
        state = updated
        speakIfReady()
    }

    private fun speakIfReady() {
        val current = page ?: return
        if (!speechReady || !playWhenReady || utterance != null) return
        // While looking for a new page, [page] still holds the last valid playhead.
        if (read?.isActive == true) return
        val id = (++sequence).toString()
        utterance = id
        if (speech.speak(current.text(sentence), state.speed, id)) {
            state = state.copy(phase = SpeechPhase.Playing)
        } else {
            fail(AppError.ToolFailed())
        }
    }

    private fun cancelSpeech(releaseFocus: Boolean = true) {
        utterance = null
        speech.silence(releaseFocus)
    }

    private fun fail(error: AppError, body: UiText? = null) {
        read?.cancel()
        cancelSpeech()
        val message = error.toUiMessage()
        state = state.copy(
            phase = SpeechPhase.Error,
            error = message.copy(body = body ?: message.body),
            bounds = emptyList()
        )
    }

    private object Initialization {
        const val TIMEOUT_MS = 12_000L
    }

    private companion object {
        val SPEECH_RATES = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
    }
}
