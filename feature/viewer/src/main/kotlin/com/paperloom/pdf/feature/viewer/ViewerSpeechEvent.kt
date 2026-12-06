/**
 * Viewer events that start or control the Read aloud session (feature:viewer, P15.6).
 */
package com.paperloom.pdf.feature.viewer

import com.paperloom.pdf.feature.viewer.speech.SpeechAction

/** Events from the Reader settings and the floating player. */
sealed interface ViewerSpeechEvent : ViewerEvent {
    /** Starts speaking from the current page. */
    data object Start : ViewerSpeechEvent

    /** Delivers [action] to the current foreground speech service. */
    data class Control(val action: SpeechAction) : ViewerSpeechEvent
}
