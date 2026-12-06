/**
 * Public player state and commands for the Viewer (feature:viewer, P15.6).
 */
package com.paperloom.pdf.feature.viewer.speech

import androidx.compose.runtime.Immutable
import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.ui.error.UiMessage

/** Progress of the current speech request. */
enum class SpeechPhase { Loading, Playing, Paused, Error }

/**
 * What the player needs to render. Spoken text is kept inside the playback engine.
 *
 * @property pageIndex zero-based page associated with the current sentence.
 * @property phase preparation, playback, pause or failure.
 * @property bounds highlighted lines in displayed page fractions.
 * @property progress sentence progress through the current page.
 * @property speed current speech-rate multiplier.
 * @property voices installed offline voice choices.
 * @property voice active voice identifier.
 * @property error catalogue message for an unsuccessful request.
 */
@Immutable
data class ReadAloudState(
    val pageIndex: Int,
    val phase: SpeechPhase = SpeechPhase.Loading,
    val bounds: List<NormalizedRect> = emptyList(),
    val progress: Float = 0f,
    val speed: Float = 1f,
    val voices: List<OfflineVoice> = emptyList(),
    val voice: String? = null,
    val error: UiMessage? = null
)

/**
 * An installed offline speech voice.
 * @property id engine-provided voice identifier.
 * @property label localized display name of its language.
 * @property showVariant distinguish multiple voices for one language.
 */
data class OfflineVoice(val id: String, val label: String, val showVariant: Boolean = false)

/** Player actions accepted from the Viewer and Android media controls. */
sealed interface SpeechAction {
    /** Play from the current sentence. */
    data object Play : SpeechAction

    /** Pause playback. */
    data object Pause : SpeechAction

    /** Navigate to the previous sentence. */
    data object Previous : SpeechAction

    /** Navigate to the next sentence. */
    data object Next : SpeechAction

    /** Advances to the next supported speed. */
    data object ChangeSpeed : SpeechAction

    /** Selects the offline voice with this [id]. */
    data class SelectVoice(val id: String) : SpeechAction

    /** Ends playback and closes the player. */
    data object Stop : SpeechAction
}
